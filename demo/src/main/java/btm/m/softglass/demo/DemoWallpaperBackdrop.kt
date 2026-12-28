package btm.m.softglass.demo

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource

enum class DemoWallpaper(
    val label: String,
    @param:DrawableRes val drawableRes: Int? = null,
) {
    HyperLight01("流光", R.drawable.wp_hyper_light_01),
    HyperLight02("晨光", R.drawable.wp_hyper_light_02),
    HyperCmfDb("深海", R.drawable.wp_hyper_cmf_db),
    HyperCmfCy("赤焰", R.drawable.wp_hyper_cmf_cy),
    Prism("几何", null),
}

@Composable
fun rememberWallpaperController(): WallpaperController {
    val context = LocalContext.current
    var selected by remember { mutableIntStateOf(0) }
    var customBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()?.let { bmp ->
                customBitmap = bmp
            }
        }
    }

    return remember(picker) {
        WallpaperController(
            getWallpaper = { DemoWallpaper.entries[selected % DemoWallpaper.entries.size] },
            getCustomBitmap = { customBitmap },
            nextWallpaper = {
                customBitmap = null
                selected = (selected + 1) % DemoWallpaper.entries.size
            },
            selectWallpaper = { wp ->
                customBitmap = null
                selected = wp.ordinal
            },
            launchPicker = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
        )
    }
}

class WallpaperController(
    val getWallpaper: () -> DemoWallpaper,
    val getCustomBitmap: () -> ImageBitmap?,
    val nextWallpaper: () -> Unit,
    val selectWallpaper: (DemoWallpaper) -> Unit,
    val launchPicker: () -> Unit,
)

@Composable
fun DemoWallpaperBackground(
    controller: WallpaperController,
    modifier: Modifier = Modifier,
) {
    val customBitmap = controller.getCustomBitmap()
    val wallpaper = controller.getWallpaper()
    when {
        customBitmap != null -> {
            Image(
                bitmap = customBitmap,
                contentDescription = null,
                modifier = modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        wallpaper.drawableRes != null -> {
            Image(
                painter = painterResource(id = wallpaper.drawableRes),
                contentDescription = wallpaper.label,
                modifier = modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        else -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                drawPrismGrid(this)
            }
        }
    }
}

private fun drawPrismGrid(scope: DrawScope) = with(scope) {
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF0E121B), Color(0xFF1C2438), Color(0xFF0B0E16)),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        )
    )
    val cell = size.minDimension / 7f
    val cols = (size.width / cell).toInt() + 2
    val rows = (size.height / cell).toInt() + 2
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val isAlt = (r + c) % 2 == 0
            val hueColor = when ((r * 3 + c) % 5) {
                0 -> Color(0xFF00D1FF)
                1 -> Color(0xFFFF4D8D)
                2 -> Color(0xFFFFD166)
                3 -> Color(0xFF7B61FF)
                else -> Color(0xFF2CEAA3)
            }
            if (isAlt) {
                drawRoundRect(
                    color = hueColor.copy(alpha = 0.30f),
                    topLeft = Offset(c * cell + 6f, r * cell + 6f),
                    size = Size(cell - 12f, cell - 12f),
                    cornerRadius = CornerRadius(18f, 18f),
                )
            }
            drawLine(
                color = Color.White.copy(alpha = 0.14f),
                start = Offset(c * cell, 0f),
                end = Offset(c * cell, size.height),
                strokeWidth = 1.5f,
            )
            drawLine(
                color = Color.White.copy(alpha = 0.14f),
                start = Offset(0f, r * cell),
                end = Offset(size.width, r * cell),
                strokeWidth = 1.5f,
            )
        }
    }
    drawCircle(
        brush = Brush.radialGradient(listOf(Color.White, Color(0xFF00D1FF), Color.Transparent)),
        radius = size.minDimension * 0.36f,
        center = Offset(size.width * 0.72f, size.height * 0.30f),
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFFE57F), Color(0xFFFF4D8D), Color.Transparent)),
        radius = size.minDimension * 0.38f,
        center = Offset(size.width * 0.28f, size.height * 0.65f),
    )
}
