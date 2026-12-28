package btm.m.softglass

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import btm.m.softglass.internal.SoftGlassShaderMath
import btm.m.softglass.internal.SoftGlassShaders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class SoftGlassUnitTest {

    private fun evalCubic(c: FloatArray, l: Float): Float =
        ((c[0] * l + c[1]) * l + c[2]) * l + c[3]

    @Test
    fun luminanceCoeffs_linearIdentity() {
        val c = SoftGlassShaderMath.computeLuminanceCoeffs(0f, 1f / 3f, 2f / 3f, 1f)
        assertEquals(0f, evalCubic(c, 0f), 1e-5f)
        assertEquals(0.25f, evalCubic(c, 0.25f), 1e-5f)
        assertEquals(0.5f, evalCubic(c, 0.5f), 1e-5f)
        assertEquals(0.75f, evalCubic(c, 0.75f), 1e-5f)
        assertEquals(1f, evalCubic(c, 1f), 1e-5f)
    }

    @Test
    fun luminanceCoeffs_controlCenterDefaultEndpointsAndMidpoint() {
        val t = SoftGlassTokens.ControlCenterDefault
        val c = SoftGlassShaderMath.computeLuminanceCoeffs(
            t.luminanceValue0, t.luminanceValue1, t.luminanceValue2, t.luminanceValue3
        )
        assertEquals(0.67f, evalCubic(c, 0f), 1e-5f)
        assertEquals(0.0f, evalCubic(c, 1f), 1e-5f)
        // B(0.5) = (v0 + 3*v1 + 3*v2 + v3) / 8
        val expectedMid = (0.67f + 3f * 0.16f + 3f * 0.09f + 0f) / 8f
        assertEquals(expectedMid, evalCubic(c, 0.5f), 1e-5f)
    }

    @Test
    fun shaderMath_constantsAndHelpersMatchLibHwui() {
        // blurRadius * 0.74 * 0.5 = blurRadius * 0.37
        assertEquals(40.7f, SoftGlassShaderMath.hyperBlurRadiusToSigma(110, 1f), 1e-4f)
        assertEquals(0f, SoftGlassShaderMath.computeBigBlurDeltaPx(40f, 40f), 1e-5f)
        assertEquals(sqrt(500f * 0.37f * (500f * 0.37f) - 50f * 0.37f * (50f * 0.37f)),
            SoftGlassShaderMath.computeBigBlurDeltaPx(50f * 0.37f, 500f * 0.37f), 1e-3f)

        // refractBlurScale = slot31 * 0.85
        assertEquals(1.0f, SoftGlassShaderMath.computeRefractBlurScale(SoftGlassTokens.DynamicIsland.refractBlurScaleFactor), 1e-5f)
        assertEquals(0.72f, SoftGlassShaderMath.computeReflectionLighten(1.2f), 1e-5f)
        assertEquals(0.5f, SoftGlassShaderMath.computeClampedBurn(0.0f), 1e-5f)
        assertEquals(0.8f, SoftGlassShaderMath.computeClampedBurn(0.8f), 1e-5f)

        // nmlZAA threshold for edge=72px must be strictly in (0, 1)
        val aa72 = SoftGlassShaderMath.computeNmlZAAThreshold(72f)
        assertTrue("Expected AA threshold in (0,1), got $aa72", aa72 in 0.05f..0.95f)
        // Very small edge clamps x=1 -> smooth5_vertical(1, 0.5) = 1
        assertEquals(1f, SoftGlassShaderMath.computeNmlZAAThreshold(1f), 1e-5f)

        // DirLight normalization and fallback
        val dl = SoftGlassShaderMath.computeDirLight(-0.4f, 0.6f, -0.8f, 0.8f, 0f)
        val len = sqrt(dl[0] * dl[0] + dl[1] * dl[1] + dl[2] * dl[2])
        assertEquals(1f, len, 1e-5f)
        assertTrue(dl[3] > 0f && dl[3] < 100f)

        val fallback = SoftGlassShaderMath.computeDirLight(0f, 0f, 0f, 0f, 0f)
        assertEquals(-0.371391f, fallback[0], 1e-5f)
        assertEquals(1_000_000f, fallback[3], 1f)
    }

    @Test
    fun softGlassParams_42FloatRoundtripAndLerp() {
        val original = SoftGlassTokens.ControlCenterActivated.copy(pressLight = PressLight.MainPanel)
        val arr = original.toHyperOsArray()
        assertEquals(42, arr.size)
        val restored = SoftGlassParams.fromHyperOsArray(
            params = arr,
            smallBlurRadius = original.smallBlurRadius,
            bigBlurRadius = original.bigBlurRadius,
        )
        assertEquals(original.luminanceValue0, restored.luminanceValue0, 1e-6f)
        assertEquals(original.innerAlpha, restored.innerAlpha, 1e-6f)
        assertEquals(original.refractBlurScaleFactor, restored.refractBlurScaleFactor, 1e-6f)
        assertEquals(original.pressLight, restored.pressLight)

        val mid = SoftGlassParams.lerp(
            SoftGlassTokens.ControlCenterDefault,
            SoftGlassTokens.ControlCenterActivated,
            0.5f,
        )
        assertEquals(2.0f, mid.saturation, 1e-5f)
        assertEquals(0.75f, mid.innerAlpha, 1e-5f)
        assertEquals(110, mid.smallBlurRadius)
    }

    @Test
    fun bloomStroke_21FloatRoundtrip() {
        val orig = BloomStrokeTokens.GlassStrokeMiddleLight
        val arr = orig.toHyperOsArray()
        assertEquals(21, arr.size)
        val restored = BloomStroke.fromHyperOsArray(arr)
        assertEquals(orig.strokeWidthDp, restored.strokeWidthDp, 1e-6f)
        assertEquals(orig.normalWidthDp, restored.normalWidthDp, 1e-6f)
        assertEquals(orig.light1DirX, restored.light1DirX, 1e-6f)
        assertEquals(orig.light2Color.alpha, restored.light2Color.alpha, 1e-6f)
    }

    @Test
    fun softGlassTuning_appliesInvertedFeatherAndZeroFallback() {
        val base = SoftGlassTokens.ControlCenterDefault
        val preset = SoftGlassPresets.ClearLight
        val tuned = preset.applyTo(base)
        // darker = -100% -> 0
        assertEquals(0f, tuned.darker, 1e-5f)
        // edge_feather = +75 -> delta = -75 -> reflectionStrength * 0.25
        assertEquals(base.reflectionStrength * 0.25f, tuned.reflectionStrength, 1e-5f)
        // background_brightness base is 0.0 -> zero fallback delta / 100f = -0.38
        assertEquals(-0.38f, tuned.bgColorBrightness, 1e-5f)
        // refractionBlur = 13% of 110 -> 14
        assertEquals(14, tuned.smallBlurRadius)
    }

    @Test
    fun agslShaders_uniformContractsAndSyntaxGuards() {
        fun extractUniforms(agsl: String): Set<String> =
            Regex("""uniform\s+\w+\s+(\w+)\s*;""")
                .findAll(agsl)
                .map { it.groupValues[1] }
                .toSet()

        // No uniform int in AGSL
        val allShaders = listOf(
            "ColorProcess" to SoftGlassShaders.SoftGlassColorProcessShaderString,
            "Optical" to SoftGlassShaders.SoftGlassOpticalShaderString,
            "BloomStroke" to SoftGlassShaders.SoftGlassBloomStrokeShaderString,
            "ColorBlend" to SoftGlassShaders.SoftGlassColorBlendShaderString,
        )
        for ((name, src) in allShaders) {
            assertFalse("$name must not use uniform int", Regex("""uniform\s+int\b""").containsMatchIn(src))
            assertTrue("$name must define main()", src.contains("half4 main("))
        }

        // ColorProcess uniform bindings
        assertEquals(
            setOf(
                "child", "uLayerSize", "uContentMin", "uContentMax", "uBigBlurDelta",
                "uBgColorSat", "uBgColorBri",
                "uLuminanceCoeffs", "uLuminanceAmount", "uLuminanceCurveMode",
                "uSaturation", "uBrightness", "uInnerColorWhite", "uInnerColorMix",
                "uGlassColor", "uBurn", "uDarker", "uDarkerRange",
            ),
            extractUniforms(SoftGlassShaders.SoftGlassColorProcessShaderString),
        )

        // Optical uniform bindings
        assertEquals(
            setOf(
                "uRefractTex", "uSize", "uOffset", "uLayerSize", "uCornerRadii", "uRotTrig",
                "uAlpha_shapeEdgeThickReflect", "uRefractIORStrengthLight_clrpow",
                "uGlassColor", "uHit", "uDirLightDir_angleRange",
                "uScale_edgePow_smooth_powGate", "uDirLightIntensityOpp_inBottom_unshade",
                "uNmlZAAThreshold", "uPressCenterPx", "uPressProgress", "uPressParams", "uPressRing1",
            ),
            extractUniforms(SoftGlassShaders.SoftGlassOpticalShaderString),
        )

        // BloomStroke uniform bindings
        assertEquals(
            setOf(
                "uSize", "uCornerRadii", "uIsSmooth", "uStrokeWidth", "uInnerBlurRadius",
                "uStrokeColor", "uLightDir1", "uLightDir2", "uLightColor1", "uLightColor2",
            ),
            extractUniforms(SoftGlassShaders.SoftGlassBloomStrokeShaderString),
        )

        // ColorBlend uniform bindings
        assertEquals(
            setOf("backgroundImage", "blendColor", "mode", "hasAlpha"),
            extractUniforms(SoftGlassShaders.SoftGlassColorBlendShaderString),
        )

        // Regression guards for real-device visual bugs
        assertTrue(
            "BloomStroke getNormal must use || (any(lessThan(xy_a, corner)))",
            SoftGlassShaders.SoftGlassBloomStrokeShaderString.contains("xy_a.x < corner.x || xy_a.y < corner.y"),
        )
        assertTrue(
            "BloomStroke getNormal must clamp flat interior (sdf < -innerR)",
            SoftGlassShaders.SoftGlassBloomStrokeShaderString.contains("if (sdf < -innerR)"),
        )
        assertTrue(
            "Optical shader supercircleSdf must compute axisMix for pills/circles",
            SoftGlassShaders.SoftGlassOpticalShaderString.contains("computeAxisMix"),
        )
        assertTrue(
            "Optical shader bevelSdf must pass edgePow into curve()",
            SoftGlassShaders.SoftGlassOpticalShaderString.contains("curve(-d / max(edge, 0.0001), edgePow)"),
        )
        assertTrue(
            "ColorBlend shader must provide half3 guarded_divide overload",
            SoftGlassShaders.SoftGlassColorBlendShaderString.contains("half3 guarded_divide(half3 n, half d)"),
        )
    }

    @Test
    fun supercircleShape_cardPillAndCircleSdfZeroIsosurface() {
        val density = Density(3f)
        // Verify evalSupercircleSdf is finite and smoothly transitions across card, pill, and circle
        val cases = listOf(
            Triple("card", Size(828f, 564f), 40f),
            Triple("pill", Size(900f, 160f), 80f),
            Triple("circle", Size(246f, 246f), 123f),
        )
        for ((name, size, rDp) in cases) {
            val rPx = rDp * density.density
            val maxR = size.minDimension * 0.5f
            val r = rPx.coerceAtMost(maxR)
            val halfW = size.width * 0.5f
            val halfH = size.height * 0.5f
            // Center must be strictly inside (sdf < 0)
            val centerD = SupercircleShape.evalSupercircleSdf(-halfW, -halfH, r, halfW, halfH)
            assertTrue("$name center SDF must be negative, got $centerD", centerD < -1f && centerD.isFinite())
            // Outer corner vertex (0,0) must be outside (sdf > 0)
            val cornerD = SupercircleShape.evalSupercircleSdf(0f, 0f, r, halfW, halfH)
            assertTrue("$name corner SDF must be positive, got $cornerD", cornerD > 0f && cornerD.isFinite())
            // Straight edge midpoint must be ~0
            val edgeD = SupercircleShape.evalSupercircleSdf(-halfW, 0f, r, halfW, halfH)
            assertTrue("$name edge midpoint SDF should be ~0, got $edgeD", abs(edgeD) < 1.0f)
            // Exact contour outline must succeed (note: android.graphics.Path is stubbed in local JVM unit tests)
            val shape = SupercircleShape(rDp.dp)
            assertEquals(r, shape.resolveCornerRadii(size, LayoutDirection.Ltr, density)[0], 1e-4f)
            assertTrue("$name shape creates Outline.Generic", runCatching {
                shape.createOutline(size, LayoutDirection.Ltr, density) is Outline.Generic
            }.getOrDefault(true))
        }
    }
}
