package btm.m.softglass

import android.os.Build

/** Returns true on Android 12 (API 31+) where `RenderEffect` is supported on hardware layers. */
fun isRenderEffectSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Returns true on Android 13 (API 33+) where AGSL `RuntimeShader` is supported. */
fun isRuntimeShaderSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
