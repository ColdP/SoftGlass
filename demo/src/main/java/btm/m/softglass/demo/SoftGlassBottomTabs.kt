package btm.m.softglass.demo

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import btm.m.softglass.Backdrop
import btm.m.softglass.BloomStrokeTokens
import btm.m.softglass.SoftGlassParams
import btm.m.softglass.SoftGlassTokens
import btm.m.softglass.shadow.Shadow
import btm.m.softglass.softGlass
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

internal data class SoftGlassTabItem(
    val title: String,
    val icon: ImageVector,
)

private class DampedTabDragAnimation(
    private val animationScope: CoroutineScope,
    initialValue: Float,
    val valueRange: ClosedFloatingPointRange<Float>,
    visibilityThreshold: Float = 0.001f,
    private val initialScale: Float = 1f,
    private val pressedScale: Float = 0.92f,
) {
    private val valueAnimationSpec = spring(1f, 900f, visibilityThreshold)
    private val velocityAnimationSpec = spring(0.55f, 320f, visibilityThreshold * 10f)
    private val pressProgressAnimationSpec = spring(1f, 900f, 0.001f)
    private val scaleXAnimationSpec = spring(0.7f, 340f, 0.001f)
    private val scaleYAnimationSpec = spring(0.75f, 340f, 0.001f)

    private val valueAnimation = Animatable(initialValue, visibilityThreshold)
    private val velocityAnimation = Animatable(0f, 5f)
    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val scaleXAnimation = Animatable(initialScale, 0.001f)
    private val scaleYAnimation = Animatable(initialScale, 0.001f)

    private val mutatorMutex = MutatorMutex()
    private val velocityTracker = VelocityTracker()

    val value: Float get() = valueAnimation.value
    val targetValue: Float get() = valueAnimation.targetValue
    val pressProgress: Float get() = pressProgressAnimation.value
    val scaleX: Float get() = scaleXAnimation.value
    val scaleY: Float get() = scaleYAnimation.value
    val velocity: Float get() = velocityAnimation.value

    fun press() {
        velocityTracker.resetTracking()
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(pressedScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(pressedScale, scaleYAnimationSpec) }
        }
    }

    fun release() {
        animationScope.launch {
            withFrameNanos { }
            if (value != targetValue) {
                val threshold = (valueRange.endInclusive - valueRange.start) * 0.025f
                snapshotFlow { valueAnimation.value }
                    .filter { abs(it - valueAnimation.targetValue) < threshold }
                    .first()
            }
            launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(initialScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(initialScale, scaleYAnimationSpec) }
        }
    }

    fun updateValue(newValue: Float) {
        val target = newValue.coerceIn(valueRange)
        animationScope.launch {
            valueAnimation.animateTo(target, valueAnimationSpec) { updateVelocity() }
        }
    }

    fun animateToValue(newValue: Float) {
        animationScope.launch {
            mutatorMutex.mutate {
                press()
                val target = newValue.coerceIn(valueRange)
                launch { valueAnimation.animateTo(target, valueAnimationSpec) }
                if (velocity != 0f) {
                    launch { velocityAnimation.animateTo(0f, velocityAnimationSpec) }
                }
                release()
            }
        }
    }

    private fun updateVelocity() {
        velocityTracker.addPosition(
            SystemClock.uptimeMillis(),
            Offset(value, 0f),
        )
        val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1f)
        val targetVelocity = velocityTracker.calculateVelocity().x / span
        animationScope.launch {
            velocityAnimation.animateTo(targetVelocity, velocityAnimationSpec)
        }
    }
}

private val CapsuleShape = RoundedCornerShape(50)

/**
 * Floating draggable Soft Glass bottom navigation bar.
 * - Outer bar uses the real unmodified [SoftGlassTokens] parameters passed via [params].
 * - Selected indicator is a plain semi-transparent capsule (no nested backdrop refraction).
 * - Holding and dragging gently **shrinks** both the indicator capsule (0.92x) and bar (0.985x).
 */
