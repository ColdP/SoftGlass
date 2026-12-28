package btm.m.softglass.shadow

import androidx.annotation.FloatRange
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ObserverModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.observeReads
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import btm.m.softglass.internal.ShapeProvider
import btm.m.softglass.internal.clipOutline
import btm.m.softglass.internal.setBlurRadius
import btm.m.softglass.isRenderEffectSupported
import kotlin.math.ceil

@Immutable
data class Shadow(
    val radius: Dp = 24.dp,
    val offset: DpOffset = DpOffset(0.dp, 4.dp),
    val color: Color = Color.Black.copy(alpha = 0.14f),
    @param:FloatRange(from = 0.0, to = 1.0) val alpha: Float = 1f,
    val blendMode: BlendMode = BlendMode.SrcOver,
) {
    companion object {
        @Stable
        val Default = Shadow()

        /** Matches `ShadowToken.Regular` from HyperOS (`color=0x59000000, offsetY=2, radius=64`). */
        @Stable
        val HyperRegular = Shadow(
            radius = 21.dp,
            offset = DpOffset(0.dp, 2.dp),
            color = Color(0x38000000),
        )

        /** Matches `ShadowToken.High` from HyperOS (`offsetY=4, radius=80`). */
        @Stable
        val HyperHigh = Shadow(
            radius = 26.dp,
            offset = DpOffset(0.dp, 4.dp),
            color = Color(0x45000000),
        )
    }
}

@Immutable
data class InnerShadow(
    val radius: Dp = 12.dp,
    val offset: DpOffset = DpOffset(0.dp, 2.dp),
    val color: Color = Color.Black.copy(alpha = 0.15f),
    @param:FloatRange(from = 0.0, to = 1.0) val alpha: Float = 1f,
    val blendMode: BlendMode = BlendMode.SrcOver,
) {
    companion object {
        @Stable
        val Default = InnerShadow()
    }
}

private val ShadowMaskPaint = Paint().apply {
    blendMode = BlendMode.Clear
}

internal class ShadowElement(
    val shapeProvider: ShapeProvider,
    val shadow: () -> Shadow?,
) : ModifierNodeElement<ShadowNode>() {
    override fun create(): ShadowNode = ShadowNode(shapeProvider, shadow)

    override fun update(node: ShadowNode) {
        node.shapeProvider = shapeProvider
        node.shadow = shadow
        node.observeProps()
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "softGlassShadow"
        properties["shadow"] = shadow
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is ShadowElement && shapeProvider == other.shapeProvider && shadow == other.shadow)

    override fun hashCode(): Int = 31 * shapeProvider.hashCode() + shadow.hashCode()
}

