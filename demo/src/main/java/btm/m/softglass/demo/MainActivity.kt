package btm.m.softglass.demo

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import btm.m.softglass.SoftGlassTokens
import btm.m.softglass.backdrops.layerBackdrop
import btm.m.softglass.backdrops.rememberLayerBackdrop

private enum class DemoTab(val title: String, val headerTitle: String, val icon: ImageVector) {
    Playground("调参台", "柔光玻璃", Icons.Rounded.Tune),
    ControlCenter("控制中心", "控制中心", Icons.Rounded.Dashboard),
    Gallery("预设库", "材质库", Icons.Rounded.AutoAwesome),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            SoftGlassDemoApp()
        }
    }
}

@Composable
private fun SoftGlassDemoApp() {
    val wallpaperController = rememberWallpaperController()
    val backdrop = rememberLayerBackdrop()
    val screenBackdrop = rememberLayerBackdrop()
    var currentTab by remember { mutableStateOf(DemoTab.Playground) }
    var playgroundParams by remember { mutableStateOf(SoftGlassTokens.ControlCenterDefault) }
    var playgroundLabel by remember { mutableStateOf("默认控制") }
    var collapseFraction by remember { mutableFloatStateOf(0f) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Screen content layer recorded for the collapsing progressive-blur top bar (no recursion)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(screenBackdrop),
        ) {
            // Official HyperOS 4 wallpaper recorded for all Soft Glass surfaces
            DemoWallpaperBackground(
                controller = wallpaperController,
                modifier = Modifier.layerBackdrop(backdrop),
            )

            key(currentTab) {
                when (currentTab) {
                    DemoTab.Playground -> PlaygroundScreen(
                        backdrop = backdrop,
                        params = playgroundParams,
                        activeLabel = playgroundLabel,
                        onParamsChange = { nextParams, nextLabel ->
                            playgroundParams = nextParams
                            playgroundLabel = nextLabel
                        },
                        onCollapseFractionChange = { collapseFraction = it },
                    )
                    DemoTab.ControlCenter -> ControlCenterScreen(
                        backdrop = backdrop,
                        onCollapseFractionChange = { collapseFraction = it },
                    )
                    DemoTab.Gallery -> GalleryScreen(
                        backdrop = backdrop,
                        onSelectParams = { selectedParams, selectedLabel ->
                            playgroundParams = selectedParams
                            playgroundLabel = selectedLabel
                            currentTab = DemoTab.Playground
                        },
                        onCollapseFractionChange = { collapseFraction = it },
                    )
                }
            }
        }

        // Collapsing HyperOS 4 top bar with progressive blur (placed outside screenBackdrop)
        HyperCollapsingTopBar(
            title = currentTab.headerTitle,
            wallpaperLabel = wallpaperController.getWallpaper().label,
            collapseFraction = collapseFraction,
            glassBackdrop = backdrop,
            screenBackdrop = screenBackdrop,
            onNextWallpaper = { wallpaperController.nextWallpaper() },
            onPickImage = { wallpaperController.launchPicker() },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // Draggable Soft Glass bottom navigation bar applying official SoftGlassTokens
        val tabItems = remember {
            DemoTab.entries.map { SoftGlassTabItem(title = it.title, icon = it.icon) }
        }
        SoftGlassBottomTabs(
            tabs = tabItems,
            selectedTabIndex = { currentTab.ordinal },
            onTabSelected = { index ->
                if (currentTab.ordinal != index) {
                    collapseFraction = 0f
                    currentTab = DemoTab.entries[index]
                }
            },
            backdrop = backdrop,
            params = { SoftGlassTokens.CommonSmallThin },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
        )
    }
}
