package btm.m.softglass.demo

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import btm.m.softglass.Backdrop
import btm.m.softglass.BloomStrokeTokens
import btm.m.softglass.PressLight
import btm.m.softglass.SoftGlassTokens
import btm.m.softglass.drawPlainBackdrop
import btm.m.softglass.effects.blur
import btm.m.softglass.effects.runtimeShaderEffect
import btm.m.softglass.isRuntimeShaderSupported
import btm.m.softglass.rememberSoftGlassPressState
import btm.m.softglass.shadow.Shadow
import btm.m.softglass.softGlass
import kotlinx.coroutines.launch
import org.intellij.lang.annotations.Language
import kotlin.math.roundToInt

/**
 * Uses the user's system default typeface across all text styles.
 */
internal val HyperFontFamily: FontFamily = FontFamily.Default

/**
 * Strict 3-size body hierarchy paired with a scrollable HyperOS 4 large title.
 */
internal object HyperType {
    val LargeTitle = TextStyle(
        fontFamily = HyperFontFamily,
        fontSize = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        color = Color.White,
    )
    val Title = TextStyle(
        fontFamily = HyperFontFamily,
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
        color = Color.White,
    )
    val Label = TextStyle(
        fontFamily = HyperFontFamily,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color.White,
    )
    val Meta = TextStyle(
        fontFamily = HyperFontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum",
        color = Color.White.copy(alpha = 0.72f),
    )
}

internal val HyperAccentBlue = Color(0xFF3482FF)

@Language("AGSL")
private const val ProgressiveTopMaskShader = """
uniform shader child;
uniform float uHeight;
uniform float uProgress;

half4 main(float2 xy) {
    half4 col = child.eval(xy);
    float normY = clamp(xy.y / max(uHeight, 1.0), 0.0, 1.0);
    float mask = 1.0 - smoothstep(0.55, 1.0, normY);
    float a = mask * clamp(uProgress, 0.0, 1.0);
    return col * half(a);
}
"""

/**
 * Large left-aligned HyperOS 4 screen title inside scrollable page content.
 * Smoothly fades out as it collapses into the centered top bar title.
 */
@Composable
internal fun HyperLargeTitle(
    text: String,
    collapseFraction: Float,
    modifier: Modifier = Modifier,
) {
    val alpha = (1f - collapseFraction * 1.35f).coerceIn(0f, 1f)
    Text(
        text = text,
        style = HyperType.LargeTitle,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .padding(start = 2.dp, top = 4.dp, bottom = 6.dp)
            .graphicsLayer {
                this.alpha = alpha
                translationY = -collapseFraction * 10.dp.toPx()
            },
    )
}

/**
 * HyperOS 4 collapsing top bar with progressive blur backdrop (matches Settings scroll video).
 * Must be placed *outside* the `layerBackdrop(screenBackdrop)` container to avoid recursion.
 */
@Composable
internal fun HyperCollapsingTopBar(
    title: String,
    wallpaperLabel: String,
    collapseFraction: Float,
    glassBackdrop: Backdrop,
    screenBackdrop: Backdrop,
    onNextWallpaper: () -> Unit,
    onPickImage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = collapseFraction.coerceIn(0f, 1f)
    val titleProgress = ((progress - 0.35f) / 0.65f).coerceIn(0f, 1f)
    val density = LocalDensity.current

    Box(modifier = modifier.fillMaxWidth()) {
        // Progressive blur + subtle readability scrim extending 22.dp below the title bar
        if (progress > 0.01f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(bottom = 0.dp)
                    .then(
                        if (isRuntimeShaderSupported()) {
                            Modifier.drawPlainBackdrop(
                                backdrop = screenBackdrop,
                                shape = { RectangleShape },
                                effects = {
                                    blur(26f)
                                    runtimeShaderEffect(
                                        key = "HyperTopProgressiveMask",
                                        shaderString = ProgressiveTopMaskShader,
                                        uniformShaderName = "child",
                                    ) {
                                        setFloatUniform("uHeight", size.height)
                                        setFloatUniform("uProgress", progress)
                                    }
                                },
                            )
                        } else {
                            Modifier
                        }
                    )
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0x52000000).copy(alpha = 0.34f * progress),
                                0.62f to Color(0x38000000).copy(alpha = 0.22f * progress),
                                1.0f to Color.Transparent,
                            )
                        )
                    ),
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(52.dp)
                    .padding(horizontal = 18.dp),
            ) {
                // Centered compact title gliding in as the large title collapses
                Text(
                    text = title,
                    style = HyperType.Title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .graphicsLayer {
                            alpha = titleProgress
                            translationY = lerp(with(density) { 8.dp.toPx() }, 0f, titleProgress)
                        },
                )

                // Right-aligned compact wallpaper controls
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HeaderGlassPill(
                        icon = Icons.Rounded.Wallpaper,
                        label = wallpaperLabel,
                        backdrop = glassBackdrop,
                        onClick = onNextWallpaper,
                    )
                    HeaderGlassIconPill(
                        icon = Icons.Rounded.Image,
                        contentDescription = "相册",
                        backdrop = glassBackdrop,
                        onClick = onPickImage,
                    )
                }
            }
            // Extra feather zone below title bar for smooth progressive blur decay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
            )
        }
    }
}

