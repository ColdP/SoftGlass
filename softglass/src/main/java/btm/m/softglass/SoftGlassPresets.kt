package btm.m.softglass

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Definition of one relative HyperChanger Soft Glass parameter adjustment mapped to a `MiGlass` slot.
 */
@Immutable
data class SoftGlassTuningParameter(
    val key: String,
    val title: String,
    val slot: Int,
    val bounds: ClosedFloatingPointRange<Float>,
    val adjustmentRange: IntRange = -100..200,
)

val softGlassTuningParameters: List<SoftGlassTuningParameter> = listOf(
    SoftGlassTuningParameter("luminance", "明度混合强度", 4, 0f..2f),
    SoftGlassTuningParameter("saturation", "材质饱和度", 5, 0f..3f),
    SoftGlassTuningParameter("brightness", "混合亮度", 6, -1f..1f),
    SoftGlassTuningParameter("alpha", "内层不透明度", 14, 0f..2f),
    SoftGlassTuningParameter("refraction", "折射率", 32, 1f..5f),
    SoftGlassTuningParameter("thickness", "光学厚度", 21, 0f..120f),
    SoftGlassTuningParameter("background_saturation", "采样背景饱和度", 33, 0f..3f),
    SoftGlassTuningParameter("background_brightness", "采样背景亮度", 34, -1f..1f),
    SoftGlassTuningParameter("burn", "背景烧灼强度", 35, 0f..1f),
    SoftGlassTuningParameter("edge", "边缘宽度", 19, 0f..100f),
    // Inverted sign relative to slot 24 (reflectionStrength).
    SoftGlassTuningParameter("edge_feather", "边缘羽化", 24, 0f..2f, -200..100),
    SoftGlassTuningParameter("reflection_offset", "反射偏移", 22, 0f..1000f),
    SoftGlassTuningParameter("light", "高光强度", 28, 0f..2f),
    SoftGlassTuningParameter("darker", "压暗强度", 7, 0f..1f),
)

/**
 * HyperChanger-compatible relative Soft Glass tuning settings.
 */
@Immutable
data class SoftGlassTuning(
    val refractionBlur: Int = 100,
    val backgroundBlur: Int = 100,
    val backgroundScale: Int = 100,
    val backgroundOpacity: Int = 100,
    val adjustments: Map<String, Int> = emptyMap(),
) {
    fun normalized(): SoftGlassTuning = copy(
        refractionBlur = refractionBlur.coerceIn(0, 200),
        backgroundBlur = backgroundBlur.coerceIn(0, 200),
        backgroundScale = backgroundScale.coerceIn(0, 200),
        backgroundOpacity = backgroundOpacity.coerceIn(0, 200),
        adjustments = softGlassTuningParameters.associate { def ->
            def.key to (adjustments[def.key] ?: 0).coerceIn(def.adjustmentRange)
        },
    )

    /**
     * Applies this tuning onto [base] using the exact HyperChanger `tuneSoftGlass` formula
     * (including inverted `edge_feather`, zero-value `delta / 100f` fallback, and blur scaling).
     */
    fun applyTo(base: SoftGlassParams, contextBrightness: Float = 0f): SoftGlassParams {
        val raw = base.toHyperOsArray()
        for (def in softGlassTuningParameters) {
            val selected = (adjustments[def.key] ?: 0).coerceIn(def.adjustmentRange)
            val delta = if (def.key == "edge_feather") -selected else selected
            if (delta != 0) {
                val baseVal = raw[def.slot]
                val adjusted = if (baseVal == 0f) delta / 100f else baseVal * (1f + delta / 100f)
                raw[def.slot] = adjusted.coerceIn(def.bounds)
            }
        }
        if (contextBrightness != 0f) {
            raw[34] = (raw[34] + contextBrightness).coerceIn(-1f, 1f)
        }
        val blurPct = refractionBlur.coerceIn(0, 200)
        fun scaleBlur(r: Int): Int =
            if (blurPct == 100 || r == 0) r else (r * blurPct / 100f).roundToInt().coerceIn(0, 500)

        return SoftGlassParams.fromHyperOsArray(
            params = raw,
            smallBlurRadius = scaleBlur(base.smallBlurRadius),
            bigBlurRadius = scaleBlur(base.bigBlurRadius),
            smoothCorners = base.smoothCorners,
            densityAdaptive = base.densityAdaptive,
            luminanceCurveMode = base.luminanceCurveMode,
        )
    }

    companion object {
        val Default = SoftGlassTuning().normalized()
    }
}

/**
 * Convenience helper mirroring HyperChanger's `tuneSoftGlass`.
 */
fun SoftGlassParams.tuned(tuning: SoftGlassTuning, contextBrightness: Float = 0f): SoftGlassParams =
    tuning.applyTo(this, contextBrightness)

/**
 * Named Soft Glass tuning preset compatible with HyperChanger v5 JSON preset files.
 */
