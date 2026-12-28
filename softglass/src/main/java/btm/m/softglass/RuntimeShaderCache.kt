package btm.m.softglass

import android.os.Build
import org.intellij.lang.annotations.Language

interface RuntimeShaderCache {
    fun obtainRuntimeShader(key: String, @Language("AGSL") string: String): RuntimeShader
}

internal class RuntimeShaderCacheImpl : RuntimeShaderCache {
    private val runtimeShaders = HashMap<String, RuntimeShader>()

    override fun obtainRuntimeShader(key: String, @Language("AGSL") string: String): RuntimeShader {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            error("RuntimeShader requires Android 13 (API 33+)")
        }
        return runtimeShaders.getOrPut(key) { createRuntimeShader(string) }
    }

    fun clear() {
        runtimeShaders.clear()
    }
}
