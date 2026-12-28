package btm.m.softglass

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import btm.m.softglass.backdrops.LayerBackdrop
import btm.m.softglass.effects.softGlass
import btm.m.softglass.shadow.InnerShadow
import btm.m.softglass.shadow.Shadow

/**
 * High-level modifier applying HyperOS 4 Soft Glass (柔光玻璃) material rendering to any composable.
 *
 * On Android 13 (API 33+), runs the full verbatim `libhwui.so` shader pipeline:
 * small Gaussian blur -> `applyGlassColorProcess` (with dual-radius Vogel disk) ->
 * `MiGlassFilter` (supercircle SDF, refraction, reflection, directional rim light, press light)
 * plus optional `MiBloomStrokeFilter` rim glow and shadow.
 *
 * On Android 12 (API 31-32), falls back to hardware `BlurEffect` + color controls.
 * On Android 5-11 (API 21-30), draws a graceful translucent surface fallback with subtle rim stroke.
 */
fun Modifier.softGlass(
    backdrop: Backdrop,
    shape: () -> Shape = { RoundedCornerShape(24.dp) },
    params: () -> SoftGlassParams = { SoftGlassTokens.ControlCenterDefault },
    bloomStroke: (() -> BloomStroke?)? = null,
    shadow: (() -> Shadow?)? = { Shadow.HyperRegular },
    innerShadow: (() -> InnerShadow?)? = null,
    pressState: SoftGlassPressState? = null,
    rotationDegrees: () -> Float = { 0f },
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    exportedBackdrop: LayerBackdrop? = null,
    onDrawSurface: (DrawScope.() -> Unit)? = null,
): Modifier {
    return drawBackdrop(
        backdrop = backdrop,
        shape = shape,
        effects = {
            val resolved = params()
            val effectiveParams = if (pressState != null && !resolved.pressLight.isActive) {
                resolved.copy(pressLight = pressState.profile)
            } else {
                resolved
            }
            val pressProgress = pressState?.progress ?: 0f
            val pressCenter = pressState?.center ?: androidx.compose.ui.geometry.Offset.Unspecified
            val hit = pressState?.hit ?: 0f
            val rot = rotationDegrees()
            // Ensure shape is also read in observeReads even when size is Unspecified in onAttach()
            @Suppress("UNUSED_VARIABLE")
            val observedShape = shape
            softGlass(
                params = effectiveParams,
                pressProgress = pressProgress,
                pressCenter = pressCenter,
                hit = hit,
                rotationDegrees = rot,
            )
        },
        bloomStroke = bloomStroke,
        shadow = shadow,
        innerShadow = innerShadow,
        layerBlock = layerBlock,
        exportedBackdrop = exportedBackdrop,
        postLayerModifier = if (pressState != null) Modifier.softGlassPressPointer(pressState) else Modifier,
        onDrawSurface = {
            if (!isRenderEffectSupported()) {
                val p = params()
                val outline = shape().createOutline(size, layoutDirection, this)
                drawOutline(
                    outline = outline,
                    color = p.innerColor.copy(alpha = (p.innerAlpha * 0.28f).coerceIn(0.08f, 0.45f)),
                )
                drawOutline(
                    outline = outline,
                    color = Color.White.copy(alpha = 0.28f),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            onDrawSurface?.invoke(this)
        },
    )
}
