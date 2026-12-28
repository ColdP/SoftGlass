package btm.m.softglass

import androidx.compose.ui.graphics.Color

/**
 * Official HyperOS 4 Soft Glass (`MiGlass` / `BionicsToken`) material tokens extracted verbatim from
 * `MiBackgroundStyle.java`, `DynamicIslandBaseContentView.java`, and `GlassToken.java`
 * (Xiaomi 18 Pro Max OS4.0.100.2).
 */
object SoftGlassTokens {

    private fun token(
        l0: Float, l1: Float, l2: Float, l3: Float,
        lumAmt: Float, sat: Float, bri: Float,
        darker: Float, d0: Float, d1: Float,
        innerBottom: Float,
        r: Float, g: Float, b: Float, innerAlpha: Float,
        innerWhite: Float, innerMix: Float, colorPow: Float, overallAlpha: Float,
        edgePx: Float, edgePow: Float, thicknessPx: Float, reflectOffsetPx: Float,
        reflectLighten: Float, reflectStrength: Float,
        lx: Float, ly: Float, lz: Float,
        lIntensity: Float, lOppIntensity: Float, lAngleRange: Float, refractBlurScaleFactor: Float,
        ior: Float, bgSat: Float, bgBri: Float, burn: Float,
        smallBlur: Int, bigBlur: Int,
        unshade: Float = 0f,
    ): SoftGlassParams = SoftGlassParams(
        luminanceValue0 = l0,
        luminanceValue1 = l1,
        luminanceValue2 = l2,
        luminanceValue3 = l3,
        luminanceAmount = lumAmt,
        saturation = sat,
        brightness = bri,
        darker = darker,
        darkerRangeStart = d0,
        darkerRangeEnd = d1,
        innerBottom = innerBottom,
        innerColor = Color(r.coerceIn(0f, 1f), g.coerceIn(0f, 1f), b.coerceIn(0f, 1f), 1f),
        innerAlpha = innerAlpha,
        innerColorWhite = innerWhite,
        innerColorMix = innerMix,
        colorPow = colorPow,
        overallAlpha = overallAlpha,
        shapeEdgePx = edgePx,
        shapeEdgePow = edgePow,
        shapeThicknessPx = thicknessPx,
        shapeReflectOffsetPx = reflectOffsetPx,
        reflectionLighten = reflectLighten,
        reflectionStrength = reflectStrength,
        directionalLightDirX = lx,
        directionalLightDirY = ly,
        directionalLightDirZ = lz,
        directionalLightIntensity = lIntensity,
        directionalLightOppositeIntensity = lOppIntensity,
        directionalLightAngleRange = lAngleRange,
        refractBlurScaleFactor = refractBlurScaleFactor,
        refractIor = ior,
        bgColorSaturation = bgSat,
        bgColorBrightness = bgBri,
        burn = burn,
        unshade = unshade,
        smallBlurRadius = smallBlur,
        bigBlurRadius = bigBlur,
    )

    // --- MiBackgroundStyle.java (Control Center / Volume / Brightness) ---

    val ControlCenterDefault = token(
        0.67f, 0.16f, 0.09f, 0.0f, 0.24f, 1.4f, -0.02f, 0.3f, 0.6f, 1.0f,
        0.03f, 1.0f, 1.0f, 1.0f, 0.1f, 0.2f, 0.3f, 1.0f, 1.0f,
        72.0f, 3.8f, 80.0f, 800.0f, 1.2f, 1.0f,
        -0.4f, 0.6f, -0.8f, 1.4f, 0.7f, 0.8f, 1.15f,
        4.0f, 2.0f, 0.0f, 0.0f,
        smallBlur = 110, bigBlur = 110,
    )

    val ControlCenterActivated = token(
        1.24f, 0.64f, 0.24f, 0.0f, 0.32f, 2.6f, -0.02f, 0.42f, 0.6f, 1.0f,
        0.05f, 1.0f, 1.0f, 1.0f, 1.4f, 0.15f, 0.9f, 0.4f, 1.0f,
        72.0f, 3.8f, 80.0f, 800.0f, 1.2f, 1.0f,
        -0.4f, 0.6f, -0.8f, 3.0f, 2.0f, 0.8f, 1.15f,
        4.0f, 2.0f, 0.0f, 0.0f,
        smallBlur = 110, bigBlur = 110,
    )

