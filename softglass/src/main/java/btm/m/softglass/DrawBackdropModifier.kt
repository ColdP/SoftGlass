package btm.m.softglass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ObserverModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.invalidatePlacement
import androidx.compose.ui.node.observeReads
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import btm.m.softglass.backdrops.LayerBackdrop
import btm.m.softglass.highlight.BloomStrokeElement
import btm.m.softglass.internal.ShapeProvider
import btm.m.softglass.internal.recordLayer
import btm.m.softglass.shadow.InnerShadow
import btm.m.softglass.shadow.InnerShadowElement
import btm.m.softglass.shadow.Shadow
import btm.m.softglass.shadow.ShadowElement

private val DefaultOnDrawBackdrop: DrawScope.(DrawScope.() -> Unit) -> Unit = { it() }

fun Modifier.drawPlainBackdrop(
    backdrop: Backdrop,
    shape: () -> Shape,
    effects: BackdropEffectScope.() -> Unit,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    exportedBackdrop: LayerBackdrop? = null,
    onDrawBehind: (DrawScope.() -> Unit)? = null,
    onDrawBackdrop: DrawScope.(drawBackdrop: DrawScope.() -> Unit) -> Unit = DefaultOnDrawBackdrop,
    onDrawSurface: (DrawScope.() -> Unit)? = null,
    onDrawFront: (DrawScope.() -> Unit)? = null,
): Modifier {
    val shapeProvider = ShapeProvider(shape)
    return this
        .then(if (layerBlock != null) Modifier.graphicsLayer(layerBlock) else Modifier)
        .then(
            DrawBackdropElement(
                backdrop = backdrop,
                shapeProvider = shapeProvider,
                effects = effects,
                layerBlock = layerBlock,
                exportedBackdrop = exportedBackdrop,
                onDrawBehind = onDrawBehind,
                onDrawBackdrop = onDrawBackdrop,
                onDrawSurface = onDrawSurface,
                onDrawFront = onDrawFront,
            )
        )
}

fun Modifier.drawBackdrop(
    backdrop: Backdrop,
    shape: () -> Shape,
    effects: BackdropEffectScope.() -> Unit,
    bloomStroke: (() -> BloomStroke?)? = null,
    shadow: (() -> Shadow?)? = { Shadow.HyperRegular },
    innerShadow: (() -> InnerShadow?)? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    exportedBackdrop: LayerBackdrop? = null,
    onDrawBehind: (DrawScope.() -> Unit)? = null,
    onDrawBackdrop: DrawScope.(drawBackdrop: DrawScope.() -> Unit) -> Unit = DefaultOnDrawBackdrop,
    onDrawSurface: (DrawScope.() -> Unit)? = null,
    onDrawFront: (DrawScope.() -> Unit)? = null,
    postLayerModifier: Modifier = Modifier,
): Modifier {
    val shapeProvider = ShapeProvider(shape)
    return this
        .then(if (layerBlock != null) Modifier.graphicsLayer(layerBlock) else Modifier)
        .then(postLayerModifier)
        .then(if (innerShadow != null) InnerShadowElement(shapeProvider, innerShadow) else Modifier)
        .then(if (shadow != null) ShadowElement(shapeProvider, shadow) else Modifier)
        .then(if (bloomStroke != null) BloomStrokeElement(shapeProvider, bloomStroke) else Modifier)
        .then(
            DrawBackdropElement(
                backdrop = backdrop,
                shapeProvider = shapeProvider,
                effects = effects,
                layerBlock = layerBlock,
                exportedBackdrop = exportedBackdrop,
                onDrawBehind = onDrawBehind,
                onDrawBackdrop = onDrawBackdrop,
                onDrawSurface = onDrawSurface,
                onDrawFront = onDrawFront,
            )
        )
}

private class DrawBackdropElement(
    val backdrop: Backdrop,
    val shapeProvider: ShapeProvider,
    val effects: BackdropEffectScope.() -> Unit,
    val layerBlock: (GraphicsLayerScope.() -> Unit)?,
    val exportedBackdrop: LayerBackdrop?,
    val onDrawBehind: (DrawScope.() -> Unit)?,
    val onDrawBackdrop: DrawScope.(drawBackdrop: DrawScope.() -> Unit) -> Unit,
    val onDrawSurface: (DrawScope.() -> Unit)?,
    val onDrawFront: (DrawScope.() -> Unit)?,
) : ModifierNodeElement<DrawBackdropNode>() {
    override fun create(): DrawBackdropNode = DrawBackdropNode(
        backdrop, shapeProvider, effects, layerBlock, exportedBackdrop,
        onDrawBehind, onDrawBackdrop, onDrawSurface, onDrawFront,
    )

    override fun update(node: DrawBackdropNode) {
        node.backdrop = backdrop
        node.shapeProvider = shapeProvider
        node.effects = effects
        node.layerBlock = layerBlock
        if (node.exportedBackdrop != exportedBackdrop) {
            node.exportedBackdrop?.layerCoordinates = null
            node.exportedBackdrop = exportedBackdrop
        }
        node.onDrawBehind = onDrawBehind
        node.onDrawBackdrop = onDrawBackdrop
        node.onDrawSurface = onDrawSurface
        node.onDrawFront = onDrawFront
        node.invalidateDrawCache()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "drawBackdrop"
        properties["backdrop"] = backdrop
        properties["effects"] = effects
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DrawBackdropElement) return false
        return backdrop == other.backdrop &&
            shapeProvider == other.shapeProvider &&
            effects == other.effects &&
            layerBlock == other.layerBlock &&
            exportedBackdrop == other.exportedBackdrop &&
            onDrawBehind == other.onDrawBehind &&
            onDrawBackdrop == other.onDrawBackdrop &&
            onDrawSurface == other.onDrawSurface &&
            onDrawFront == other.onDrawFront
    }

    override fun hashCode(): Int {
        var r = backdrop.hashCode()
        r = 31 * r + shapeProvider.hashCode()
        r = 31 * r + effects.hashCode()
        r = 31 * r + (layerBlock?.hashCode() ?: 0)
        r = 31 * r + (exportedBackdrop?.hashCode() ?: 0)
        r = 31 * r + (onDrawBehind?.hashCode() ?: 0)
        r = 31 * r + onDrawBackdrop.hashCode()
        r = 31 * r + (onDrawSurface?.hashCode() ?: 0)
        r = 31 * r + (onDrawFront?.hashCode() ?: 0)
        return r
    }
}

