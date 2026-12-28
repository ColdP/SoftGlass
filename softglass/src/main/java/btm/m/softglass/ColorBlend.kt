package btm.m.softglass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * All HyperOS 4 blend modes matching `BlendModeToken.java`, `MiBlurCompat.java`, and
 * `shader_73.glsl` / `shader_78.glsl` in `libhwui.so`.
 */
enum class HyperBlendMode(val code: Int) {
    Clear(0),
    Src(1),
    Dst(2),
    SrcOver(3),
    DstOver(4),
    SrcIn(5),
    DstIn(6),
    SrcOut(7),
    DstOut(8),
    SrcAtop(9),
    DstAtop(10),
    Xor(11),
    Plus(12),
    Modulate(13),
    Screen(14),
    Overlay(15),
    Darken(16),
    Lighten(17),
    ColorDodge(18),
    ColorBurn(19),
    HardLight(20),
    SoftLight(21),
    Difference(22),
    Exclusion(23),
    Multiply(24),
    Hue(25),
    Saturation(26),
    ColorMode(27),
    Luminosity(28),
    LinearLight(100),
    LinearLightWithGreyscale(101),
    DifferenceV2(102),
    LabLightenWithGreyscale(103),
    LabDarkenWithGreyscale(105),
    LabColor(106),
    LinearLightLab(107),
    ColorDodgeV2(118),
    ColorBurnV2(119),
    PlusDarker(120),
    PlusLighter(121),
    ;

    companion object {
        fun fromCode(code: Int): HyperBlendMode =
            entries.firstOrNull { it.code == code } ?: SrcOver
    }
}

@Immutable
data class ColorBlendLayer(
    val color: Color,
    val mode: HyperBlendMode,
) {
    constructor(argb: Int, modeCode: Int) : this(Color(argb), HyperBlendMode.fromCode(modeCode))
}

/**
 * Official HyperOS 4 `ColorBlendToken` presets verbatim from `ColorBlendToken.java`.
 */
object ColorBlendTokens {
    val ColoredRegularLight = listOf(
        ColorBlendLayer(-2052675930, BlendCodes.OVERLAY),
        ColorBlendLayer(486539263, BlendCodes.PLUS_LIGHTER),
    )
    val ColoredRegularDark = listOf(
        ColorBlendLayer(1879048192, BlendCodes.OVERLAY),
        ColorBlendLayer(335544320, BlendCodes.SRC_OVER),
    )
    val PuredThinLight = listOf(
        ColorBlendLayer(812477805, BlendCodes.PLUS_LIGHTER),
        ColorBlendLayer(1593835519, BlendCodes.PLUS_LIGHTER),
        ColorBlendLayer(1728053247, BlendCodes.SRC_OVER),
    )
    val PuredRegularLight = listOf(
        ColorBlendLayer(872020473, BlendCodes.OVERLAY),
        ColorBlendLayer(-1275068417, BlendCodes.HARD_LIGHT),
    )
    val PuredRegularDark = listOf(
        ColorBlendLayer(1962934272, BlendCodes.COLOR_BURN),
        ColorBlendLayer(1375731712, BlendCodes.SRC_OVER),
    )
    val PuredExtraThickLight = listOf(
        ColorBlendLayer(1728053247, BlendCodes.PLUS_LIGHTER),
        ColorBlendLayer(-1711933963, BlendCodes.SRC_OVER),
    )
    val PuredExtraThickDark = listOf(
        ColorBlendLayer(-870770407, BlendCodes.LUMINOSITY),
        ColorBlendLayer(1412510001, BlendCodes.PLUS_LIGHTER),
    )
    val PuredThinGlassLight = listOf(
        ColorBlendLayer(83886080, BlendCodes.PLUS_DARKER),
        ColorBlendLayer(-1711276033, BlendCodes.SOFT_LIGHT),
        ColorBlendLayer(1728053247, BlendCodes.HARD_LIGHT),
    )
    val PuredThinGlassDark = listOf(
        ColorBlendLayer(436207616, BlendCodes.PLUS_DARKER),
        ColorBlendLayer(1716934230, BlendCodes.LUMINOSITY),
        ColorBlendLayer(-1723908289, BlendCodes.OVERLAY),
    )
    val PuredThickGlassLight = listOf(
        ColorBlendLayer(637534208, BlendCodes.PLUS_DARKER),
        ColorBlendLayer(-855638017, BlendCodes.SOFT_LIGHT),
        ColorBlendLayer(-855638017, BlendCodes.HARD_LIGHT),
    )
    val PuredThickGlassDark = listOf(
        ColorBlendLayer(436207616, BlendCodes.PLUS_DARKER),
        ColorBlendLayer(-1722329257, BlendCodes.LUMINOSITY),
        ColorBlendLayer(-1727658490, BlendCodes.SOFT_LIGHT),
    )
    val ExtraHeavyLight = listOf(
        ColorBlendLayer(-1889443744, BlendCodes.COLOR_DODGE),
        ColorBlendLayer(-1543503873, BlendCodes.SRC_OVER),
    )
    val ExtraHeavyDark = listOf(
        ColorBlendLayer(1970500467, BlendCodes.COLOR_BURN),
        ColorBlendLayer(-1979711488, BlendCodes.SRC_OVER),
        ColorBlendLayer(184549375, BlendCodes.SRC_OVER),
    )

    val All: List<Pair<String, List<ColorBlendLayer>>> = listOf(
        "PuredThinGlassLight" to PuredThinGlassLight,
        "PuredThinGlassDark" to PuredThinGlassDark,
        "PuredThickGlassLight" to PuredThickGlassLight,
        "PuredThickGlassDark" to PuredThickGlassDark,
        "PuredRegularLight" to PuredRegularLight,
        "PuredRegularDark" to PuredRegularDark,
        "ExtraHeavyLight" to ExtraHeavyLight,
        "ExtraHeavyDark" to ExtraHeavyDark,
        "ColoredRegularLight" to ColoredRegularLight,
        "ColoredRegularDark" to ColoredRegularDark,
    )

    private object BlendCodes {
        const val SRC_OVER = 3
        const val OVERLAY = 15
        const val COLOR_DODGE = 18
        const val COLOR_BURN = 19
        const val HARD_LIGHT = 20
        const val SOFT_LIGHT = 21
        const val LUMINOSITY = 28
        const val PLUS_DARKER = 120
        const val PLUS_LIGHTER = 121
    }
}