    val ControlCenterRestricted = token(
        1.2f, 0.22f, 0.24f, 0.0f, 0.2f, 2.0f, -0.02f, 0.3f, 0.6f, 1.0f,
        0.05f, 1.0f, 1.0f, 1.0f, 0.2f, 0.0f, 0.2f, 0.4f, 1.0f,
        72.0f, 3.8f, 80.0f, 800.0f, 1.2f, 1.0f,
        -0.4f, 0.6f, -0.8f, 3.0f, 2.0f, 0.8f, 1.15f,
        4.0f, 2.0f, 0.0f, 0.0f,
        smallBlur = 110, bigBlur = 110,
    )

    val VolumeCollapsedClosed = token(
        0.6f, 2.0f, 0.5f, 0.8f, 0.15f, 2.4f, 0.18f, 0.1f, 0.6f, 1.0f,
        0.03f, 0.0f, 0.0f, 0.0f, 0.3f, 0.15f, 0.4f, 1.2f, 1.0f,
        60.0f, 3.8f, 80.0f, 600.0f, 1.0f, 0.8f,
        -0.6f, 0.6f, -0.8f, 0.9f, 0.6f, 1.2f, 1.15f,
        3.0f, 0.0f, 0.0f, 0.0f,
        smallBlur = 50, bigBlur = 500,
    )

    val VolumeCollapsedOpen = token(
        1.55f, 2.0f, 0.5f, 0.8f, 0.56f, 2.0f, 0.18f, 0.26f, 0.6f, 1.0f,
        0.03f, 1.0f, 1.0f, 1.0f, 1.0f, 0.6f, 0.9f, 1.2f, 1.0f,
        60.0f, 3.8f, 80.0f, 600.0f, 1.0f, 0.8f,
        -0.6f, 0.6f, -0.8f, 2.0f, 1.0f, 1.4f, 1.0f,
        3.0f, 0.0f, 0.0f, 0.0f,
        smallBlur = 50, bigBlur = 500,
    )

    val VolumeExpanded = token(
        0.0f, 2.0f, 0.5f, 0.8f, 0.15f, 2.6f, 0.08f, 0.2f, 0.6f, 1.0f,
        0.05f, 1.0f, 1.0f, 1.0f, 0.1f, 0.15f, 0.4f, 1.2f, 1.0f,
        60.0f, 3.8f, 100.0f, 600.0f, 1.0f, 0.8f,
        -0.6f, 0.6f, -0.8f, 0.9f, 0.6f, 1.0f, 1.15f,
        3.0f, 0.0f, 0.0f, 0.0f,
        smallBlur = 100, bigBlur = 500,
    )

    val BrightnessWindow = VolumeCollapsedClosed

    // --- DynamicIslandBaseContentView.java ---

    val DynamicIsland = token(
        0.0f, 2.0f, 0.5f, 0.8f, 0.15f, 2.4f, 0.3f, 0.2f, 0.0f, 0.0f,
        0.0f, 0.06f, 0.06f, 0.06f, 0.6f, 0.15f, 0.4f, 1.36f, 1.0f,
        72.0f, 3.8f, 80.0f, 1000.0f, 1.2f, 0.6f,
        -0.4f, 0.6f, -0.8f, 1.8f, 1.2f, 1.0f, 1.1764706f,
        3.0f, 0.0f, 0.0f, 0.0f,
        smallBlur = 40, bigBlur = 500,
    )

    // --- GlassToken.java ---

    /** Verbatim `GlassToken.Glass_Common_Small_Thin`. */
    val CommonSmallThin = token(
        0.5f, 1.0f, 0.0f, 1.0f, 0.2f, 2.0f, 0.24f, 0.26f, 0.6f, 0.8f,
        0.05f, 1.0f, 1.0f, 1.0f, 0.15f, 0.0f, 0.4f, 1.5f, 1.0f,
        50.0f, 4.0f, 60.0f, 600.0f, 2.0f, 0.6f,
        -0.4f, 0.6f, -0.8f, 1.4f, 0.8f, 1.4f, 1.0f,
        1.5f, 0.0f, 0.0f, 0.0f,
        smallBlur = 30, bigBlur = 500,
    )

