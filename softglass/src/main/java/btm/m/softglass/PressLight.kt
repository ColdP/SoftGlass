package btm.m.softglass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * HyperOS 4 press-light shader parameters matching slots `37..41` of `MiGlass` and `shader_7.glsl`.
 */
@Immutable
data class PressLight(
    val centerFall: Float = 0f,
    val centerStrength: Float = 0f,
    val centerPeak: Float = 0f,
    val ringStrength0: Float = 0f,
    val ringStrength1: Float = 0f,
) {
    val isActive: Boolean
        get() = centerStrength > 0f || centerPeak > 0f || ringStrength0 > 0f || ringStrength1 > 0f

    companion object {
        val None = PressLight(0f, 0f, 0f, 0f, 0f)

        /** Verbatim `MAIN_PANEL_LIGHT_PARAMS` from `MiBackgroundStyle.java`. */
        val MainPanel = PressLight(
            centerFall = 1.3f,
            centerStrength = 1.4f,
            centerPeak = 0.08f,
            ringStrength0 = 0.08f,
            ringStrength1 = 0.08f,
        )

        /** Verbatim `EDIT_PANEL_LIGHT_PARAMS` from `MiBackgroundStyle.java`. */
        val EditPanel = PressLight(
            centerFall = 0.4f,
            centerStrength = 0.9f,
            centerPeak = 0.01f,
            ringStrength0 = 0.01f,
            ringStrength1 = 0.01f,
        )
    }
}

/**
 * Animated interactive press state driving the Soft Glass press glow and `hit` IOR boost (`+0.2`).
 */
@Stable
class SoftGlassPressState internal constructor(
    private val scope: CoroutineScope,
    val profile: PressLight = PressLight.MainPanel,
) {
    private val progressAnim = Animatable(0f)
    private val hitAnim = Animatable(0f)
    private var progressJob: Job? = null
    private var hitJob: Job? = null

    var center: Offset by mutableStateOf(Offset.Unspecified)
        internal set

    var isPressed: Boolean by mutableStateOf(false)
        internal set

    val progress: Float get() = progressAnim.value
    val hit: Float get() = hitAnim.value

    fun onPressDown(position: Offset) {
        center = position
        isPressed = true
        progressJob?.cancel()
        hitJob?.cancel()
        progressJob = scope.launch {
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f)
            )
        }
        hitJob = scope.launch {
            hitAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.9f)
            )
        }
    }

    fun onMove(position: Offset) {
        if (isPressed) {
            center = position
        }
    }

    fun onPressRelease() {
        isPressed = false
        progressJob?.cancel()
        hitJob?.cancel()
        progressJob = scope.launch {
            progressAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.92f)
            )
        }
        hitJob = scope.launch {
            hitAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.95f)
            )
        }
    }
}

@Composable
fun rememberSoftGlassPressState(
    profile: PressLight = PressLight.MainPanel,
): SoftGlassPressState {
    val scope = rememberCoroutineScope()
    return remember(scope, profile) { SoftGlassPressState(scope, profile) }
}

/**
 * Tracks pointer down/move/up gestures without consuming clicks so buttons/tiles remain clickable
 * while emitting authentic HyperOS press-light glow & refraction IOR shift.
 */
fun Modifier.softGlassPressPointer(state: SoftGlassPressState): Modifier =
    this.pointerInput(state) {
        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial,
            )
            state.onPressDown(down.position)
            try {
                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (
                        change == null ||
                        !change.pressed ||
                        event.type == PointerEventType.Release ||
                        event.changes.none { it.pressed }
                    ) {
                        break
                    }
                    state.onMove(change.position)
                }
            } finally {
                state.onPressRelease()
            }
        }
    }
