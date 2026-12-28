package btm.m.softglass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

/**
 * Luminance curve application mode matching `uLuminanceCurveMode` in HyperOS 4 `libhwui.so`.
 */
enum class LuminanceCurveMode(val value: Float) {
    /** Mix RGB toward the evaluated curve grayscale luminance (`mix(color.rgb, adj * alpha, k)`). */
    MixToGray(0f),

    /** Multiply RGB by the ratio `adj / max(L, 0.01) * smoothstep(0.0, 0.1, L)`. */
    Ratio(1f),
}

/**
 * Complete 42-slot HyperOS 4 Soft Glass (`MiGlass`) parameter definition plus dual blur radii
 * and corner/scaling options.
 *
 * Slot indices `0..41` match `MiBackgroundStyle.kt` / `libhwui.so` verbatim:
 * - `0..3`: cubic Bezier luminance curve control values
 * - `4`: luminanceAmount
 * - `5`: saturation
 * - `6`: brightness
 * - `7`: darker
 * - `8..9`: darkerRange `[start, end]`
 * - `10`: innerBottom
 * - `11..13`: innerColor RGB (`0f..1f`)
 * - `14`: innerAlpha (may exceed `1.0f` on active HyperOS tokens)
 * - `15`: innerColorWhite
 * - `16`: innerColorMix
 * - `17`: colorPow
 * - `18`: overallAlpha
 * - `19`: shapeEdgePx (baseline Xiaomi 18 Pro Max 3.0x px)
 * - `20`: shapeEdgePow
 * - `21`: shapeThicknessPx
 * - `22`: shapeReflectOffsetPx
 * - `23`: reflectionLighten (multiplied by `0.6f` in `libhwui.so`)
 * - `24`: reflectionStrength
 * - `25..27`: directionalLightDir `(x, y, z)`
 * - `28`: directionalLightIntensity
 * - `29`: directionalLightOppositeIntensity
 * - `30`: directionalLightAngleRange
 * - `31`: refractBlurScaleFactor (named `directionalLightEdgePow` in SystemUI Plugin; `* 0.85f` in `libhwui.so`)
 * - `32`: refractIor
 * - `33`: bgColorSaturation
 * - `34`: bgColorBrightness
 * - `35`: burn (clamped `>= 0.5f` in `libhwui.so`)
 * - `36`: unshade
 * - `37..41`: press light `(centerFall, centerStrength, centerPeak, ringStrength0, ringStrength1)`
 */