    val ClearThin = token(
        0.5f, 1.0f, 0.8f, 1.2f, 0.24f, 1.6f, 0.14f, 0.2f, 0.6f, 0.9f,
        0.01f, 1.0f, 1.0f, 1.0f, 0.05f, 0.3f, 0.5f, 1.5f, 1.0f,
        20.0f, 1.6f, 100.0f, 110.0f, 1.2f, 1.4f,
        -0.5f, 0.5f, 0.0f, 1.1f, 0.5f, 0.3f, 1.0f,
        1.4f, 1.5f, 0.08f, 0.0f,
        smallBlur = 8, bigBlur = 500,
    )

    val LightFrosted = token(
        0.5f, 1.0f, 0.0f, 1.0f, 0.2f, 2.6f, 0.06f, 0.1f, 0.6f, 0.8f,
        0.05f, 0.9f, 0.9f, 0.9f, 0.5f, 0.0f, 0.4f, 0.97f, 1.0f,
        50.0f, 4.0f, 60.0f, 600.0f, 2.0f, 1.0f,
        -0.5f, 0.5f, -0.8f, 1.2f, 0.8f, 1.4f, 1.12f,
        3.0f, 0.0f, 0.0f, 0.0f,
        smallBlur = 36, bigBlur = 500,
    )

    val DarkFrosted = token(
        0.0f, 2.0f, 0.5f, 0.8f, 0.15f, 1.0f, 0.3f, 0.2f, 0.6f, 1.0f,
        0.02f, 0.06f, 0.06f, 0.06f, 0.5f, 0.15f, 0.4f, 1.36f, 1.0f,
        72.0f, 4.0f, 80.0f, 1200.0f, 1.4f, 0.8f,
        -0.4f, 0.6f, -0.8f, 1.8f, 1.4f, 1.4f, 1.12f,
        3.0f, 3.0f, 0.0f, 0.0f,
        smallBlur = 40, bigBlur = 120,
    )

    val HeavyDark = token(
        0.6f, 0.22f, 0.24f, 0.0f, 0.2f, 1.4f, 0.1f, 0.3f, 0.6f, 1.0f,
        0.02f, 0.06f, 0.06f, 0.06f, 0.7f, 0.2f, 0.3f, 1.0f, 1.0f,
        60.0f, 4.0f, 80.0f, 1200.0f, 1.2f, 1.0f,
        -0.4f, 0.6f, -0.8f, 1.8f, 1.4f, 1.4f, 1.12f,
        3.0f, 4.0f, 0.0f, 0.0f,
        smallBlur = 120, bigBlur = 120,
    )

    // --- Colored Glass Tokens (GlassToken.java) ---

    val AccentBlue = token(
        0.5f, 1.0f, 0.0f, 1.0f, 0.2f, 2.0f, 1.0f, 0.0f, 0.6f, 0.8f,
        0.0f, 0.2f, 0.51f, 1.0f, 1.7f, 0.0f, 0.4f, 0.92f, 1.0f,
        60.0f, 4.0f, 60.0f, 600.0f, 2.0f, 0.6f,
        -0.4f, 0.6f, -0.8f, 1.8f, 1.2f, 1.4f, 1.0f,
        1.5f, 0.0f, 0.0f, 0.0f,
        smallBlur = 30, bigBlur = 500,
    )

    val AccentBlueDeep = token(
        0.42f, 0.22f, 0.24f, 0.0f, 0.8f, 2.0f, 0.2f, 0.6f, 0.6f, 1.0f,
        0.02f, 0.2f, 0.51f, 1.0f, 1.4f, 0.3f, 1.0f, 1.4f, 1.0f,
        60.0f, 4.0f, 80.0f, 1200.0f, 1.2f, 1.0f,
        -0.4f, 0.6f, -0.8f, 2.0f, 1.0f, 1.4f, 1.0f,
        4.0f, 0.0f, 0.0f, 0.0f,
        smallBlur = 120, bigBlur = 120,
    )