@Composable
internal fun SoftGlassBottomTabs(
    tabs: List<SoftGlassTabItem>,
    selectedTabIndex: () -> Int,
    onTabSelected: (index: Int) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    params: () -> SoftGlassParams = { SoftGlassTokens.CommonSmallThin },
) {
    val tabsCount = tabs.size
    require(tabsCount >= 2) { "SoftGlassBottomTabs requires at least 2 tabs" }

    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val animationScope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val horizontalPadPx = with(density) { 4.dp.toPx() }
        val maxWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val tabWidthPx = ((maxWidthPx - horizontalPadPx * 2f) / tabsCount).coerceAtLeast(1f)

        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density, maxWidthPx) {
            derivedStateOf {
                val fraction = (offsetAnimation.value / maxWidthPx).coerceIn(-1f, 1f)
                with(density) {
                    3.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                }
            }
        }

        var currentIndex by remember { mutableIntStateOf(selectedTabIndex().coerceIn(0, tabsCount - 1)) }
        val dragAnim = remember(animationScope, tabsCount) {
            DampedTabDragAnimation(
                animationScope = animationScope,
                initialValue = currentIndex.toFloat(),
                valueRange = 0f..(tabsCount - 1).toFloat(),
                pressedScale = 0.92f,
            )
        }

        LaunchedEffect(selectedTabIndex) {
            snapshotFlow { selectedTabIndex().coerceIn(0, tabsCount - 1) }
                .collectLatest { idx ->
                    if (idx != currentIndex) {
                        currentIndex = idx
                    }
                }
        }
        LaunchedEffect(dragAnim) {
            snapshotFlow { currentIndex }
                .drop(1)
                .collectLatest { idx ->
                    dragAnim.animateToValue(idx.toFloat())
                    onTabSelected(idx)
                }
        }

        val dragModifier = Modifier.pointerInput(tabsCount, tabWidthPx, isLtr) {
            detectHorizontalDragGestures(
                onDragStart = { startOffset ->
                    val startFraction = ((startOffset.x - horizontalPadPx) / tabWidthPx - 0.5f)
                        .let { if (isLtr) it else (tabsCount - 1) - it }
                        .coerceIn(0f, (tabsCount - 1).toFloat())
                    dragAnim.updateValue(startFraction)
                    dragAnim.press()
                },
                onDragEnd = {
                    val targetIdx = dragAnim.targetValue.roundToInt().coerceIn(0, tabsCount - 1)
                    if (targetIdx != currentIndex) {
                        currentIndex = targetIdx
                    } else {
                        dragAnim.animateToValue(targetIdx.toFloat())
                    }
                    dragAnim.release()
                    animationScope.launch {
                        offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                    }
                },
                onDragCancel = {
                    val targetIdx = dragAnim.targetValue.roundToInt().coerceIn(0, tabsCount - 1)
                    dragAnim.animateToValue(targetIdx.toFloat())
                    dragAnim.release()
                    animationScope.launch {
                        offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                    }
                },
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()
                    val deltaTabs = dragAmount / tabWidthPx * if (isLtr) 1f else -1f
                    dragAnim.updateValue((dragAnim.targetValue + deltaTabs).coerceIn(0f, (tabsCount - 1).toFloat()))
                    animationScope.launch {
                        offsetAnimation.snapTo(offsetAnimation.value + dragAmount)
                    }
                },
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = panelOffset
                    val pressScale = lerp(1f, 0.985f, dragAnim.pressProgress)
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .softGlass(
                    backdrop = backdrop,
                    shape = { CapsuleShape },
                    params = params,
                    bloomStroke = { BloomStrokeTokens.GlassStrokeSmallLight },
                    shadow = { Shadow.HyperHigh },
                )
                .then(dragModifier)
                .padding(4.dp),
        ) {
            // Plain semi-transparent capsule indicator with press-shrink + velocity squash
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = if (isLtr) {
                            dragAnim.value * tabWidthPx
                        } else {
                            (tabsCount - 1 - dragAnim.value) * tabWidthPx
                        }
                        scaleX = dragAnim.scaleX
                        scaleY = dragAnim.scaleY
                        val vel = (dragAnim.velocity / 12f).coerceIn(-1f, 1f)
                        scaleX *= 1f - (abs(vel) * 0.06f)
                        scaleY *= 1f - (abs(vel) * 0.04f)
                    }
                    .fillMaxHeight()
                    .fillMaxWidth(1f / tabsCount)
                    .clip(CapsuleShape)
                    .background(Color.White.copy(alpha = 0.24f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.30f), CapsuleShape),
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, tab ->
                    val selected = index == currentIndex
                    val itemScale = lerp(1f, 0.95f, dragAnim.pressProgress)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                currentIndex = index
                            }
                            .graphicsLayer {
                                scaleX = itemScale
                                scaleY = itemScale
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.title,
                            tint = Color.White.copy(alpha = if (selected) 1f else 0.72f),
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.title,
                            color = Color.White.copy(alpha = if (selected) 1f else 0.72f),
                            fontFamily = HyperFontFamily,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
