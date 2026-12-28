package btm.m.softglass.demo

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import btm.m.softglass.Backdrop
import btm.m.softglass.BloomStrokeTokens
import btm.m.softglass.PressLight
import btm.m.softglass.SoftGlassParams
import btm.m.softglass.SoftGlassTokens
import btm.m.softglass.SupercircleShape
import btm.m.softglass.rememberSoftGlassPressState
import btm.m.softglass.shadow.Shadow
import btm.m.softglass.softGlass
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ControlCenterScreen(
    backdrop: Backdrop,
    onCollapseFractionChange: (Float) -> Unit,
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val collapseRangePx = remember(density) { with(density) { 56.dp.toPx() } }
    val collapseFraction by remember(collapseRangePx) {
        derivedStateOf { (scrollState.value / collapseRangePx).coerceIn(0f, 1f) }
    }
    LaunchedEffect(collapseFraction) {
        onCollapseFractionChange(collapseFraction)
    }

    var wifiOn by remember { mutableStateOf(true) }
    var dataOn by remember { mutableStateOf(true) }
    var btOn by remember { mutableStateOf(true) }
    var airplaneOn by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(true) }
    var brightness by remember { mutableFloatStateOf(0.72f) }
    var volume by remember { mutableFloatStateOf(0.58f) }
    var activeQuick by remember { mutableStateOf(setOf(0, 2)) }

    var nowText by remember { mutableStateOf(formatCurrentTime()) }
    var dateText by remember { mutableStateOf(formatCurrentDate()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowText = formatCurrentTime()
            dateText = formatCurrentDate()
            delay(15_000L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp)
            .padding(top = 52.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HyperLargeTitle(
            text = "控制中心",
            collapseFraction = collapseFraction,
        )

        // Live HyperOS clock summary
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = nowText,
                color = Color.White,
                fontFamily = HyperFontFamily,
                fontSize = 36.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1.0).sp,
                style = HyperType.Title.copy(fontFeatureSettings = "tnum"),
            )
            Text(
                text = dateText,
                style = HyperType.Meta.copy(color = Color.White.copy(alpha = 0.78f)),
            )
        }

        // 2x2 Connectivity tiles
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                CcTile("WLAN", Icons.Rounded.Wifi, wifiOn, backdrop, Modifier.weight(1f)) { wifiOn = !wifiOn }
                CcTile("移动网络", Icons.Rounded.CellTower, dataOn, backdrop, Modifier.weight(1f)) { dataOn = !dataOn }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                CcTile("蓝牙", Icons.Rounded.Bluetooth, btOn, backdrop, Modifier.weight(1f)) { btOn = !btOn }
                CcTile("飞行模式", Icons.Rounded.AirplanemodeActive, airplaneOn, backdrop, Modifier.weight(1f)) { airplaneOn = !airplaneOn }
            }
        }

        // Media Card
        val mediaPress = rememberSoftGlassPressState(PressLight.MainPanel)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .softGlass(
                    backdrop = backdrop,
                    shape = { SupercircleShape(28.dp) },
                    params = { SoftGlassTokens.ControlCenterDefault },
                    bloomStroke = { BloomStrokeTokens.GlassStrokeBigLight },
                    shadow = { Shadow.HyperRegular },
                    pressState = mediaPress,
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(SupercircleShape(16.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF3482FF), Color(0xFF695BFF)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Soft Glass Symphony",
                        style = HyperType.Label.copy(fontSize = 16.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Xiaomi 18 Pro Max · OS4.0.100.2",
                        style = HyperType.Meta,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(30.dp))
                Icon(
                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { playing = !playing },
                )
                Icon(Icons.Rounded.SkipNext, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(30.dp))
            }
        }

        // Asymmetric lower deck: 2 vertical sliders + 2x2 quick circle buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VerticalGlassSlider(
                value = brightness,
                icon = Icons.Rounded.BrightnessHigh,
                label = "亮度",
                backdrop = backdrop,
                onChange = { brightness = it },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            VerticalGlassSlider(
                value = volume,
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                label = "音量",
                backdrop = backdrop,
                onChange = { volume = it },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            Column(
                modifier = Modifier
                    .weight(2.05f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    QuickCircleButton(
                        icon = Icons.Rounded.FlashlightOn,
                        label = "手电",
                        active = 0 in activeQuick,
                        activeToken = SoftGlassTokens.AccentOrange,
                        backdrop = backdrop,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                    ) { activeQuick = toggle(activeQuick, 0) }
                    QuickCircleButton(
                        icon = Icons.Rounded.NotificationsOff,
                        label = "静音",
                        active = 1 in activeQuick,
                        activeToken = SoftGlassTokens.AccentBlue,
                        backdrop = backdrop,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                    ) { activeQuick = toggle(activeQuick, 1) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    QuickCircleButton(
                        icon = Icons.Rounded.ScreenRotation,
                        label = "旋转",
                        active = 2 in activeQuick,
                        activeToken = SoftGlassTokens.AccentGreen,
                        backdrop = backdrop,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                    ) { activeQuick = toggle(activeQuick, 2) }
                    QuickCircleButton(
                        icon = Icons.Rounded.LocationOn,
                        label = "定位",
                        active = 3 in activeQuick,
                        activeToken = SoftGlassTokens.AccentBlueDeep,
                        backdrop = backdrop,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                    ) { activeQuick = toggle(activeQuick, 3) }
                }
            }
        }
    }
}