    val AccentRed = token(
        0.42f, 0.22f, 0.24f, 0.0f, 0.8f, 1.8f, 1.0f, 0.6f, 0.6f, 1.0f,
        0.02f, 1.0f, 0.31f, 0.27f, 1.4f, 0.4f, 1.0f, 1.4f, 1.0f,
        60.0f, 4.0f, 80.0f, 1200.0f, 1.2f, 1.0f,
        -0.4f, 0.6f, -0.8f, 3.0f, 1.0f, 1.4f, 1.0f,
        4.0f, 0.0f, 0.0f, 0.0f,
        smallBlur = 120, bigBlur = 120,
    )

    val AccentGreen = token(
        0.42f, 0.22f, 0.24f, 0.0f, 0.8f, 2.0f, 0.8f, 0.6f, 0.6f, 1.0f,
        0.02f, 0.25f, 0.84f, 0.35f, 1.4f, 0.3f, 1.0f, 1.4f, 1.0f,
        60.0f, 4.0f, 80.0f, 1200.0f, 1.2f, 1.0f,
        -0.4f, 0.6f, -0.8f, 1.0f, 0.5f, 1.4f, 1.0f,
        4.0f, 0.0f, 0.0f, 0.0f,
        smallBlur = 120, bigBlur = 120,
    )

    val AccentOrange = token(
        0.5f, 1.2f, 0.06f, 1.0f, 0.3f, 1.0f, 1.0f, 0.6f, 1.0f, 0.6f,
        0.0f, 0.99f, 0.41f, 0.15f, 0.8f, 0.5f, 0.7f, 1.8f, 1.0f,
        60.0f, 4.0f, 80.0f, 600.0f, 1.0f, 0.6f,
        -0.4f, 0.6f, -0.8f, 1.6f, 1.2f, 1.4f, 1.0f,
        3.0f, 0.0f, 0.0f, 0.0f,
        smallBlur = 36, bigBlur = 500,
    )

    val AccentPurple = token(
        0.5f, 1.2f, 0.06f, 1.0f, 0.3f, 1.0f, 1.0f, 0.6f, 1.0f, 0.6f,
        0.0f, 0.44f, 0.37f, 1.0f, 0.8f, 0.5f, 0.8f, 1.8f, 1.0f,
        60.0f, 4.0f, 80.0f, 600.0f, 1.0f, 0.6f,
        -0.4f, 0.6f, -0.8f, 1.6f, 1.2f, 1.4f, 1.0f,
        3.0f, 0.0f, 0.0f, 0.0f,
        smallBlur = 36, bigBlur = 500,
    )

    val AccentAmber = token(
        0.5f, 1.2f, 0.06f, 1.0f, 0.3f, 1.0f, 0.7f, 0.2f, 0.6f, 0.8f,
        0.05f, 0.99f, 0.78f, 0.15f, 0.8f, 0.5f, 0.8f, 1.45f, 1.0f,
        60.0f, 4.0f, 80.0f, 600.0f, 0.75f, 0.8f,
        -0.4f, 0.6f, -0.8f, 1.0f, 0.6f, 1.4f, 1.0f,
        3.0f, 0.0f, 0.0f, 0.0f,
        smallBlur = 36, bigBlur = 500,
    )

    /** Named catalog for demos and inspection UIs. */
    val All: List<Pair<String, SoftGlassParams>> = listOf(
        "ControlCenterDefault" to ControlCenterDefault,
        "ControlCenterActivated" to ControlCenterActivated,
        "ControlCenterRestricted" to ControlCenterRestricted,
        "VolumeCollapsedClosed" to VolumeCollapsedClosed,
        "VolumeCollapsedOpen" to VolumeCollapsedOpen,
        "VolumeExpanded" to VolumeExpanded,
        "DynamicIsland" to DynamicIsland,
        "CommonSmallThin" to CommonSmallThin,
        "ClearThin" to ClearThin,
        "LightFrosted" to LightFrosted,
        "DarkFrosted" to DarkFrosted,
        "HeavyDark" to HeavyDark,
        "AccentBlue" to AccentBlue,
        "AccentBlueDeep" to AccentBlueDeep,
        "AccentRed" to AccentRed,
        "AccentGreen" to AccentGreen,
        "AccentOrange" to AccentOrange,
        "AccentPurple" to AccentPurple,
        "AccentAmber" to AccentAmber,
    )
}