@Immutable
data class SoftGlassParams(
    val luminanceValue0: Float = 0.67f,
    val luminanceValue1: Float = 0.16f,
    val luminanceValue2: Float = 0.09f,
    val luminanceValue3: Float = 0.0f,
    val luminanceAmount: Float = 0.24f,
    val luminanceCurveMode: LuminanceCurveMode = LuminanceCurveMode.MixToGray,
    val saturation: Float = 1.4f,
    val brightness: Float = -0.02f,
    val darker: Float = 0.3f,
    val darkerRangeStart: Float = 0.6f,
    val darkerRangeEnd: Float = 1.0f,
    val innerBottom: Float = 0.03f,
    val innerColor: Color = Color.White,
    val innerAlpha: Float = 0.1f,
    val innerColorWhite: Float = 0.2f,
    val innerColorMix: Float = 0.3f,
    val colorPow: Float = 1.0f,
    val overallAlpha: Float = 1.0f,
    val shapeEdgePx: Float = 72.0f,
    val shapeEdgePow: Float = 3.8f,
    val shapeThicknessPx: Float = 80.0f,
    val shapeReflectOffsetPx: Float = 800.0f,
    val smoothCorners: Boolean = true,
    val reflectionLighten: Float = 1.2f,
    val reflectionStrength: Float = 1.0f,
    val directionalLightDirX: Float = -0.4f,
    val directionalLightDirY: Float = 0.6f,
    val directionalLightDirZ: Float = -0.8f,
    val directionalLightIntensity: Float = 1.4f,
    val directionalLightOppositeIntensity: Float = 0.7f,
    val directionalLightAngleRange: Float = 0.8f,
    val refractBlurScaleFactor: Float = 1.15f,
    val refractIor: Float = 4.0f,
    val bgColorSaturation: Float = 2.0f,
    val bgColorBrightness: Float = 0.0f,
    val burn: Float = 0.0f,
    val unshade: Float = 0.0f,
    val pressLight: PressLight = PressLight.None,
    val smallBlurRadius: Int = 110,
    val bigBlurRadius: Int = 110,
    val densityAdaptive: Boolean = true,
) {
    /** Converts all 42 optical slots back to the raw HyperOS `setMiGlass(float[])` array. */
    fun toHyperOsArray(): FloatArray = floatArrayOf(
        luminanceValue0,
        luminanceValue1,
        luminanceValue2,
        luminanceValue3,
        luminanceAmount,
        saturation,
        brightness,
        darker,
        darkerRangeStart,
        darkerRangeEnd,
        innerBottom,
        innerColor.red,
        innerColor.green,
        innerColor.blue,
        innerAlpha,
        innerColorWhite,
        innerColorMix,
        colorPow,
        overallAlpha,
        shapeEdgePx,
        shapeEdgePow,
        shapeThicknessPx,
        shapeReflectOffsetPx,
        reflectionLighten,
        reflectionStrength,
        directionalLightDirX,
        directionalLightDirY,
        directionalLightDirZ,
        directionalLightIntensity,
        directionalLightOppositeIntensity,
        directionalLightAngleRange,
        refractBlurScaleFactor,
        refractIor,
        bgColorSaturation,
        bgColorBrightness,
        burn,
        unshade,
        pressLight.centerFall,
        pressLight.centerStrength,
        pressLight.centerPeak,
        pressLight.ringStrength0,
        pressLight.ringStrength1,
    )

    companion object {
        const val HYPEROS_PARAM_COUNT = 42
        const val BASELINE_DENSITY = 3.0f

        /** Constructs [SoftGlassParams] from a raw 42-slot HyperOS `setMiGlass` float array. */
        fun fromHyperOsArray(
            params: FloatArray,
            smallBlurRadius: Int = 110,
            bigBlurRadius: Int = 110,
            smoothCorners: Boolean = true,
            densityAdaptive: Boolean = true,
            luminanceCurveMode: LuminanceCurveMode = LuminanceCurveMode.MixToGray,
        ): SoftGlassParams {
            require(params.size >= HYPEROS_PARAM_COUNT) {
                "Expected at least $HYPEROS_PARAM_COUNT floats for HyperOS MiGlass params, got ${params.size}"
            }
            return SoftGlassParams(
                luminanceValue0 = params[0],
                luminanceValue1 = params[1],
                luminanceValue2 = params[2],
                luminanceValue3 = params[3],
                luminanceAmount = params[4],
                luminanceCurveMode = luminanceCurveMode,
                saturation = params[5],
                brightness = params[6],
                darker = params[7],
                darkerRangeStart = params[8],
                darkerRangeEnd = params[9],
                innerBottom = params[10],
                innerColor = Color(
                    red = params[11].coerceIn(0f, 1f),
                    green = params[12].coerceIn(0f, 1f),
                    blue = params[13].coerceIn(0f, 1f),
                    alpha = 1f,
                ),
                innerAlpha = params[14],
                innerColorWhite = params[15],
                innerColorMix = params[16],
                colorPow = params[17],
                overallAlpha = params[18],
                shapeEdgePx = params[19],
                shapeEdgePow = params[20],
                shapeThicknessPx = params[21],
                shapeReflectOffsetPx = params[22],
                smoothCorners = smoothCorners,
                reflectionLighten = params[23],
                reflectionStrength = params[24],
                directionalLightDirX = params[25],
                directionalLightDirY = params[26],
                directionalLightDirZ = params[27],
                directionalLightIntensity = params[28],
                directionalLightOppositeIntensity = params[29],
                directionalLightAngleRange = params[30],
                refractBlurScaleFactor = params[31],
                refractIor = params[32],
                bgColorSaturation = params[33],
                bgColorBrightness = params[34],
                burn = params[35],
                unshade = params[36],
                pressLight = PressLight(
                    centerFall = params[37],
                    centerStrength = params[38],
                    centerPeak = params[39],
                    ringStrength0 = params[40],
                    ringStrength1 = params[41],
                ),
                smallBlurRadius = smallBlurRadius,
                bigBlurRadius = bigBlurRadius,
                densityAdaptive = densityAdaptive,
            )
        }

        /**
         * Linearly interpolates every parameter slot and dual blur radius between [start] and [stop],
         * matching `MiBackgroundStyle.calculateGlassParams`.
         */
        fun lerp(start: SoftGlassParams, stop: SoftGlassParams, fraction: Float): SoftGlassParams {
            val t = fraction.coerceIn(0f, 1f)
            fun lerpf(a: Float, b: Float): Float = a + (b - a) * t
            return SoftGlassParams(
                luminanceValue0 = lerpf(start.luminanceValue0, stop.luminanceValue0),
                luminanceValue1 = lerpf(start.luminanceValue1, stop.luminanceValue1),
                luminanceValue2 = lerpf(start.luminanceValue2, stop.luminanceValue2),
                luminanceValue3 = lerpf(start.luminanceValue3, stop.luminanceValue3),
                luminanceAmount = lerpf(start.luminanceAmount, stop.luminanceAmount),
                luminanceCurveMode = if (t < 0.5f) start.luminanceCurveMode else stop.luminanceCurveMode,
                saturation = lerpf(start.saturation, stop.saturation),
                brightness = lerpf(start.brightness, stop.brightness),
                darker = lerpf(start.darker, stop.darker),
                darkerRangeStart = lerpf(start.darkerRangeStart, stop.darkerRangeStart),
                darkerRangeEnd = lerpf(start.darkerRangeEnd, stop.darkerRangeEnd),
                innerBottom = lerpf(start.innerBottom, stop.innerBottom),
                innerColor = Color(
                    red = lerpf(start.innerColor.red, stop.innerColor.red).coerceIn(0f, 1f),
                    green = lerpf(start.innerColor.green, stop.innerColor.green).coerceIn(0f, 1f),
                    blue = lerpf(start.innerColor.blue, stop.innerColor.blue).coerceIn(0f, 1f),
                    alpha = 1f,
                ),
                innerAlpha = lerpf(start.innerAlpha, stop.innerAlpha),
                innerColorWhite = lerpf(start.innerColorWhite, stop.innerColorWhite),
                innerColorMix = lerpf(start.innerColorMix, stop.innerColorMix),
                colorPow = lerpf(start.colorPow, stop.colorPow),
                overallAlpha = lerpf(start.overallAlpha, stop.overallAlpha),
                shapeEdgePx = lerpf(start.shapeEdgePx, stop.shapeEdgePx),
                shapeEdgePow = lerpf(start.shapeEdgePow, stop.shapeEdgePow),
                shapeThicknessPx = lerpf(start.shapeThicknessPx, stop.shapeThicknessPx),
                shapeReflectOffsetPx = lerpf(start.shapeReflectOffsetPx, stop.shapeReflectOffsetPx),
                smoothCorners = if (t < 0.5f) start.smoothCorners else stop.smoothCorners,
                reflectionLighten = lerpf(start.reflectionLighten, stop.reflectionLighten),
                reflectionStrength = lerpf(start.reflectionStrength, stop.reflectionStrength),
                directionalLightDirX = lerpf(start.directionalLightDirX, stop.directionalLightDirX),
                directionalLightDirY = lerpf(start.directionalLightDirY, stop.directionalLightDirY),
                directionalLightDirZ = lerpf(start.directionalLightDirZ, stop.directionalLightDirZ),
                directionalLightIntensity = lerpf(start.directionalLightIntensity, stop.directionalLightIntensity),
                directionalLightOppositeIntensity = lerpf(start.directionalLightOppositeIntensity, stop.directionalLightOppositeIntensity),
                directionalLightAngleRange = lerpf(start.directionalLightAngleRange, stop.directionalLightAngleRange),
                refractBlurScaleFactor = lerpf(start.refractBlurScaleFactor, stop.refractBlurScaleFactor),
                refractIor = lerpf(start.refractIor, stop.refractIor),
                bgColorSaturation = lerpf(start.bgColorSaturation, stop.bgColorSaturation),
                bgColorBrightness = lerpf(start.bgColorBrightness, stop.bgColorBrightness),
                burn = lerpf(start.burn, stop.burn),
                unshade = lerpf(start.unshade, stop.unshade),
                pressLight = PressLight(
                    centerFall = lerpf(start.pressLight.centerFall, stop.pressLight.centerFall),
                    centerStrength = lerpf(start.pressLight.centerStrength, stop.pressLight.centerStrength),
                    centerPeak = lerpf(start.pressLight.centerPeak, stop.pressLight.centerPeak),
                    ringStrength0 = lerpf(start.pressLight.ringStrength0, stop.pressLight.ringStrength0),
                    ringStrength1 = lerpf(start.pressLight.ringStrength1, stop.pressLight.ringStrength1),
                ),
                smallBlurRadius = lerpf(start.smallBlurRadius.toFloat(), stop.smallBlurRadius.toFloat()).roundToInt(),
                bigBlurRadius = lerpf(start.bigBlurRadius.toFloat(), stop.bigBlurRadius.toFloat()).roundToInt(),
                densityAdaptive = if (t < 0.5f) start.densityAdaptive else stop.densityAdaptive,
            )
        }
    }
}
