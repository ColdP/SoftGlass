package btm.m.softglass.effects

import androidx.annotation.FloatRange
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorMatrixColorFilter
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import btm.m.softglass.BackdropEffectScope
import btm.m.softglass.ColorBlendLayer
import btm.m.softglass.RuntimeShader
import btm.m.softglass.internal.SoftGlassShaders
import btm.m.softglass.internal.chain
import btm.m.softglass.internal.colorFilterRenderEffect
import btm.m.softglass.internal.runtimeShaderRenderEffect
import btm.m.softglass.isRenderEffectSupported
import btm.m.softglass.isRuntimeShaderSupported
import org.intellij.lang.annotations.Language

fun BackdropEffectScope.effect(effect: RenderEffect) {
    if (!isRenderEffectSupported()) return
    renderEffect = renderEffect.chain(effect)
}

fun BackdropEffectScope.runtimeShaderEffect(
    key: String,
    @Language("AGSL") shaderString: String,
    uniformShaderName: String,
    block: RuntimeShader.() -> Unit,
) {
    if (!isRuntimeShaderSupported()) return
    val shader = obtainRuntimeShader(key, shaderString).apply(block)
    renderEffect = renderEffect.chain(runtimeShaderRenderEffect(shader, uniformShaderName))
}

fun BackdropEffectScope.blur(
    @FloatRange(from = 0.0) radius: Float,
    edgeTreatment: TileMode = TileMode.Clamp,
) {
    if (!isRenderEffectSupported() || radius <= 0f) return
    if (edgeTreatment != TileMode.Clamp || renderEffect != null) {
        if (radius > padding) {
            padding = radius
        }
    }
    renderEffect = BlurEffect(renderEffect, radius, radius, edgeTreatment)
}

fun BackdropEffectScope.colorFilter(colorFilter: ColorFilter) {
    if (!isRenderEffectSupported()) return
    renderEffect = colorFilterRenderEffect(renderEffect, colorFilter)
}

fun BackdropEffectScope.opacity(@FloatRange(from = 0.0, to = 1.0) alpha: Float) {
    colorFilter(
        ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, 0f,
                    0f, 1f, 0f, 0f, 0f,
                    0f, 0f, 1f, 0f, 0f,
                    0f, 0f, 0f, alpha, 0f,
                )
            )
        )
    )
}

fun BackdropEffectScope.colorControls(
    brightness: Float = 0f,
    contrast: Float = 1f,
    saturation: Float = 1f,
) {
    if (brightness == 0f && contrast == 1f && saturation == 1f) return
    colorFilter(colorControlsColorFilter(brightness, contrast, saturation))
}

private val VibrantColorFilter = colorControlsColorFilter(saturation = 1.5f)

fun BackdropEffectScope.vibrancy() {
    colorFilter(VibrantColorFilter)
}

internal fun colorControlsColorFilter(
    brightness: Float = 0f,
    contrast: Float = 1f,
    saturation: Float = 1f,
): ColorFilter {
    val invSat = 1f - saturation
    val r = 0.213f * invSat
    val g = 0.715f * invSat
    val b = 0.072f * invSat
    val c = contrast
    val t = (0.5f - c * 0.5f + brightness) * 255f
    val s = saturation
    val cr = c * r
    val cg = c * g
    val cb = c * b
    val cs = c * s
    return ColorMatrixColorFilter(
        ColorMatrix(
            floatArrayOf(
                cr + cs, cg, cb, 0f, t,
                cr, cg + cs, cb, 0f, t,
                cr, cg, cb + cs, 0f, t,
                0f, 0f, 0f, 1f, 0f,
            )
        )
    )
}

/**
 * Applies a sequence of HyperOS 4 `ColorBlendLayer`s using the exact `SoftGlassColorBlendShader`.
 */
fun BackdropEffectScope.colorBlend(
    layers: List<ColorBlendLayer>,
    hasAlpha: Boolean = true,
) {
    if (!isRuntimeShaderSupported() || layers.isEmpty()) return
    for ((index, layer) in layers.withIndex()) {
        runtimeShaderEffect(
            key = "SoftGlassColorBlend_$index",
            shaderString = SoftGlassShaders.SoftGlassColorBlendShaderString,
            uniformShaderName = "backgroundImage",
        ) {
            setFloatUniform(
                "blendColor",
                layer.color.red,
                layer.color.green,
                layer.color.blue,
                layer.color.alpha,
            )
            setFloatUniform("mode", layer.mode.code.toFloat())
            setFloatUniform("hasAlpha", if (hasAlpha) 1f else 0f)
        }
    }
}