@Immutable
data class SoftGlassPreset(
    val name: String,
    val tuning: SoftGlassTuning,
    val id: String = UUID.randomUUID().toString(),
    val builtIn: Boolean = false,
) {
    fun applyTo(base: SoftGlassParams): SoftGlassParams = tuning.applyTo(base)
}

/**
 * All 6 curated HyperChanger A-F presets, ordered from clear to blurred.
 */
object SoftGlassPresets {
    val ClearLight = SoftGlassPreset(
        name = "澄光",
        tuning = SoftGlassTuning(
            refractionBlur = 13, backgroundBlur = 12, backgroundScale = 32, backgroundOpacity = 53,
            adjustments = mapOf(
                "luminance" to 0, "saturation" to 0, "brightness" to 0,
                "alpha" to 0, "refraction" to 0, "thickness" to 0,
                "background_saturation" to 0, "background_brightness" to -38, "burn" to 0,
                "edge" to 200, "edge_feather" to 75, "reflection_offset" to 0,
                "light" to 0, "darker" to -100,
            ),
        ).normalized(),
        id = "builtin-custom-a",
        builtIn = true,
    )

    val SheerVeil = SoftGlassPreset(
        name = "薄纱",
        tuning = SoftGlassTuning(
            refractionBlur = 22, backgroundBlur = 29, backgroundScale = 32, backgroundOpacity = 53,
            adjustments = mapOf(
                "luminance" to 0, "saturation" to 0, "brightness" to 0,
                "alpha" to 0, "refraction" to 0, "thickness" to 0,
                "background_saturation" to 0, "background_brightness" to -38, "burn" to 0,
                "edge" to 200, "edge_feather" to 75, "reflection_offset" to 0,
                "light" to 0, "darker" to -100,
            ),
        ).normalized(),
        id = "builtin-custom-b",
        builtIn = true,
    )

    val FloatingShadow = SoftGlassPreset(
        name = "浮影",
        tuning = SoftGlassTuning(
            refractionBlur = 44, backgroundBlur = 36, backgroundScale = 0, backgroundOpacity = 73,
            adjustments = mapOf(
                "luminance" to -79, "saturation" to -20, "brightness" to 5,
                "alpha" to 110, "refraction" to 200, "thickness" to -16,
                "background_saturation" to 107, "background_brightness" to -59, "burn" to 80,
                "edge" to 200, "edge_feather" to 100, "reflection_offset" to 200,
                "light" to 31, "darker" to -100,
            ),
        ).normalized(),
        id = "builtin-custom-c",
        builtIn = true,
    )

    val MistyGlow = SoftGlassPreset(
        name = "朦光",
        tuning = SoftGlassTuning(
            refractionBlur = 55, backgroundBlur = 28, backgroundScale = 0, backgroundOpacity = 73,
            adjustments = mapOf(
                "luminance" to -79, "saturation" to -20, "brightness" to 5,
                "alpha" to 4, "refraction" to 132, "thickness" to -16,
                "background_saturation" to 107, "background_brightness" to -59, "burn" to 62,
                "edge" to 126, "edge_feather" to 100, "reflection_offset" to 200,
                "light" to 31, "darker" to -100,
            ),
        ).normalized(),
        id = "builtin-custom-d",
        builtIn = true,
    )

    val DenseMist = SoftGlassPreset(
        name = "凝雾",
        tuning = SoftGlassTuning(
            refractionBlur = 115, backgroundBlur = 81, backgroundScale = 0, backgroundOpacity = 73,
            adjustments = mapOf(
                "luminance" to -79, "saturation" to -20, "brightness" to 5,
                "alpha" to 4, "refraction" to 132, "thickness" to -16,
                "background_saturation" to 107, "background_brightness" to -59, "burn" to 62,
                "edge" to 126, "edge_feather" to 100, "reflection_offset" to 200,
                "light" to 31, "darker" to -100,
            ),
        ).normalized(),
        id = "builtin-custom-e",
        builtIn = true,
    )

    val CloudVeil = SoftGlassPreset(
        name = "云隐",
        tuning = SoftGlassTuning(
            refractionBlur = 117, backgroundBlur = 74, backgroundScale = 32, backgroundOpacity = 59,
            adjustments = mapOf(
                "luminance" to 0, "saturation" to 0, "brightness" to 0,
                "alpha" to 0, "refraction" to 0, "thickness" to 0,
                "background_saturation" to 0, "background_brightness" to -51, "burn" to 0,
                "edge" to 48, "edge_feather" to 75, "reflection_offset" to 0,
                "light" to 0, "darker" to -100,
            ),
        ).normalized(),
        id = "builtin-custom-f",
        builtIn = true,
    )

    val All: List<SoftGlassPreset> = listOf(
        ClearLight,
        SheerVeil,
        FloatingShadow,
        MistyGlow,
        DenseMist,
        CloudVeil,
    )
}

/**
 * JSON codec fully compatible with `HyperChangerSoftGlassPreset` v1..v5.
 */