private fun toggle(set: Set<Int>, id: Int): Set<Int> =
    if (id in set) set - id else set + id

private fun formatCurrentTime(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun formatCurrentDate(): String =
    SimpleDateFormat("M月d日 EEEE", Locale.CHINA).format(Date())

@Composable
private fun CcTile(
    title: String,
    icon: ImageVector,
    active: Boolean,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val progress by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.85f),
        label = "tileProgress",
    )
    val pressState = rememberSoftGlassPressState(PressLight.MainPanel)
    val blended = SoftGlassParams.lerp(
        SoftGlassTokens.ControlCenterDefault,
        SoftGlassTokens.AccentBlueDeep,
        progress,
    )

    Row(
        modifier = modifier
            .height(78.dp)
            .softGlass(
                backdrop = backdrop,
                shape = { SupercircleShape(26.dp) },
                params = { blended },
                bloomStroke = { BloomStrokeTokens.GlassStrokeMiddleLight },
                shadow = { Shadow.HyperRegular },
                pressState = pressState,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (active) Color.White else Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (active) HyperAccentBlue else Color.White,
                modifier = Modifier.size(21.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = HyperType.Label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (active) "已开启" else "已关闭",
                style = HyperType.Meta.copy(color = Color.White.copy(alpha = 0.72f)),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun VerticalGlassSlider(
    value: Float,
    icon: ImageVector,
    label: String,
    backdrop: Backdrop,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pressState = rememberSoftGlassPressState(PressLight.EditPanel)
    val shape = remember { SupercircleShape(28.dp) }
    Box(
        modifier = modifier
            .softGlass(
                backdrop = backdrop,
                shape = { shape },
                params = {
                    if (pressState.isPressed) SoftGlassTokens.VolumeExpanded else SoftGlassTokens.VolumeCollapsedClosed
                },
                bloomStroke = { BloomStrokeTokens.GlassStrokeMiddleLight },
                shadow = { Shadow.HyperRegular },
                pressState = pressState,
            )
            .clip(shape)
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    val delta = -dragAmount / size.height.coerceAtLeast(1)
                    onChange((value + delta).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(value.coerceIn(0.08f, 1f))
                .background(Color.White.copy(alpha = 0.84f)),
        )
        Column(
            modifier = Modifier.padding(bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val darkInk = value > 0.24f
            Icon(
                icon,
                label,
                tint = if (darkInk) Color(0xFF14171F) else Color.White,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${(value * 100).toInt()}%",
                style = HyperType.Meta.copy(
                    color = if (darkInk) Color(0xFF14171F) else Color.White,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
        }
    }
}

@Composable
private fun QuickCircleButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeToken: SoftGlassParams,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val pressState = rememberSoftGlassPressState(PressLight.MainPanel)
    Box(
        modifier = modifier
            .softGlass(
                backdrop = backdrop,
                shape = { CircleShape },
                params = { if (active) activeToken else SoftGlassTokens.CommonSmallThin },
                bloomStroke = { BloomStrokeTokens.GlassStrokeSmallLight },
                shadow = { Shadow.HyperRegular },
                pressState = pressState,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = Color.White, modifier = Modifier.size(26.dp))
    }
}
