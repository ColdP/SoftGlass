package btm.m.softglass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * HyperOS 4 `MiBloomStroke` rim-light overlay specification matching all 21 floats of
 * `HyperBloomStrokeUtils` / `MaterialConfig.BloomStrokeConfig`.
 */
@Immutable
data class BloomStroke(
    val strokeWidthDp: Float = 0.8f,
    val gradientDegree: Float = 24.0f,
    val strokeColor: Color = Color.White.copy(alpha = 0.1f),
    val normalWidthDp: Float = 1.2f,
    val light1DirX: Float = 0.2f,
    val light1DirY: Float = 0.5f,
    val light1DirZ: Float = 0.0f,
    val light1Color: Color = Color.White.copy(alpha = 0.6f),
    val light2DirX: Float = 0.5f,
    val light2DirY: Float = 0.9f,
    val light2DirZ: Float = -0.5f,
    val light2Color: Color = Color.White.copy(alpha = 0.05f),
    val smoothCorners: Boolean = true,
) {
    /** Converts back to the raw 21-float HyperOS `setMiBloomStroke` array (dp units). */
    fun toHyperOsArray(): FloatArray = floatArrayOf(
        strokeWidthDp,
        gradientDegree,
        strokeColor.red,
        strokeColor.green,
        strokeColor.blue,
        strokeColor.alpha,
        normalWidthDp,
        light1DirX,
        light1DirY,
        light1DirZ,
        light1Color.red,
        light1Color.green,
        light1Color.blue,
        light1Color.alpha,
        light2DirX,
        light2DirY,
        light2DirZ,
        light2Color.red,
        light2Color.green,
        light2Color.blue,
        light2Color.alpha,
    )

    companion object {
        const val HYPEROS_PARAM_COUNT = 21

        fun fromHyperOsArray(params: FloatArray, smoothCorners: Boolean = true): BloomStroke {
            require(params.size >= HYPEROS_PARAM_COUNT) {
                "Expected at least $HYPEROS_PARAM_COUNT floats for BloomStroke, got ${params.size}"
            }
            return BloomStroke(
                strokeWidthDp = params[0],
                gradientDegree = params[1],
                strokeColor = Color(
                    red = params[2].coerceIn(0f, 1f),
                    green = params[3].coerceIn(0f, 1f),
                    blue = params[4].coerceIn(0f, 1f),
                    alpha = params[5].coerceIn(0f, 1f),
                ),
                normalWidthDp = params[6],
                light1DirX = params[7],
                light1DirY = params[8],
                light1DirZ = params[9],
                light1Color = Color(
                    red = params[10].coerceIn(0f, 1f),
                    green = params[11].coerceIn(0f, 1f),
                    blue = params[12].coerceIn(0f, 1f),
                    alpha = params[13].coerceIn(0f, 1f),
                ),
                light2DirX = params[14],
                light2DirY = params[15],
                light2DirZ = params[16],
                light2Color = Color(
                    red = params[17].coerceIn(0f, 1f),
                    green = params[18].coerceIn(0f, 1f),
                    blue = params[19].coerceIn(0f, 1f),
                    alpha = params[20].coerceIn(0f, 1f),
                ),
                smoothCorners = smoothCorners,
            )
        }
    }
}

/**
 * Official HyperOS 4 `BloomStrokeToken` presets verbatim from `BloomStrokeToken.java`
 * and `MiBackgroundStyle.java`.
 */
object BloomStrokeTokens {
    val GlassStrokeBigLight = BloomStroke.fromHyperOsArray(
        floatArrayOf(0.8f, 24.0f, 1.0f, 1.0f, 1.0f, 0.1f, 1.2f, 0.2f, 0.5f, 0.0f, 1.0f, 1.0f, 1.0f, 0.6f, 0.5f, 0.9f, -0.5f, 1.0f, 1.0f, 1.0f, 0.05f)
    )
    val GlassStrokeMiddleLight = BloomStroke.fromHyperOsArray(
        floatArrayOf(0.8f, 24.0f, 1.0f, 1.0f, 1.0f, 0.1f, 1.2f, 0.2f, 0.5f, 0.0f, 1.0f, 1.0f, 1.0f, 0.5f, 0.7f, 0.8f, 0.0f, 1.0f, 1.0f, 1.0f, 0.3f)
    )
    val GlassStrokeSmallLight = BloomStroke.fromHyperOsArray(
        floatArrayOf(0.8f, 24.0f, 1.0f, 1.0f, 1.0f, 0.05f, 1.2f, 0.2f, 0.5f, 0.0f, 1.0f, 1.0f, 1.0f, 0.6f, 0.5f, 0.95f, -0.5f, 1.0f, 1.0f, 1.0f, 0.35f)
    )
    val GlassStrokeMiddleDark = BloomStroke.fromHyperOsArray(
        floatArrayOf(0.8f, 24.0f, 1.0f, 1.0f, 1.0f, 0.1f, 1.2f, 0.2f, 0.5f, 0.0f, 1.0f, 1.0f, 1.0f, 0.4f, 0.7f, 0.8f, 0.0f, 1.0f, 1.0f, 1.0f, 0.2f)
    )
    val GlassStrokeSmallDark = BloomStroke.fromHyperOsArray(
        floatArrayOf(0.8f, 24.0f, 1.0f, 1.0f, 1.0f, 0.05f, 1.2f, 0.2f, 0.5f, 0.0f, 1.0f, 1.0f, 1.0f, 0.6f, 0.5f, 0.95f, -0.36f, 1.0f, 1.0f, 1.0f, 0.25f)
    )
    val SystemUiDefault = BloomStroke.fromHyperOsArray(
        floatArrayOf(3.0f, 180.0f, 1.0f, 1.0f, 1.0f, 0.05f, 8.0f, 0.5f, 0.5f, -0.5f, 1.0f, 1.0f, 1.0f, 0.6f, 0.5f, 0.95f, -0.5f, 1.0f, 1.0f, 1.0f, 0.35f)
    )
}