object SoftGlassPresetCodec {
    const val MAX_PAYLOAD_LENGTH = 16384

    fun migrateFeather(reflection: Int, oldFeather: Int = 0): Int {
        val reflectScale = 1f + reflection.coerceIn(-100, 200) / 100f
        val feather = oldFeather.coerceIn(-100, 200)
        val featherScale = if (feather > 0) 1f / (1f + feather / 100f) else 1f - feather / 100f
        return ((1f - reflectScale * featherScale) * 100f).roundToInt().coerceIn(-200, 100)
    }

    fun encode(preset: SoftGlassPreset): String = JSONObject().apply {
        put("type", "HyperChangerSoftGlassPreset")
        put("version", 5)
        put("name", preset.name.trim().take(40))
        val s = preset.tuning.normalized()
        put("glass", JSONObject().apply {
            softGlassTuningParameters.forEach { put(it.key, s.adjustments[it.key] ?: 0) }
            put("refraction_blur", s.refractionBlur)
        })
        put("background", JSONObject().apply {
            put("blur", s.backgroundBlur)
            put("scale", s.backgroundScale)
            put("opacity", s.backgroundOpacity)
        })
    }.toString()

    fun decode(payload: String): SoftGlassPreset {
        require(payload.length <= MAX_PAYLOAD_LENGTH)
        val root = JSONObject(payload)
        require(root.get("type") == "HyperChangerSoftGlassPreset" && root.get("version") is Number)
        val version = root.getDouble("version")
        require(version in setOf(1.0, 2.0, 3.0, 4.0, 5.0))
        val rootKeys = setOf("type", "version", "name", "glass", "background") +
            if (version < 4.0) setOf("scope") else emptySet()
        require(root.keys().asSequence().all { it in rootKeys })
        val scope = if (version < 4.0) root.getString("scope") else "all"
        require(scope in setOf("all", "glass", "background"))
        require(root.get("name") is String)
        val name = root.getString("name").trim()
        require(name.isNotEmpty() && name.length <= 40)
        val glass = if (scope != "background") root.getJSONObject("glass") else null
        val background = if (scope != "glass") root.getJSONObject("background") else null
        require(scope != "glass" || !root.has("background"))
        require(scope != "background" || !root.has("glass"))
        val backgroundKeys = setOf("blur", "scale", "opacity") +
            if (version < 4.0) setOf("darkening") else emptySet()
        require(background == null || background.keys().asSequence().all { it in backgroundKeys })

        fun JSONObject.number(key: String, range: IntRange): Int {
            val raw = get(key)
            require(raw is Number)
            val n = raw.toDouble()
            require(n.isFinite() && n == raw.toInt().toDouble() && raw.toInt() in range)
            return raw.toInt()
        }

        if (version < 4.0 && background != null) background.number("darkening", 0..200)
        val adjustments = glass?.let { obj ->
            require(obj.keys().asSequence().all { key ->
                softGlassTuningParameters.any { it.key == key && (key != "edge_feather" || version >= 3.0) } ||
                    (version < 5.0 && key == "reflection") ||
                    (version >= 2.0 && key == "refraction_blur")
            })
            val legacyReflection = if (version < 5.0) obj.number("reflection", -100..200) else 0
            softGlassTuningParameters.associate { def ->
                def.key to if (def.key == "edge_feather" && version < 5.0) {
                    val oldFeather = if (version >= 3.0) obj.number(def.key, -100..200) else 0
                    migrateFeather(legacyReflection, if (version >= 4.0) oldFeather else 0)
                } else {
                    obj.number(def.key, def.adjustmentRange)
                }
            }
        }.orEmpty()

        return SoftGlassPreset(
            name = name,
            tuning = SoftGlassTuning(
                adjustments = adjustments,
                refractionBlur = when {
                    glass == null -> 100
                    version >= 2.0 -> glass.number("refraction_blur", 0..200)
                    else -> background?.number("blur", 0..200) ?: 100
                },
                backgroundBlur = background?.number("blur", 0..200) ?: 100,
                backgroundScale = background?.number("scale", 0..200) ?: 100,
                backgroundOpacity = background?.number("opacity", 0..200) ?: 100,
            ).normalized(),
        )
    }

    fun encodeLibrary(presets: List<SoftGlassPreset>): String = JSONArray().apply {
        presets.forEach { put(JSONObject().put("id", it.id).put("preset", JSONObject(encode(it)))) }
    }.toString()

    fun decodeLibrary(payload: String): List<SoftGlassPreset> = runCatching {
        val entries = JSONArray(payload)
        (0 until entries.length().coerceAtMost(100)).mapNotNull { index ->
            runCatching {
                val entry = entries.getJSONObject(index)
                decode(entry.getJSONObject("preset").toString()).copy(id = entry.getString("id"))
            }.getOrNull()
        }
    }.getOrDefault(emptyList())
}
