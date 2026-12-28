package btm.m.softglass.effects

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import btm.m.softglass.BackdropEffectScope
import btm.m.softglass.SoftGlassParams
import btm.m.softglass.extractCornerRadiiPx
import btm.m.softglass.internal.SoftGlassShaderMath
import btm.m.softglass.internal.SoftGlassShaders
import btm.m.softglass.isRenderEffectSupported
import btm.m.softglass.isRuntimeShaderSupported
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Applies the complete HyperOS 4 Soft Glass (`MiGlass`) rendering pipeline onto the backdrop layer:
 * 1. Small Gaussian blur (`rawRadius * 0.37f * scale`)
 * 2. `SoftGlassColorProcessShader` (exact port of `shader_64.glsl`, including 21-tap Vogel disk for bigBlur)
 * 3. `SoftGlassOpticalShader` (exact merge of `shader_42.glsl`, `shader_12.glsl`, and `shader_7.glsl`)
 *
 * Gracefully degrades to blur + color matrix on Android 12 (API 31-32), and no-op on API < 31.
 */
fun BackdropEffectScope.softGlass(
    params: SoftGlassParams,
    pressProgress: Float = 0f,
    pressCenter: Offset = Offset.Unspecified,
    hit: Float = 0f,
    rotationDegrees: Float = 0f,
) {
    if (!isRenderEffectSupported()) return
    val width = size.width
    val height = size.height
    if (!(width > 0f && height > 0f)) return

    val scale = if (params.densityAdaptive) {
        density / SoftGlassParams.BASELINE_DENSITY
    } else {
        1f
    }

    val smallSigma = SoftGlassShaderMath.hyperBlurRadiusToSigma(params.smallBlurRadius, scale)
    val bigSigma = SoftGlassShaderMath.hyperBlurRadiusToSigma(params.bigBlurRadius, scale)
    val bigBlurDelta = SoftGlassShaderMath.computeBigBlurDeltaPx(smallSigma, bigSigma)

    val edgePx = (params.shapeEdgePx * scale).coerceAtLeast(0.0001f)
    val thicknessPx = params.shapeThicknessPx * scale
    val reflectOffsetPx = params.shapeReflectOffsetPx * scale

    // Pad offscreen recording layer so blur & refraction never pull clamped edge streaks inward.
    val desiredPadding = max(smallSigma * 1.5f, min(max(edgePx, thicknessPx), 120f)).coerceIn(0f, 180f)
    val pad = desiredPadding.toInt().toFloat()
    if (pad > padding) {
        padding = pad
    }

    // Stage 0: small Gaussian blur
    if (smallSigma > 0.05f) {
        renderEffect = BlurEffect(renderEffect, smallSigma, smallSigma, TileMode.Clamp)
    }

    if (!isRuntimeShaderSupported()) {
        // Android 12 (API 31-32) fallback: blur + saturation/brightness color matrix
        colorControls(
            brightness = params.brightness,
            contrast = 1f,
            saturation = params.saturation,
        )
        return
    }

    val layerW = width + padding * 2f
    val layerH = height + padding * 2f
    val contentMinX = padding + 2f
    val contentMinY = padding + 2f
    val contentMaxX = max(contentMinX, padding + width - 2f)
    val contentMaxY = max(contentMinY, padding + height - 2f)

    // Stage 1: applyGlassColorProcess (verbatim shader_64.glsl)
    val lumCoeffs = SoftGlassShaderMath.computeLuminanceCoeffs(
        params.luminanceValue0,
        params.luminanceValue1,
        params.luminanceValue2,
        params.luminanceValue3,
    )
    val clampedBurn = SoftGlassShaderMath.computeClampedBurn(params.burn)
    runtimeShaderEffect(
        key = "SoftGlassColorProcess",
        shaderString = SoftGlassShaders.SoftGlassColorProcessShaderString,
        uniformShaderName = "child",
    ) {
        setFloatUniform("uLayerSize", layerW, layerH)
        setFloatUniform("uContentMin", contentMinX, contentMinY)
        setFloatUniform("uContentMax", contentMaxX, contentMaxY)
        setFloatUniform("uBigBlurDelta", bigBlurDelta)
        setFloatUniform("uBgColorSat", params.bgColorSaturation)
        setFloatUniform("uBgColorBri", params.bgColorBrightness)
        setFloatUniform("uLuminanceCoeffs", lumCoeffs[0], lumCoeffs[1], lumCoeffs[2], lumCoeffs[3])
        setFloatUniform("uLuminanceAmount", params.luminanceAmount)
        setFloatUniform("uLuminanceCurveMode", params.luminanceCurveMode.value)
        setFloatUniform("uSaturation", params.saturation)
        setFloatUniform("uBrightness", params.brightness)
        setFloatUniform("uInnerColorWhite", params.innerColorWhite)
        setFloatUniform("uInnerColorMix", params.innerColorMix)
        setFloatUniform(
            "uGlassColor",
            params.innerColor.red,
            params.innerColor.green,
            params.innerColor.blue,
            params.innerAlpha,
        )
        setFloatUniform("uBurn", clampedBurn)
        setFloatUniform("uDarker", params.darker)
        setFloatUniform("uDarkerRange", params.darkerRangeStart, params.darkerRangeEnd)
    }

    // Stage 2: Optical refraction, reflection, directional rim light & inline press light
    val cornerRadii = extractCornerRadiiPx(shape, size, layoutDirection, this)
    val rotRad = rotationDegrees * (PI.toFloat() / 180f)
    val dirLight = SoftGlassShaderMath.computeDirLight(
        dirX = params.directionalLightDirX,
        dirY = params.directionalLightDirY,
        dirZ = params.directionalLightDirZ,
        angleRange = params.directionalLightAngleRange,
        rotationRad = rotRad,
    )
    val refractBlurScale = SoftGlassShaderMath.computeRefractBlurScale(params.refractBlurScaleFactor)
    val reflectLighten = SoftGlassShaderMath.computeReflectionLighten(params.reflectionLighten)
    val usePowGate = if (abs(params.colorPow - 1f) > 1e-4f) 1f else 0f
    val nmlZAAThreshold = SoftGlassShaderMath.computeNmlZAAThreshold(edgePx)

    val resolvedPressCenterX = if (pressCenter == Offset.Unspecified) width * 0.5f else pressCenter.x
    val resolvedPressCenterY = if (pressCenter == Offset.Unspecified) height * 0.5f else pressCenter.y
    val effectivePressProgress = if (params.pressLight.isActive) pressProgress.coerceIn(0f, 1f) else 0f

    runtimeShaderEffect(
        key = "SoftGlassOptical",
        shaderString = SoftGlassShaders.SoftGlassOpticalShaderString,
        uniformShaderName = "uRefractTex",
    ) {
        setFloatUniform("uSize", width, height)
        setFloatUniform("uOffset", padding, padding)
        setFloatUniform("uLayerSize", layerW, layerH)
        setFloatUniform("uCornerRadii", cornerRadii[0], cornerRadii[1], cornerRadii[2], cornerRadii[3])
        setFloatUniform("uRotTrig", cos(rotRad), sin(rotRad))
        setFloatUniform(
            "uAlpha_shapeEdgeThickReflect",
            params.overallAlpha,
            edgePx,
            thicknessPx,
            reflectOffsetPx,
        )
        setFloatUniform(
            "uRefractIORStrengthLight_clrpow",
            params.refractIor,
            params.reflectionStrength,
            reflectLighten,
            params.colorPow,
        )
        setFloatUniform(
            "uGlassColor",
            params.innerColor.red,
            params.innerColor.green,
            params.innerColor.blue,
            params.innerAlpha,
        )
        setFloatUniform("uHit", hit.coerceIn(0f, 1f))
        setFloatUniform("uDirLightDir_angleRange", dirLight[0], dirLight[1], dirLight[2], dirLight[3])
        setFloatUniform(
            "uScale_edgePow_smooth_powGate",
            refractBlurScale,
            params.shapeEdgePow,
            if (params.smoothCorners) 1f else 0f,
            usePowGate,
        )
        setFloatUniform(
            "uDirLightIntensityOpp_inBottom_unshade",
            params.directionalLightIntensity,
            params.directionalLightOppositeIntensity,
            params.innerBottom,
            params.unshade,
        )
        setFloatUniform("uNmlZAAThreshold", nmlZAAThreshold)
        setFloatUniform("uPressCenterPx", resolvedPressCenterX, resolvedPressCenterY)
        setFloatUniform("uPressProgress", effectivePressProgress)
        setFloatUniform(
            "uPressParams",
            params.pressLight.centerFall,
            params.pressLight.centerStrength,
            params.pressLight.centerPeak,
            params.pressLight.ringStrength0,
        )
        setFloatUniform("uPressRing1", params.pressLight.ringStrength1)
    }
}
