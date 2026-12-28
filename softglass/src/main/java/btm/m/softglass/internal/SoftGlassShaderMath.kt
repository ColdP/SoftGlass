package btm.m.softglass.internal

import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Exact CPU-side math helpers reverse-engineered from HyperOS 4 `libhwui.so`
 * (`MiGlassFilter`, `applyGlassColorProcess`, and `MiBlurBlendUtils`).
 */
internal object SoftGlassShaderMath {

    private const val PI_APPROX = 3.141590118408203f
    private const val FALLBACK_DIR_X = -0.3713909983634949f
    private const val FALLBACK_DIR_Y = 0.5570859909057617f
    private const val FALLBACK_DIR_Z = -0.7427809834480286f
    private const val ANGLE_EPS = 1e-6f
    private const val ANGLE_FALLBACK_K = 1_000_000.0f
    private const val MIN_EDGE_PX = 1e-4f

    /**
     * Exact cubic Bezier polynomial coefficients matching `libhwui.so` (`0xa45e70..0xa45ed0`):
     * `[-v0 + 3*v1 - 3*v2 + v3, 3*v0 - 6*v1 + 3*v2, -3*v0 + 3*v1, v0]`.
     */
    fun computeLuminanceCoeffs(v0: Float, v1: Float, v2: Float, v3: Float): FloatArray = floatArrayOf(
        -v0 + 3f * v1 - 3f * v2 + v3,
        3f * v0 - 6f * v1 + 3f * v2,
        -3f * v0 + 3f * v1,
        v0,
    )

    /**
     * Exact edge anti-aliasing threshold matching `libhwui.so` (`0xa49dd0..0xa49e2c`):
     * `smooth5_vertical(min(2.0 / max(edgePx, 1e-4), 1.0), 0.5)`.
     */
    fun computeNmlZAAThreshold(edgePx: Float): Float {
        val e = max(edgePx, MIN_EDGE_PX)
        val x = min(2.0f / e, 1.0f)
        val t = (sqrt(x) * 0.5f + 0.5f).coerceIn(0f, 1f)
        val s5 = t * t * t * (t * (t * 6.0f - 15.0f) + 10.0f)
        return (s5 - 0.5f) * 2.0f
    }

    /**
     * Computes normalized directional rim-light vector rotated by [rotationRad] and the
     * midpoint-matched angular falloff constant `K` matching `libhwui.so` (`0xa49744..0xa49ad8`).
     */
    fun computeDirLight(
        dirX: Float,
        dirY: Float,
        dirZ: Float,
        angleRange: Float,
        rotationRad: Float = 0f,
    ): FloatArray {
        val cosA = cos(rotationRad)
        val sinA = sin(rotationRad)
        val rx = dirX * cosA - dirY * sinA
        val ry = dirX * sinA + dirY * cosA
        val rz = dirZ
        val lenSq = rx * rx + ry * ry + rz * rz

        val nx: Float
        val ny: Float
        val nz: Float
        if (lenSq > 0f) {
            val invLen = 1f / sqrt(lenSq)
            nx = rx * invLen
            ny = ry * invLen
            nz = rz * invLen
        } else {
            nx = FALLBACK_DIR_X
            ny = FALLBACK_DIR_Y
            nz = FALLBACK_DIR_Z
        }

        val oneMinusCos = 1.0f - cos(angleRange * PI_APPROX * 0.5f)
        val k = if (oneMinusCos > ANGLE_EPS) {
            0.5f / sqrt(oneMinusCos)
        } else {
            ANGLE_FALLBACK_K
        }
        return floatArrayOf(nx, ny, nz, k)
    }

    /**
     * Converts HyperOS integer blur radius to Gaussian sigma in pixels.
     * Verified from `libhwui.so`: `0xa532a0` (`* 0.74f`) combined with `0xa510ac` (`* 0.5f`).
     */
    fun hyperBlurRadiusToSigma(rawRadius: Int, scale: Float = 1f): Float =
        max(0f, rawRadius * 0.37f * scale)

    /**
     * Residual Gaussian sigma needed to reconstruct `bigBlur` from an already-`smallBlur` texture
     * via the 21-tap Vogel disk (`sqrt(bigSigma^2 - smallSigma^2)`).
     */
    fun computeBigBlurDeltaPx(smallSigma: Float, bigSigma: Float): Float {
        return if (bigSigma > smallSigma + 0.5f) {
            sqrt(bigSigma * bigSigma - smallSigma * smallSigma)
        } else {
            0f
        }
    }

    /** Exact `libhwui.so` (`0xa49c88`) scaling of slot 31 to `uRefractBlurScale`. */
    fun computeRefractBlurScale(slot31: Float): Float = slot31 * 0.85f

    /** Exact `libhwui.so` (`0xa49628`) scaling of slot 23 to `reflectionLighten`. */
    fun computeReflectionLighten(slot23: Float): Float = slot23 * 0.6f

    /** Exact `libhwui.so` (`0xa45ef4`) minimum clamp of slot 35 (`burn`) to `0.5f`. */
    fun computeClampedBurn(slot35: Float): Float = max(slot35, 0.5f)
}