private class DrawBackdropNode(
    var backdrop: Backdrop,
    var shapeProvider: ShapeProvider,
    var effects: BackdropEffectScope.() -> Unit,
    var layerBlock: (GraphicsLayerScope.() -> Unit)?,
    var exportedBackdrop: LayerBackdrop?,
    var onDrawBehind: (DrawScope.() -> Unit)?,
    var onDrawBackdrop: DrawScope.(drawBackdrop: DrawScope.() -> Unit) -> Unit,
    var onDrawSurface: (DrawScope.() -> Unit)?,
    var onDrawFront: (DrawScope.() -> Unit)?,
) : LayoutModifierNode, DrawModifierNode, GlobalPositionAwareModifierNode, ObserverModifierNode, Modifier.Node() {

    private val effectScope = object : BackdropEffectScopeImpl() {
        override val shape: Shape get() = shapeProvider.shape
    }

    private var graphicsLayer: GraphicsLayer? = null

    private val layoutLayerBlock: GraphicsLayerScope.() -> Unit = {
        clip = true
        shape = shapeProvider.shape
        compositingStrategy = CompositingStrategy.Offscreen
    }

    private var layoutCoordinates: LayoutCoordinates? by mutableStateOf(null, neverEqualPolicy())
    private var padding: Float = 0f
    private var lastShape: Shape? = null

    private val recordBackdropBlock: DrawScope.() -> Unit = {
        val canvas = drawContext.canvas
        val pad = padding
        if (pad != 0f) {
            canvas.translate(pad, pad)
        }
        onDrawBackdrop {
            with(backdrop) {
                drawBackdrop(effectScope, layoutCoordinates, layerBlock)
            }
        }
        if (pad != 0f) {
            canvas.translate(-pad, -pad)
        }
    }

    private val drawBackdropLayer: DrawScope.() -> Unit = {
        val layer = graphicsLayer
        if (layer != null) {
            val padInt = padding.toInt()
            val recordSize = IntSize(
                (size.width.toInt() + padInt * 2).coerceAtLeast(1),
                (size.height.toInt() + padInt * 2).coerceAtLeast(1),
            )
            recordLayer(this@DrawBackdropNode, layer, recordSize, recordBackdropBlock)
            layer.topLeft = if (padInt != 0) IntOffset(-padInt, -padInt) else IntOffset.Zero
            drawLayer(layer)
        }
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(IntOffset.Zero, layerBlock = layoutLayerBlock)
        }
    }

    override fun ContentDrawScope.draw() {
        if (effectScope.update(this)) {
            updateEffects()
        }

        onDrawBehind?.invoke(this)
        drawBackdropLayer()
        onDrawSurface?.invoke(this)
        drawContent()
        onDrawFront?.invoke(this)

        exportedBackdrop?.graphicsLayer?.let { layer ->
            recordLayer(this@DrawBackdropNode, layer) {
                onDrawBehind?.invoke(this)
                drawBackdropLayer()
                onDrawSurface?.invoke(this)
                onDrawFront?.invoke(this)
            }
        }
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        if (coordinates.isAttached) {
            layoutCoordinates = if (backdrop.isCoordinatesDependent) coordinates else null
            exportedBackdrop?.layerCoordinates = coordinates
        }
    }

    override fun onObservedReadsChanged() {
        invalidateDrawCache()
    }

    fun invalidateDrawCache() {
        if (!isAttached) return
        val prevShape = lastShape
        val currentShape = shapeProvider.shape
        if (prevShape != null && currentShape != prevShape) {
            lastShape = currentShape
            invalidatePlacement()
        }
        observeEffects()
        invalidateDraw()
    }

    private fun observeEffects() {
        if (!isAttached) return
        observeReads { updateEffects() }
    }

    private fun updateEffects() {
        val currentShape = shapeProvider.shape
        if (lastShape != null && lastShape != currentShape) {
            invalidatePlacement()
        }
        lastShape = currentShape
        if (!isRenderEffectSupported()) return
        effectScope.apply(effects)
        graphicsLayer?.renderEffect = effectScope.renderEffect
        padding = effectScope.padding
    }

    override fun onAttach() {
        graphicsLayer = requireGraphicsContext().createGraphicsLayer()
        observeEffects()
    }

    override fun onDetach() {
        graphicsLayer?.let {
            requireGraphicsContext().releaseGraphicsLayer(it)
            graphicsLayer = null
        }
        effectScope.reset()
        padding = 0f
        lastShape = null
        layoutCoordinates = null
        exportedBackdrop?.layerCoordinates = null
    }
}