internal class ShadowNode(
    var shapeProvider: ShapeProvider,
    var shadow: () -> Shadow?,
) : DrawModifierNode, ObserverModifierNode, Modifier.Node() {
    private var shadowLayer: GraphicsLayer? = null
    private val paint = Paint()
    private var currentShadow: Shadow? = null
    private var currentShape: Shape? = null

    fun observeProps() {
        if (!isAttached) return
        observeReads {
            currentShadow = shadow()
            currentShape = shapeProvider.shape
        }
    }

    override fun onObservedReadsChanged() {
        observeProps()
        if (isAttached) {
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        val activeShadow = currentShadow ?: shadow() ?: return drawContent()
        val resolvedShape = currentShape ?: shapeProvider.shape
        val layer = shadowLayer
        if (layer != null) {
            val radius = activeShadow.radius.toPx()
            val offsetX = activeShadow.offset.x.toPx()
            val offsetY = activeShadow.offset.y.toPx()
            val shadowSize = IntSize(
                ceil(size.width + radius * 4f + kotlin.math.abs(offsetX)).toInt().coerceAtLeast(1),
                ceil(size.height + radius * 4f + kotlin.math.abs(offsetY)).toInt().coerceAtLeast(1),
            )
            val outline = resolvedShape.createOutline(size, layoutDirection, this)
            paint.color = activeShadow.color
            paint.setBlurRadius(radius)

            layer.alpha = activeShadow.alpha
            layer.blendMode = activeShadow.blendMode
            layer.record(shadowSize) {
                translate(radius * 2f + offsetX, radius * 2f + offsetY) {
                    val canvas = drawContext.canvas
                    canvas.drawOutline(outline, paint)
                    canvas.translate(-offsetX, -offsetY)
                    canvas.drawOutline(outline, ShadowMaskPaint)
                    canvas.translate(offsetX, offsetY)
                }
            }
            translate(-radius * 2f, -radius * 2f) {
                drawLayer(layer)
            }
        }
        drawContent()
    }

    override fun onAttach() {
        shadowLayer = requireGraphicsContext().createGraphicsLayer().apply {
            compositingStrategy = CompositingStrategy.Offscreen
        }
        observeProps()
    }

    override fun onDetach() {
        currentShadow = null
        currentShape = null
        shadowLayer?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
        shadowLayer = null
    }
}

internal class InnerShadowElement(
    val shapeProvider: ShapeProvider,
    val shadow: () -> InnerShadow?,
) : ModifierNodeElement<InnerShadowNode>() {
    override fun create(): InnerShadowNode = InnerShadowNode(shapeProvider, shadow)

    override fun update(node: InnerShadowNode) {
        node.shapeProvider = shapeProvider
        node.shadow = shadow
        node.observeProps()
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "softGlassInnerShadow"
        properties["shadow"] = shadow
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is InnerShadowElement && shapeProvider == other.shapeProvider && shadow == other.shadow)

    override fun hashCode(): Int = 31 * shapeProvider.hashCode() + shadow.hashCode()
}

internal class InnerShadowNode(
    var shapeProvider: ShapeProvider,
    var shadow: () -> InnerShadow?,
) : DrawModifierNode, ObserverModifierNode, Modifier.Node() {
    private var shadowLayer: GraphicsLayer? = null
    private val paint = Paint()
    private var clipPath: Path? = null
    private var prevRadius = Float.NaN
    private var currentShadow: InnerShadow? = null
    private var currentShape: Shape? = null

    fun observeProps() {
        if (!isAttached) return
        observeReads {
            currentShadow = shadow()
            currentShape = shapeProvider.shape
        }
    }

    override fun onObservedReadsChanged() {
        observeProps()
        if (isAttached) {
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (!isRenderEffectSupported()) return
        val activeShadow = currentShadow ?: shadow() ?: return
        val resolvedShape = currentShape ?: shapeProvider.shape
        val layer = shadowLayer ?: return

        val radius = activeShadow.radius.toPx()
        val offsetX = activeShadow.offset.x.toPx()
        val offsetY = activeShadow.offset.y.toPx()
        val outline = resolvedShape.createOutline(size, layoutDirection, this)
        val path = if (outline is Outline.Rounded) {
            clipPath ?: Path().also { clipPath = it }
        } else {
            null
        }
        paint.color = activeShadow.color
        layer.alpha = activeShadow.alpha
        layer.blendMode = activeShadow.blendMode
        if (prevRadius != radius) {
            layer.renderEffect = if (radius > 0f) BlurEffect(radius, radius, TileMode.Decal) else null
            prevRadius = radius
        }
        layer.record {
            val canvas = drawContext.canvas
            canvas.save()
            canvas.clipOutline(outline, path)
            canvas.drawOutline(outline, paint)
            canvas.translate(offsetX, offsetY)
            canvas.drawOutline(outline, ShadowMaskPaint)
            canvas.translate(-offsetX, -offsetY)
            canvas.restore()
        }
        val canvas = drawContext.canvas
        canvas.save()
        canvas.clipOutline(outline, path)
        drawLayer(layer)
        canvas.restore()
    }

    override fun onAttach() {
        shadowLayer = requireGraphicsContext().createGraphicsLayer().apply {
            compositingStrategy = CompositingStrategy.Offscreen
        }
        observeProps()
    }

    override fun onDetach() {
        currentShadow = null
        currentShape = null
        shadowLayer?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
        shadowLayer = null
    }
}
