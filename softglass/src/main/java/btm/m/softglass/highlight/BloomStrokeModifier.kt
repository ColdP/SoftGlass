package btm.m.softglass.highlight

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ObserverModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.observeReads
import androidx.compose.ui.platform.InspectorInfo
import btm.m.softglass.BloomStroke
import btm.m.softglass.RuntimeShaderCacheImpl
import btm.m.softglass.extractCornerRadiiPx
import btm.m.softglass.internal.ShapeProvider
import btm.m.softglass.internal.SoftGlassShaders
import btm.m.softglass.internal.setRuntimeShader
import btm.m.softglass.isRuntimeShaderSupported
import kotlin.math.max
import kotlin.math.sqrt

internal class BloomStrokeElement(
    val shapeProvider: ShapeProvider,
    val bloomStroke: () -> BloomStroke?,
) : ModifierNodeElement<BloomStrokeNode>() {
    override fun create(): BloomStrokeNode = BloomStrokeNode(shapeProvider, bloomStroke)

    override fun update(node: BloomStrokeNode) {
        node.shapeProvider = shapeProvider
        node.bloomStroke = bloomStroke
        node.observeProps()
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "bloomStroke"
        properties["bloomStroke"] = bloomStroke
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is BloomStrokeElement && shapeProvider == other.shapeProvider && bloomStroke == other.bloomStroke)

    override fun hashCode(): Int = 31 * shapeProvider.hashCode() + bloomStroke.hashCode()
}

internal class BloomStrokeNode(
    var shapeProvider: ShapeProvider,
    var bloomStroke: () -> BloomStroke?,
) : DrawModifierNode, ObserverModifierNode, Modifier.Node() {
    private val runtimeShaderCache = RuntimeShaderCacheImpl()
    private val paint = Paint().apply {
        isAntiAlias = true
        blendMode = BlendMode.Plus
    }
    private var currentStroke: BloomStroke? = null
    private var currentShape: Shape? = null

    fun observeProps() {
        if (!isAttached) return
        observeReads {
            currentStroke = bloomStroke()
            currentShape = shapeProvider.shape
        }
    }

    override fun onAttach() {
        observeProps()
    }

    override fun onObservedReadsChanged() {
        observeProps()
        if (isAttached) {
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val activeStroke = currentStroke ?: bloomStroke() ?: return
        val activeShape = currentShape ?: shapeProvider.shape
        if (!isRuntimeShaderSupported()) return
        if (size.width <= 0f || size.height <= 0f) return

        val radii = extractCornerRadiiPx(activeShape, size, layoutDirection, this)
        val strokeWidthPx = max(0.5f, activeStroke.strokeWidthDp * density)
        val innerBlurPx = max(0.5f, activeStroke.normalWidthDp * density)

        // Exact libhwui.so (0x33908 / 0xa40c44..0xa40ca4) offset (-0.5f, -0.7f) before normalizing.
        val l1x = activeStroke.light1DirX - 0.5f
        val l1y = activeStroke.light1DirY - 0.7f
        val l1z = activeStroke.light1DirZ
        val d1Len = sqrt(l1x * l1x + l1y * l1y + l1z * l1z).takeIf { it > 1e-5f } ?: 1f

        val l2x = activeStroke.light2DirX - 0.5f
        val l2y = activeStroke.light2DirY - 0.7f
        val l2z = activeStroke.light2DirZ
        val d2Len = sqrt(l2x * l2x + l2y * l2y + l2z * l2z).takeIf { it > 1e-5f } ?: 1f

        val shader = runtimeShaderCache.obtainRuntimeShader(
            key = "SoftGlassBloomStroke",
            string = SoftGlassShaders.SoftGlassBloomStrokeShaderString,
        ).apply {
            setFloatUniform("uSize", size.width, size.height)
            setFloatUniform("uCornerRadii", radii[0], radii[1], radii[2], radii[3])
            setFloatUniform("uIsSmooth", if (activeStroke.smoothCorners) 1f else 0f)
            setFloatUniform("uStrokeWidth", strokeWidthPx)
            setFloatUniform("uInnerBlurRadius", innerBlurPx)
            setFloatUniform(
                "uStrokeColor",
                activeStroke.strokeColor.red,
                activeStroke.strokeColor.green,
                activeStroke.strokeColor.blue,
                activeStroke.strokeColor.alpha,
            )
            setFloatUniform("uLightDir1", l1x / d1Len, l1y / d1Len, l1z / d1Len)
            setFloatUniform("uLightDir2", l2x / d2Len, l2y / d2Len, l2z / d2Len)
            setFloatUniform(
                "uLightColor1",
                activeStroke.light1Color.red,
                activeStroke.light1Color.green,
                activeStroke.light1Color.blue,
                activeStroke.light1Color.alpha,
            )
            setFloatUniform(
                "uLightColor2",
                activeStroke.light2Color.red,
                activeStroke.light2Color.green,
                activeStroke.light2Color.blue,
                activeStroke.light2Color.alpha,
            )
        }
        paint.setRuntimeShader(null)
        paint.setRuntimeShader(shader)
        drawContext.canvas.drawRect(0f, 0f, size.width, size.height, paint)
    }

    override fun onDetach() {
        currentStroke = null
        currentShape = null
        runtimeShaderCache.clear()
    }
}
