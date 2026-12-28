package btm.m.softglass.demo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import btm.m.softglass.Backdrop
import btm.m.softglass.BloomStrokeTokens
import btm.m.softglass.ColorBlendTokens
import btm.m.softglass.PressLight
import btm.m.softglass.SoftGlassParams
import btm.m.softglass.SoftGlassPresets
import btm.m.softglass.SoftGlassTokens
import btm.m.softglass.SupercircleShape
import btm.m.softglass.drawBackdrop
import btm.m.softglass.effects.blur
import btm.m.softglass.effects.colorBlend
import btm.m.softglass.rememberSoftGlassPressState
import btm.m.softglass.shadow.Shadow
import btm.m.softglass.softGlass

@Composable
fun GalleryScreen(
    backdrop: Backdrop,
    onSelectParams: (SoftGlassParams, String) -> Unit,
    onCollapseFractionChange: (Float) -> Unit,
) {
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val collapseRangePx = remember(density) { with(density) { 56.dp.toPx() } }
    val collapseFraction by remember(collapseRangePx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / collapseRangePx).coerceIn(0f, 1f)
        }
    }
    LaunchedEffect(collapseFraction) {
        onCollapseFractionChange(collapseFraction)
    }

    var filterIndex by remember { mutableIntStateOf(0) }
    val presetRows = remember { SoftGlassPresets.All.chunked(2) }
    val tokenRows = remember { SoftGlassTokens.All.chunked(2) }
    val blendRows = remember { ColorBlendTokens.All.chunked(2) }

    val showPresets = filterIndex == 0 || filterIndex == 1
    val showTokens = filterIndex == 0 || filterIndex == 2
    val showBlends = filterIndex == 0 || filterIndex == 3

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 52.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "large_title") {
            HyperLargeTitle(
                text = "材质库",
                collapseFraction = collapseFraction,
            )
        }
        item(key = "filter_bar") {
            HyperSegmentedControl(
                items = listOf("全部", "精选", "官方", "混合"),
                selectedIndex = filterIndex,
                onSelected = { filterIndex = it },
            )
        }

        if (showPresets) {
            item(key = "sec_presets") {
                SectionHeader("HyperChanger 精选预设")
            }
            items(items = presetRows, key = { row -> "preset_${row.joinToString("_") { it.id }}" }) { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { preset ->
                        val pressState = rememberSoftGlassPressState(PressLight.MainPanel)
                        val presetParams = remember(preset) { preset.applyTo(SoftGlassTokens.ControlCenterDefault) }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(106.dp)
                                .softGlass(
                                    backdrop = backdrop,
                                    shape = { SupercircleShape(26.dp) },
                                    params = { presetParams },
                                    bloomStroke = { BloomStrokeTokens.GlassStrokeMiddleLight },
                                    shadow = { Shadow.HyperRegular },
                                    pressState = pressState,
                                )
                                .clickable { onSelectParams(presetParams, preset.name) }
                                .padding(16.dp),
                            contentAlignment = Alignment.BottomStart,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(preset.name, style = HyperType.Label, maxLines = 1)
                                Text(
                                    "模糊 ${preset.tuning.refractionBlur}% · 边缘 ${preset.tuning.adjustments["edge"]}%",
                                    style = HyperType.Meta,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        if (showTokens) {
            item(key = "sec_tokens") {
                SectionHeader("HyperOS 4 官方材质 (${SoftGlassTokens.All.size})")
            }
            items(items = tokenRows, key = { row -> "token_${row.joinToString("_") { it.first }}" }) { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { (name, token) ->
                        val pressState = rememberSoftGlassPressState(PressLight.EditPanel)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(102.dp)
                                .softGlass(
                                    backdrop = backdrop,
                                    shape = { SupercircleShape(26.dp) },
                                    params = { token },
                                    bloomStroke = { BloomStrokeTokens.GlassStrokeSmallLight },
                                    shadow = { Shadow.HyperRegular },
                                    pressState = pressState,
                                )
                                .clickable { onSelectParams(token, name) }
                                .padding(14.dp),
                            contentAlignment = Alignment.BottomStart,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = name,
                                    style = HyperType.Label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "R ${token.smallBlurRadius}/${token.bigBlurRadius} · IOR ${"%.1f".format(token.refractIor)}",
                                    style = HyperType.Meta,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        if (showBlends) {
            item(key = "sec_blend") {
                SectionHeader("ColorBlendTokens (${ColorBlendTokens.All.size})")
            }
            items(items = blendRows, key = { row -> "blend_${row.joinToString("_") { it.first }}" }) { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { (name, layers) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(86.dp)
                                .drawBackdrop(
                                    backdrop = backdrop,
                                    shape = { SupercircleShape(24.dp) },
                                    effects = {
                                        blur(24f)
                                        colorBlend(layers, hasAlpha = false)
                                    },
                                    bloomStroke = { BloomStrokeTokens.GlassStrokeSmallLight },
                                    shadow = { Shadow.HyperRegular },
                                )
                                .padding(14.dp),
                            contentAlignment = Alignment.BottomStart,
                        ) {
                            Text(
                                text = name,
                                style = HyperType.Label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = HyperType.Meta.copy(color = Color.White.copy(alpha = 0.86f)),
        modifier = Modifier.padding(top = 6.dp, start = 2.dp),
    )
}
