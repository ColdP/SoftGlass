# SoftGlass (柔光玻璃)

面向所有 Android 设备的 HyperOS 4 风格柔光玻璃（Soft Glass / `MiGlass`）Jetpack Compose 材质库，包含完整的双半径高斯模糊、色彩处理曲线、G2 超椭圆 SDF、光学折射与反射、方向性高光、按压辉光（`PressLight`）、辉光描边（`MiBloomStroke`）与多图层混合（`ColorBlend`）管线。

## 兼容性与分级降级

| Android 版本 | 渲染能力 |
| --- | --- |
| Android 13+ (API 33+) | 完整 AGSL `RuntimeShader` 管线（折射 / 反射 / 超椭圆 / 按压高光 / 辉光描边 / ColorBlend） |
| Android 12 (API 31–32) | 硬件 `BlurEffect` + 饱和度/亮度色彩控制降级 |
| Android 5.0–11 (API 21–30) | 半透明磨砂表面与轻量高光描边降级 |

- 库包名 / Namespace：`btm.m.softglass`
- `minSdk = 21` / `compileSdk = 36` / `JVM 17`
- 开源协议：**MIT License**

## 安装

### 方式一：JitPack（推荐）

在 `settings.gradle.kts` 中添加 JitPack 仓库：

```kotlin
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

在模块的 `build.gradle.kts` 中添加依赖：

```kotlin
dependencies {
    implementation("com.github.ColdP:SoftGlass:v1.0.0")
}
```

### 方式二：GitHub Releases AAR

从 [Releases](https://github.com/ColdP/SoftGlass/releases) 下载 `softglass-1.0.0.aar` 放入模块的 `libs/` 目录：

```kotlin
dependencies {
    implementation(files("libs/softglass-1.0.0.aar"))
}
```

> 使用 AAR 直连时，请确保项目中已包含 Compose `ui`、`ui-graphics` 与 `foundation` 依赖。

## 快速上手

```kotlin
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import btm.m.softglass.BloomStrokeTokens
import btm.m.softglass.PressLight
import btm.m.softglass.SoftGlassTokens
import btm.m.softglass.SupercircleShape
import btm.m.softglass.backdrops.layerBackdrop
import btm.m.softglass.backdrops.rememberLayerBackdrop
import btm.m.softglass.rememberSoftGlassPressState
import btm.m.softglass.shadow.Shadow
import btm.m.softglass.softGlass

@Composable
fun SoftGlassExample(background: @Composable (Modifier) -> Unit) {
    val backdrop = rememberLayerBackdrop()
    val pressState = rememberSoftGlassPressState(PressLight.MainPanel)

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. 采集背景层
        background(Modifier.layerBackdrop(backdrop))

        // 2. 在任意 Composable 上应用柔光玻璃材质
        Box(
            modifier = Modifier
                .size(width = 280.dp, height = 180.dp)
                .softGlass(
                    backdrop = backdrop,
                    shape = { SupercircleShape(32.dp) },
                    params = { SoftGlassTokens.ControlCenterDefault },
                    bloomStroke = { BloomStrokeTokens.GlassStrokeMiddleLight },
                    shadow = { Shadow.HyperRegular },
                    pressState = pressState,
                )
        )
    }
}
```

### 常用 API

- **`SoftGlassTokens`**：内置 `ControlCenterDefault`、`ControlCenterActivated`、`VolumeExpanded`、`DynamicIsland`、`CommonSmallThin`、`LightFrosted`、`DarkFrosted` 等官方材质预设。
- **`SoftGlassPresets`**：`ClearLight`（澄光）至 `CloudVeil`（云隐）6 套精选调参预设及 `SoftGlassPresetCodec` JSON 编解码。
- **`BloomStrokeTokens`**：`GlassStrokeSmallLight`、`GlassStrokeMiddleLight`、`GlassStrokeBigLight` 等双光源辉光描边预设。
- **`PressLight` / `rememberSoftGlassPressState()`**：交互按压高光与折射率动态增强。
- **`ColorBlendTokens` / `colorBlend()`**：多图层混合着色效果。
- **`SupercircleShape`**：G2 连续超椭圆圆角形状。

## 模块结构

- `:softglass` — 柔光玻璃核心材质库（已配置 `maven-publish` 与 JitPack 发布）
- `:demo` — HyperOS 风格交互式示例应用（调参台 / 控制中心 / 材质库）

## 本地构建

```bash
./gradlew :softglass:testDebugUnitTest :softglass:assembleRelease :softglass:publishReleasePublicationToMavenLocal :demo:assembleDebug
```

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。