@Composable
private fun HeaderGlassPill(
    icon: ImageVector,
    label: String,
    backdrop: Backdrop,
    onClick: () -> Unit,
) {
    val pressState = rememberSoftGlassPressState(PressLight.EditPanel)
    Row(
        modifier = Modifier
            .softGlass(
                backdrop = backdrop,
                shape = { RoundedCornerShape(50) },
                params = { SoftGlassTokens.CommonSmallThin },
                bloomStroke = { BloomStrokeTokens.GlassStrokeSmallLight },
                shadow = { Shadow.HyperRegular },
                pressState = pressState,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(15.dp))
        Text(
            text = label,
            style = HyperType.Meta.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
    }
}

@Composable
private fun HeaderGlassIconPill(
    icon: ImageVector,
    contentDescription: String,
    backdrop: Backdrop,
    onClick: () -> Unit,
) {
    val pressState = rememberSoftGlassPressState(PressLight.EditPanel)
    Box(
        modifier = Modifier
            .size(32.dp)
            .softGlass(
                backdrop = backdrop,
                shape = { CircleShape },
                params = { SoftGlassTokens.CommonSmallThin },
                bloomStroke = { BloomStrokeTokens.GlassStrokeSmallLight },
                shadow = { Shadow.HyperRegular },
                pressState = pressState,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = Color.White, modifier = Modifier.size(16.dp))
    }
}

/**
 * Authentic HyperOS 4 capsule slider with smooth clipped active fill and fresh gesture callbacks.
 */
@Composable
internal fun HyperSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueFormatter: (Float) -> String = { "%.2f".format(it) },
) {
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestRange by rememberUpdatedState(range)
    var isDragging by remember { mutableStateOf(false) }

    val span = (range.endInclusive - range.start).coerceAtLeast(1e-5f)
    val fraction = ((value - range.start) / span).coerceIn(0f, 1f)
    val animatedHeight by animateDpAsState(
        targetValue = if (isDragging) 28.dp else 26.dp,
        animationSpec = spring(stiffness = 520f, dampingRatio = 0.8f),
        label = "sliderHeight",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = HyperType.Label.copy(color = Color.White.copy(alpha = 0.92f)))
            Text(
                text = valueFormatter(value),
                style = HyperType.Meta.copy(color = Color.White.copy(alpha = 0.86f)),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(animatedHeight)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.16f))
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val r = latestRange
                        val s = (r.endInclusive - r.start).coerceAtLeast(1e-5f)
                        val t = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        latestOnValueChange(r.start + t * s)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { start ->
                            isDragging = true
                            val r = latestRange
                            val s = (r.endInclusive - r.start).coerceAtLeast(1e-5f)
                            val t = (start.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            latestOnValueChange(r.start + t * s)
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val r = latestRange
                            val s = (r.endInclusive - r.start).coerceAtLeast(1e-5f)
                            val t = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            latestOnValueChange(r.start + t * s)
                        },
                    )
                },
        ) {
            val fillColor = Color.White.copy(alpha = if (isDragging) 0.94f else 0.86f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val fillW = size.width * fraction
                if (fillW > 0f) {
                    drawRect(
                        color = fillColor,
                        size = Size(fillW, size.height),
                    )
                }
                if (isDragging && fraction > 0.06f && fraction < 0.97f) {
                    val gripW = 3.dp.toPx()
                    val gripH = 12.dp.toPx()
                    val gripX = (fillW - 8.dp.toPx() - gripW).coerceAtLeast(4.dp.toPx())
                    val gripY = (size.height - gripH) * 0.5f
                    drawRoundRect(
                        color = Color(0x40000000),
                        topLeft = Offset(gripX, gripY),
                        size = Size(gripW, gripH),
                        cornerRadius = CornerRadius(gripW * 0.5f, gripW * 0.5f),
                    )
                }
            }
        }
    }
}

