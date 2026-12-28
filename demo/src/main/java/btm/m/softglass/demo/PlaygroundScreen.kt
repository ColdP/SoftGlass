package btm.m.softglass.demo

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import btm.m.softglass.SoftGlassPresets
import btm.m.softglass.SoftGlassTokens
import btm.m.softglass.SupercircleShape
import btm.m.softglass.rememberSoftGlassPressState
import btm.m.softglass.shadow.Shadow
import btm.m.softglass.softGlass
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun PlaygroundScreen(
    backdrop: Backdrop,
    params: SoftGlassParams,
    activeLabel: String,
    onParamsChange: (SoftGlassParams, String) -> Unit,
    onCollapseFractionChange: (Float) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val offsetAnim = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val zoomAnim = remember { Animatable(1f) }
    val rotationAnim = remember { Animatable(0f) }
    val inspectorScrollState = rememberScrollState()

    var cornerRadiusDp by remember { mutableFloatStateOf(40f) }
    var enableBloomStroke by remember { mutableStateOf(true) }
    var sheetExpanded by remember { mutableStateOf(true) }
    var inspectorTab by remember { mutableIntStateOf(0) }
    val pressState = rememberSoftGlassPressState(PressLight.MainPanel)

    val collapseDragRangePx = remember(density) { with(density) { 80.dp.toPx() } }
    val collapseScrollRangePx = remember(density) { with(density) { 72.dp.toPx() } }
    val collapseFraction by remember(collapseDragRangePx, collapseScrollRangePx) {
        derivedStateOf {
            val fromDrag = (-offsetAnim.value.y / collapseDragRangePx).coerceIn(0f, 1f)
            val fromScroll = (inspectorScrollState.value / collapseScrollRangePx).coerceIn(0f, 1f)
            maxOf(fromDrag, fromScroll)
        }
    }
    LaunchedEffect(collapseFraction) {
        onCollapseFractionChange(collapseFraction)
    }

    val quickTokens = remember {
        listOf(
            "默认控制" to SoftGlassTokens.ControlCenterDefault,
            "激活态" to SoftGlassTokens.ControlCenterActivated,
            "音量展开" to SoftGlassTokens.VolumeExpanded,
            "灵动岛" to SoftGlassTokens.DynamicIsland,
            "轻薄" to SoftGlassTokens.CommonSmallThin,
            "澄白" to SoftGlassTokens.LightFrosted,
            "深曜" to SoftGlassTokens.DarkFrosted,
            "澈蓝" to SoftGlassTokens.AccentBlue,
            "琥珀" to SoftGlassTokens.AccentOrange,
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Scrollable HyperOS 4 large title anchored below the compact top bar
        HyperLargeTitle(
            text = "柔光玻璃",
            collapseFraction = collapseFraction,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 18.dp, top = 54.dp),
        )

        // Open optical specimen stage
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 112.dp)
                .size(width = 288.dp, height = 192.dp)
                .softGlass(
                    backdrop = backdrop,
                    shape = {
                        if (params.smoothCorners) {
                            SupercircleShape(cornerRadiusDp.dp)
                        } else {
                            RoundedCornerShape(cornerRadiusDp.dp)
                        }
                    },
                    params = { params },
                    bloomStroke = {
                        if (enableBloomStroke) {
                            BloomStrokeTokens.GlassStrokeMiddleLight.copy(smoothCorners = params.smoothCorners)
                        } else null
                    },
                    shadow = { Shadow.HyperHigh },
                    pressState = pressState,
                    rotationDegrees = { rotationAnim.value },
                    layerBlock = {
                        translationX = offsetAnim.value.x
                        translationY = offsetAnim.value.y
                        scaleX = zoomAnim.value
                        scaleY = zoomAnim.value
                        rotationZ = rotationAnim.value
                    },
                )
                .pointerInput(scope) {
                    fun Offset.rotateBy(deg: Float): Offset {
                        val rad = deg * (PI / 180.0)
                        val c = cos(rad).toFloat()
                        val s = sin(rad).toFloat()
                        return Offset(x * c - y * s, x * s + y * c)
                    }
                    detectTransformGestures { _, pan, zoom, rotate ->
                        val nextZoom = (zoomAnim.value * zoom).coerceIn(0.6f, 2.0f)
                        val nextRot = rotationAnim.value + rotate
                        val nextOffset = offsetAnim.value + pan.rotateBy(nextRot) * nextZoom
                        scope.launch {
                            offsetAnim.snapTo(nextOffset)
                            zoomAnim.snapTo(nextZoom)
                            rotationAnim.snapTo(nextRot)
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = activeLabel,
                    color = Color.White,
                    fontFamily = HyperFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "IOR ${"%.2f".format(params.refractIor)} · R ${params.smallBlurRadius}/${params.bigBlurRadius}",
                    style = HyperType.Meta.copy(color = Color.White.copy(alpha = 0.80f)),
                )
            }
        }

        // Collapsible HyperOS 4 Inspector Sheet
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ActionGlassPill(
                    text = if (sheetExpanded) "收起调参" else "展开调参",
                    backdrop = backdrop,
                    onClick = { sheetExpanded = !sheetExpanded },
                )
                ActionGlassPill(
                    text = "重置",
                    backdrop = backdrop,
                    onClick = {
                        onParamsChange(SoftGlassTokens.ControlCenterDefault, "默认控制")
                        cornerRadiusDp = 40f
                        enableBloomStroke = true
                        scope.launch {
                            launch { offsetAnim.animateTo(Offset.Zero) }
                            launch { zoomAnim.animateTo(1f) }
                            launch { rotationAnim.animateTo(0f) }
                        }
                    },
                )
            }

            AnimatedVisibility(visible = sheetExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 328.dp)
                        .softGlass(
                            backdrop = backdrop,
                            shape = { SupercircleShape(30.dp) },
                            params = { SoftGlassTokens.DarkFrosted },
                            bloomStroke = { BloomStrokeTokens.GlassStrokeSmallDark },
                            shadow = { Shadow.HyperRegular },
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    HyperSegmentedControl(
                        items = listOf("预设", "光学", "光影"),
                        selectedIndex = inspectorTab,
                        onSelected = { inspectorTab = it },
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(inspectorScrollState),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        when (inspectorTab) {
                            0 -> {
                                Text("HyperChanger 精选预设", style = HyperType.Meta)
                                SelectionGrid(
                                    items = SoftGlassPresets.All.map { it.name },
                                    selectedLabel = activeLabel,
                                    columns = 3,
                                ) { idx ->
                                    val preset = SoftGlassPresets.All[idx]
                                    onParamsChange(preset.applyTo(SoftGlassTokens.ControlCenterDefault), preset.name)
                                }

                                Text("官方系统材质", style = HyperType.Meta)
                                SelectionGrid(
                                    items = quickTokens.map { it.first },
                                    selectedLabel = activeLabel,
                                    columns = 3,
                                ) { idx ->
                                    val (label, token) = quickTokens[idx]
                                    onParamsChange(token, label)
                                }
                            }
                            1 -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text("超椭圆圆角", style = HyperType.Label)
                                        HyperSwitch(
                                            checked = params.smoothCorners,
                                            onCheckedChange = {
                                                onParamsChange(params.copy(smoothCorners = it), activeLabel)
                                            },
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text("辉光描边", style = HyperType.Label)
                                        HyperSwitch(
                                            checked = enableBloomStroke,
                                            onCheckedChange = { enableBloomStroke = it },
                                        )
                                    }
                                }

                                HyperSlider("圆角半径", cornerRadiusDp, 0f..96f, { cornerRadiusDp = it }) {
                                    "${"%.1f".format(it)} dp"
                                }
                                HyperSlider("折射率", params.refractIor, 1f..5f, {
                                    onParamsChange(params.copy(refractIor = it), activeLabel)
                                })
                                HyperSlider("边缘宽度", params.shapeEdgePx, 1f..120f, {
                                    onParamsChange(params.copy(shapeEdgePx = it), activeLabel)
                                }) { "${it.roundToInt()} px" }
                                HyperSlider("边缘曲率", params.shapeEdgePow, 0.5f..8f, {
                                    onParamsChange(params.copy(shapeEdgePow = it), activeLabel)
                                })
                                HyperSlider("光学厚度", params.shapeThicknessPx, 0f..140f, {
                                    onParamsChange(params.copy(shapeThicknessPx = it), activeLabel)
                                }) { "${it.roundToInt()} px" }
                                HyperSlider("反射偏移", params.shapeReflectOffsetPx, 0f..1200f, {
                                    onParamsChange(params.copy(shapeReflectOffsetPx = it), activeLabel)
                                }) { "${it.roundToInt()} px" }
                                HyperSlider("反射强度", params.reflectionStrength, 0f..2f, {
                                    onParamsChange(params.copy(reflectionStrength = it), activeLabel)
                                })
                                HyperSlider("反射提亮", params.reflectionLighten, 0f..2.5f, {
                                    onParamsChange(params.copy(reflectionLighten = it), activeLabel)
                                })
                            }
                            else -> {
                                HyperSlider("小模糊半径", params.smallBlurRadius.toFloat(), 0f..200f, {
                                    onParamsChange(params.copy(smallBlurRadius = it.roundToInt()), activeLabel)
                                }) { "${it.roundToInt()}" }
                                HyperSlider("大模糊半径", params.bigBlurRadius.toFloat(), 0f..500f, {
                                    onParamsChange(params.copy(bigBlurRadius = it.roundToInt()), activeLabel)
                                }) { "${it.roundToInt()}" }
                                HyperSlider("方向高光", params.directionalLightIntensity, 0f..3.5f, {
                                    onParamsChange(params.copy(directionalLightIntensity = it), activeLabel)
                                })
                                HyperSlider("明度曲线", params.luminanceAmount, 0f..1.5f, {
                                    onParamsChange(params.copy(luminanceAmount = it), activeLabel)
                                })
                                HyperSlider("材质饱和度", params.saturation, 0f..3f, {
                                    onParamsChange(params.copy(saturation = it), activeLabel)
                                })
                                HyperSlider("混合亮度", params.brightness, -0.5f..0.8f, {
                                    onParamsChange(params.copy(brightness = it), activeLabel)
                                })
                                HyperSlider("压暗强度", params.darker, 0f..1f, {
                                    onParamsChange(params.copy(darker = it), activeLabel)
                                })
                                HyperSlider("背景烧灼", params.burn, 0f..2f, {
                                    onParamsChange(params.copy(burn = it), activeLabel)
                                })
                                HyperSlider("内层不透明度", params.innerAlpha, 0f..2f, {
                                    onParamsChange(params.copy(innerAlpha = it), activeLabel)
                                })
                                HyperSlider("伽马指数", params.colorPow, 0.3f..2.2f, {
                                    onParamsChange(params.copy(colorPow = it), activeLabel)
                                })
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionGrid(
    items: List<String>,
    selectedLabel: String,
    columns: Int,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val rows = items.chunked(columns)
        rows.forEachIndexed { rowIdx, row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEachIndexed { colIdx, label ->
                    val globalIdx = rowIdx * columns + colIdx
                    val selected = label == selectedLabel
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) HyperAccentBlue else Color.White.copy(alpha = 0.12f))
                            .clickable { onSelect(globalIdx) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = HyperType.Meta.copy(
                                color = Color.White,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                repeat(columns - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ActionGlassPill(
    text: String,
    backdrop: Backdrop,
    onClick: () -> Unit,
) {
    val pressState = rememberSoftGlassPressState(PressLight.EditPanel)
    Box(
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
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = text,
            style = HyperType.Meta.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
        )
    }
}