/**
 * Authentic HyperOS 4 pill switch (`48.dp x 26.dp`).
 */
@Composable
internal fun HyperSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) HyperAccentBlue else Color.White.copy(alpha = 0.22f),
        animationSpec = spring(stiffness = 500f, dampingRatio = 0.85f),
        label = "switchTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        animationSpec = spring(stiffness = 520f, dampingRatio = 0.78f),
        label = "switchThumb",
    )

    Box(
        modifier = modifier
            .width(48.dp)
            .height(26.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

/**
 * Connected draggable frosted segmented control (TabRow).
 * Supports both tap-to-switch and smooth horizontal drag scrubbing with press-shrink feedback.
 */
@Composable
internal fun HyperSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = items.size.coerceAtLeast(1)
    val latestOnSelected by rememberUpdatedState(onSelected)
    val latestCount by rememberUpdatedState(count)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val dragPos = remember { Animatable(selectedIndex.coerceIn(0, count - 1).toFloat()) }
    val pressAnim = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(selectedIndex, count) {
        if (!isDragging) {
            dragPos.animateTo(
                targetValue = selectedIndex.coerceIn(0, count - 1).toFloat(),
                animationSpec = spring(stiffness = 460f, dampingRatio = 0.82f),
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.12f))
            .pointerInput(count) {
                val padPx = with(density) { 3.dp.toPx() }
                val innerW = (size.width.toFloat() - padPx * 2f).coerceAtLeast(1f)
                val segWidthPx = (innerW / latestCount).coerceAtLeast(1f)
                var lastEmitted = -1

                detectHorizontalDragGestures(
                    onDragStart = { start ->
                        isDragging = true
                        val maxIdx = (latestCount - 1).toFloat()
                        val frac = ((start.x - padPx) / segWidthPx - 0.5f).coerceIn(0f, maxIdx)
                        lastEmitted = frac.roundToInt().coerceIn(0, latestCount - 1)
                        latestOnSelected(lastEmitted)
                        scope.launch {
                            launch { dragPos.animateTo(frac, spring(stiffness = 900f, dampingRatio = 0.9f)) }
                            launch { pressAnim.animateTo(1f, spring(stiffness = 800f, dampingRatio = 0.85f)) }
                        }
                    },
                    onDragEnd = {
                        val targetIdx = dragPos.targetValue.roundToInt().coerceIn(0, latestCount - 1)
                        isDragging = false
                        latestOnSelected(targetIdx)
                        scope.launch {
                            launch { dragPos.animateTo(targetIdx.toFloat(), spring(stiffness = 460f, dampingRatio = 0.82f)) }
                            launch { pressAnim.animateTo(0f, spring(stiffness = 600f, dampingRatio = 0.85f)) }
                        }
                    },
                    onDragCancel = {
                        val targetIdx = dragPos.targetValue.roundToInt().coerceIn(0, latestCount - 1)
                        isDragging = false
                        latestOnSelected(targetIdx)
                        scope.launch {
                            launch { dragPos.animateTo(targetIdx.toFloat(), spring(stiffness = 460f, dampingRatio = 0.82f)) }
                            launch { pressAnim.animateTo(0f, spring(stiffness = 600f, dampingRatio = 0.85f)) }
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val maxIdx = (latestCount - 1).toFloat()
                        val next = (dragPos.targetValue + dragAmount / segWidthPx).coerceIn(0f, maxIdx)
                        val liveIdx = next.roundToInt().coerceIn(0, latestCount - 1)
                        if (liveIdx != lastEmitted) {
                            lastEmitted = liveIdx
                            latestOnSelected(liveIdx)
                        }
                        scope.launch {
                            dragPos.snapTo(next)
                        }
                    },
                )
            }
            .padding(3.dp),
    ) {
        val segWidthPx = with(density) { (maxWidth / count).toPx() }
        val indicatorScale = lerp(1f, 0.94f, pressAnim.value)
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX = dragPos.value * segWidthPx
                    scaleX = indicatorScale
                    scaleY = indicatorScale
                }
                .width(maxWidth / count)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.24f)),
        )
        Row(modifier = Modifier.fillMaxSize()) {
            items.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelected(idx) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = HyperType.Meta.copy(
                            color = Color.White.copy(alpha = if (selected) 1f else 0.72f),
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
