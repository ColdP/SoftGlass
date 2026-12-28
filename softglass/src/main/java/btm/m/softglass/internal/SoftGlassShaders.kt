package btm.m.softglass.internal

import org.intellij.lang.annotations.Language

/**
 * Exact AGSL shader ports of the HyperOS 4 (OS4.0.100.2 / Xiaomi 18 Pro Max) `libhwui.so`
 * Soft Glass rendering pipeline:
 * - [SoftGlassColorProcessShaderString]: verbatim port of `shader_64.glsl` (`applyGlassColorProcess`)
 *   with 21-tap golden-angle Vogel disk reconstruction for dual blur radii.
 * - [SoftGlassOpticalShaderString]: verbatim merge of `shader_42.glsl` (G2 supercircle / circular SDF
 *   with `axisMix`), `shader_12.glsl` (`MiGlassFilter`), and `shader_7.glsl` (interactive press light).
 * - [SoftGlassBloomStrokeShaderString]: verbatim port of `shader_28.glsl` (`MiBloomStrokeFilter`).
 * - [SoftGlassColorBlendShaderString]: verbatim port of `shader_73.glsl` & `shader_78.glsl`.
 */
internal object SoftGlassShaders {

    /**
     * Stage 1: Glass Color Process shader (verbatim `shader_64.glsl`).
     */
    @Language("AGSL")
    const val SoftGlassColorProcessShaderString = """
uniform shader child;
uniform float2 uLayerSize;
uniform float2 uContentMin;
uniform float2 uContentMax;
uniform float uBigBlurDelta;
uniform half uBgColorSat;
uniform half uBgColorBri;
uniform half4 uLuminanceCoeffs;
uniform half uLuminanceAmount;
uniform half uLuminanceCurveMode;
uniform half uSaturation;
uniform half uBrightness;
uniform half uInnerColorWhite;
uniform half uInnerColorMix;
uniform half4 uGlassColor;
uniform half uBurn;
uniform half uDarker;
uniform half2 uDarkerRange;

half luma(half3 c) {
    return dot(c, half3(0.2126, 0.7152, 0.0722));
}

half4 adjustColor(half4 color, half sat, half bri) {
    half l = dot(color.rgb, half3(0.2125, 0.7153, 0.0721));
    half3 adj = mix(half3(l), color.rgb, sat);
    return half4(adj + half3(bri * color.a), color.a);
}

half4 luminanceCurve(half4 color, half4 c, half k) {
    half alpha = max(color.a, 0.0001);
    half L = clamp(dot(color.rgb, half3(0.2126, 0.7152, 0.0722)) / alpha, 0.0, 1.0);
    half adj = clamp(((c.r * L + c.g) * L + c.b) * L + c.a, 0.0, 1.0);
    if (uLuminanceCurveMode > 0.5) {
        half s = adj / max(L, 0.01) * smoothstep(0.0, 0.1, L);
        return half4(color.rgb * mix(1.0, s, k), color.a);
    }
    return half4(mix(color.rgb, half3(adj * alpha), k), color.a);
}

half4 sampleBigBlur(float2 xy, half4 centerCol) {
    if (uBigBlurDelta <= 0.5) {
        return centerCol;
    }
    float2 contentSize = max(uContentMax - uContentMin, float2(1.0));
    float radius = min(uBigBlurDelta * 0.55, min(contentSize.x, contentSize.y) * 0.35);
    float sigma = max(radius * 0.5, 1.0);
    float invTwoSigmaSq = 0.5 / (sigma * sigma);

    float wCenter = max(float(centerCol.a), 0.0001);
    half4 sum = centerCol * half(wCenter);
    float totalW = wCenter;

    for (int ring = 1; ring <= 3; ring++) {
        float rf = float(ring) / 3.0;
        float dist = rf * radius;
        float baseW = exp(-dist * dist * invTwoSigmaSq);
        float angleOffset = rf * 0.39269908;
        for (int i = 0; i < 8; i++) {
            float angle = float(i) * 0.78539816 + angleOffset;
            float2 offset = float2(cos(angle), sin(angle)) * dist;
            float2 samplePos = clamp(xy + offset, uContentMin, uContentMax);
            half4 s = child.eval(samplePos);
            float w = baseW * float(s.a);
            sum += s * half(w);
            totalW += w;
        }
    }
    return sum / half(max(totalW, 0.0001));
}

half4 main(float2 xy) {
    half4 col = child.eval(xy);
    half4 bigCol = sampleBigBlur(xy, col);

    half lo = min(uDarkerRange.x, uDarkerRange.y - 0.0001);
    half hi = max(uDarkerRange.y, lo + 0.0001);

    col.rgb = mix(
        col.rgb,
        half3(0.07874, 0.02848, 0.09278),
        mix(0.0, uDarker, smoothstep(lo, hi, luma(col.rgb)))
    );
    bigCol.rgb = mix(
        bigCol.rgb,
        half3(0.07874, 0.02848, 0.09278),
        mix(0.0, uDarker, smoothstep(lo, hi, luma(bigCol.rgb)))
    );

    col = luminanceCurve(col, uLuminanceCoeffs, uLuminanceAmount);
    col = adjustColor(col, uSaturation, uBrightness);

    half4 glassColor = adjustColor(bigCol, uBgColorSat, uBgColorBri);
    glassColor.rgb = mix(glassColor.rgb, half3(1.0), uInnerColorWhite);
    half lumin = clamp(luma(glassColor.rgb), 0.0, 1.0);
    half t_burn = pow(max(lumin, 0.0001), max(uBurn, 0.5)) - 0.5;
    half colorRatio = 0.8 * mix(lumin, 1.0, 1.587 * t_burn * t_burn * t_burn + 0.5);
    half3 gcr = mix(half3(1.0), glassColor.rgb, colorRatio);
    half m = dot(gcr, half3(1.0 / 3.0));
    half3 diff = glassColor.rgb - half3(m);
    half gmask = smoothstep(0.0, 0.4, length(diff));
    gcr = mix(half3(m), gcr, gmask);
    gcr = mix(gcr, uGlassColor.rgb, uGlassColor.a);
    col.rgb *= gcr;
    col.rgb = mix(col.rgb, gcr, uInnerColorMix * colorRatio);
    return col;
}
"""

    /**
     * Stage 2: Optical refraction, reflection, directional rim light, and inline press light
     * (verbatim merge of `shader_42.glsl`, `shader_12.glsl`, and `shader_7.glsl`).
     */
    @Language("AGSL")
    const val SoftGlassOpticalShaderString = """
uniform shader uRefractTex;
uniform float2 uSize;
uniform float2 uOffset;
uniform float2 uLayerSize;
uniform float4 uCornerRadii;
uniform float2 uRotTrig;
uniform half4 uAlpha_shapeEdgeThickReflect;
uniform half4 uRefractIORStrengthLight_clrpow;
uniform half4 uGlassColor;
uniform half uHit;
uniform half4 uDirLightDir_angleRange;
uniform half4 uScale_edgePow_smooth_powGate;
uniform half4 uDirLightIntensityOpp_inBottom_unshade;
uniform half uNmlZAAThreshold;
uniform float2 uPressCenterPx;
uniform float uPressProgress;
uniform float4 uPressParams;
uniform float uPressRing1;

float radiusAtCorner(float2 centeredCoord, float4 radii) {
    if (centeredCoord.x >= 0.0) {
        return (centeredCoord.y <= 0.0) ? radii.y : radii.z;
    } else {
        return (centeredCoord.y <= 0.0) ? radii.x : radii.w;
    }
}

float smooth5Map(float t) {
    t = mix(0.5, 1.0, t);
    t = clamp(t, 0.0, 1.0);
    t = t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    return (t - 0.5) * 2.0;
}

float smooth5_vertical(float x, float k) {
    float t = pow(max(clamp(x, 0.0, 1.0), 0.0001), k);
    return smooth5Map(t);
}

float curve(float x, float powRatio) {
    float scaled = clamp(x / 0.85, 0.0, 1.0);
    float c = smooth5_vertical(scaled, 0.5);
    return 1.0 - pow(max(1.0 - c, 0.0001), max(powRatio, 0.0001));
}

float boxCornerSdf(float2 cornerOffset, float r) {
    float2 q = float2(r, r) + cornerOffset;
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}

float2 computeAxisMix(float radius, float2 halfSize) {
    float absRadius = abs(radius);
    float scaledRadius = 1.5286649465560913 * absRadius;
    return clamp((float2(scaledRadius) - halfSize) / max(float2(0.5286649465560913 * absRadius), float2(0.0001)), 0.0, 1.0);
}

float supercircleSdf(float2 cornerOffset, float radius, float2 halfSize) {
    float absRadius = abs(radius);
    if (absRadius <= 0.001) {
        return max(cornerOffset.x, cornerOffset.y);
    }
    float scaledRadius = 1.5286649465560913 * absRadius;
    float2 axisMix = computeAxisMix(absRadius, halfSize);
    float blendedRadius = mix(scaledRadius, absRadius, max(axisMix.x, axisMix.y));
    float2 shiftedPos = float2(scaledRadius) + cornerOffset;
    float2 normalizedPos = max(float2(0.0), shiftedPos / scaledRadius);
    float2 absNormPos = abs(normalizedPos);
    float maxN = max(absNormPos.x, absNormPos.y);
    float minN = min(absNormPos.x, absNormPos.y);
    float axisRatio = maxN == 0.0 ? 0.0 : clamp(minN / maxN, 0.0, 1.0);
    float polyFit = ((((-0.7391197269 * axisRatio + 2.4034927648) * axisRatio - 2.4907319173) * axisRatio + 0.4768708960) * axisRatio + 0.4747847594);
    float lenN = length(absNormPos);
    float denom = 1.0 - axisRatio * axisRatio * clamp(lenN, 0.0, 1.0) * polyFit;
    float distBase = (lenN + 1.0) - 1.0 / max(denom, 0.0001);
    float distAlt = 0.6541655659675598 * length(max(float2(0.0), 1.5286649465560913 * absNormPos - float2(0.5286650061607361))) + 0.3458344340324402;
    float distMixX = mix(distBase, distAlt, axisMix.x);
    float distMixY = mix(distBase, distAlt, axisMix.y);
    float axisSign = absNormPos.y > absNormPos.x ? 1.0 : -1.0;
    float finalMix = mix(distMixX, distMixY, clamp(0.5 - axisSign + axisSign * axisRatio, 0.0, 1.0));
    float2 radialPos = float2(blendedRadius) + cornerOffset;
    return min(max(radialPos.x, radialPos.y), 0.0) + scaledRadius * (finalMix - 1.0);
}

float rawShapeSdf(float2 localPx, float2 halfSize, float4 radii, bool isSmooth) {
    float2 centered = localPx - halfSize;
    float r = radiusAtCorner(centered, radii);
    if (isSmooth) {
        float2 cornerPos = min(localPx, uSize - localPx);
        return supercircleSdf(-cornerPos, r, halfSize);
    } else {
        float2 d = abs(centered) - (halfSize - float2(r));
        return min(max(d.x, d.y), 0.0) + length(max(d, float2(0.0))) - r;
    }
}

float bevelSdf(float2 cornerPos, float r, float2 halfSize, float edge, float edgePow, bool isSmooth) {
    float d = isSmooth ? supercircleSdf(-cornerPos, r, halfSize) : boxCornerSdf(-cornerPos, r);
    if (d < -edge) {
        return -edge;
    } else if (d < 0.0) {
        float per = curve(-d / max(edge, 0.0001), edgePow);
        return -per * edge;
    }
    return d;
}

half3 computeNormal(float2 cornerPos, float r, float2 halfSize, float edge, float edgePow, bool isSmooth) {
    float eps = 0.01;
    float rightSdf = bevelSdf(cornerPos + float2(eps, 0.0), r, halfSize, edge, edgePow, isSmooth);
    float leftSdf = bevelSdf(cornerPos - float2(eps, 0.0), r, halfSize, edge, edgePow, isSmooth);
    float topSdf = bevelSdf(cornerPos + float2(0.0, eps), r, halfSize, edge, edgePow, isSmooth);
    float bottomSdf = bevelSdf(cornerPos - float2(0.0, eps), r, halfSize, edge, edgePow, isSmooth);
    float2 xyGrad = float2((rightSdf - leftSdf) / (eps * 2.0), (topSdf - bottomSdf) / (eps * 2.0));
    float3 n = normalize(float3(xyGrad, 1.0));
    return half3(n);
}

half luma(half3 color) {
    return dot(color, half3(0.2126, 0.7152, 0.0722));
}

half4 hsvv(half4 col, half lighten) {
    half v = luma(col.rgb);
    half w = smoothstep(0.0, 0.5, v);
    half k = mix(1.0 - v, v, w);
    half g = 1.0 + smoothstep(0.0, 1.0, lighten) * mix(0.75, 0.4, w);
    return half4((col.rgb + k) * g - k, col.a);
}

half dynamicAdd(half3 color) {
    return mix(0.5, mix(0.5, 1.0, smoothstep(0.2, 1.0, distance(half3(1.0), color))), luma(color));
}

half3 addLight(half3 color, half3 lightColor, half lightStrength) {
    half w = 0.3 + 0.7 * clamp(1.9 - 2.15 * luma(color), 0.0, 1.0);
    return color + lightColor * lightStrength * w;
}

half evaluatePressLight(float2 localPx) {
    if (uPressProgress <= 0.001) {
        return 0.0;
    }
    float2 halfSizePx = uSize * 0.5;
    float2 posFromCenter = localPx - uPressCenterPx;
    float circleRadius = max((halfSizePx.x + halfSizePx.y) * 0.5, 1.0);
    float sdf = length(posFromCenter) - circleRadius;
    float lit = 1.0 + sdf / circleRadius;
    float finalAlpha = 0.0;

    finalAlpha += exp(-lit * lit * uPressParams.x) * uPressParams.y;
    float peakTerm = max(0.5 - lit * uPressParams.x * 1.3 * 0.5, 0.0);
    finalAlpha += (1.0 - peakTerm * peakTerm * peakTerm) * uPressParams.z;
    finalAlpha += (1.0 - smoothstep(0.0, 1.0, abs((lit - 0.73) * 2.0))) * uPressParams.w;
    finalAlpha += (1.0 - smoothstep(0.0, 1.0, abs((lit - 0.49) * 5.0))) * uPressRing1;

    finalAlpha = clamp(finalAlpha * finalAlpha, 0.0, 1.0);
    float limit = clamp(lit, 0.0, 2.0);
    float lim2 = limit * limit;
    float lim4 = lim2 * lim2;
    float lim8 = lim4 * lim4;
    finalAlpha *= max(1.0 - lim8, 0.0);
    return half(finalAlpha * uPressProgress * 0.75);
}

half4 sampleRefract(float2 localDisplayPx) {
    float2 sampleCoord = clamp(localDisplayPx + uOffset, float2(0.0), max(uLayerSize, float2(1.0)));
    half4 col = uRefractTex.eval(sampleCoord);
    half lighten = evaluatePressLight(localDisplayPx);
    return lighten > 0.0 ? hsvv(col, lighten) : col;
}

float2 uvToRefractLens(float2 uvPx, half normalizeSdf, half3 normal, half edge, half thickness) {
    half refractiveIndex = mix(uRefractIORStrengthLight_clrpow.x, uRefractIORStrengthLight_clrpow.x + 0.2, uHit);
    half3 refractDir = refract(half3(0.0, 0.0, -1.0), normal, 1.0 / max(refractiveIndex, 0.01));
    half refractThickness = mix((thickness - edge) * 2.0, thickness * 2.0, normalizeSdf);
    return float2(refractDir.xy * refractThickness) + uvPx;
}

half4 calculateRefraction(float2 uvPx, half normalizeSdf, half3 normal, half edge, half thickness) {
    if ((1.0 - normalizeSdf) <= 0.0) {
        return sampleRefract(uvPx);
    }
    return sampleRefract(uvToRefractLens(uvPx, normalizeSdf, normal, edge, thickness));
}

half4 calculateReflection(float2 uvPx, half normalizeSdf, half3 normal, half thickness) {
    half2 reflXY = 2.0 * normal.z * normal.xy;
    return sampleRefract(uvPx + float2(reflXY * (thickness * (1.0 - normalizeSdf))));
}

half calculateLighting(half3 normal, half3 lightDirection, half intensity) {
    half d = dot(normal, lightDirection);
    half angleFactor = clamp(1.0 - sqrt(max(1.0 - d, 0.0)) * uDirLightDir_angleRange.w, 0.0, 1.0);
    return max(d, 0.0) * intensity * angleFactor;
}

half4 processLighting(half4 color, half3 normal) {
    half3 lightNormal = half3(normal.x, -normal.y, normal.z);
    half lighting1 = calculateLighting(lightNormal, uDirLightDir_angleRange.xyz, uDirLightIntensityOpp_inBottom_unshade.x);
    half lighting2 = calculateLighting(lightNormal, uDirLightDir_angleRange.xyz * half3(-1.0, -1.0, 1.0), uDirLightIntensityOpp_inBottom_unshade.y);
    half lightRatio = dynamicAdd(color.rgb);
    half lightenParam = (lighting1 + lighting2) * 2.0 * lightRatio;
    return hsvv(color, lightenParam);
}

half4 main(float2 xy) {
    float2 localPx = xy - uOffset;
    float2 halfSize = uSize * 0.5;
    float2 screenUV = clamp(localPx / max(uSize, float2(1.0)), float2(0.0), float2(1.0));
    bool isSmooth = uScale_edgePow_smooth_powGate.z > 0.5;
    half edge = max(uAlpha_shapeEdgeThickReflect.y, 0.0001);
    float edgePow = max(float(uScale_edgePow_smooth_powGate.y), 0.0001);

    float rawD = rawShapeSdf(localPx, halfSize, uCornerRadii, isSmooth);
    if (rawD > 2.0) {
        return half4(0.0);
    }

    half cornerMask = half(1.0 - smoothstep(-0.5, 0.5, rawD));
    float per = clamp(-rawD / float(edge), 0.0, 1.0);
    half nmlZ = half(curve(per, 1.0));
    half nmlW = half(1.0 - pow(max(1.0 - float(nmlZ), 0.0001), edgePow));
    half oneMinusW = clamp(1.0 - nmlW, 0.0, 1.0);
    half aaThresh = max(uNmlZAAThreshold, 0.0001);
    half finalAlpha = smoothstep(0.0, aaThresh, nmlZ);

    half unshade = uDirLightIntensityOpp_inBottom_unshade.w;
    if ((1.0 - unshade) <= 0.000001) {
        half a = uAlpha_shapeEdgeThickReflect.x * cornerMask * finalAlpha;
        return half4(uGlassColor.rgb * a, a);
    }

    bool isInnerBoxW = oneMinusW <= 0.000001 || rawD <= -float(edge);
    half3 normal;
    if (isInnerBoxW) {
        normal = half3(0.0, 0.0, 1.0);
    } else {
        float2 centered = localPx - halfSize;
        float r = radiusAtCorner(centered, uCornerRadii);
        float2 cornerPos = min(localPx, uSize - localPx);
        half3 n = computeNormal(cornerPos, r, halfSize, float(edge), edgePow, isSmooth);
        float2 flipSign = 1.0 - 2.0 * step(halfSize, localPx);
        half2 nlmXY = n.xy * half2(flipSign);
        normal = half3(nlmXY, sqrt(max(0.0, 1.0 - dot(nlmXY, nlmXY))));
    }

    float2 relOffset = localPx - halfSize;
    float cosAngle = uRotTrig.x;
    float sinAngle = uRotTrig.y;
    float2 uvDisplayPx = halfSize + float2(
        relOffset.x * cosAngle - relOffset.y * sinAngle,
        relOffset.x * sinAngle + relOffset.y * cosAngle
    ) * float(uScale_edgePow_smooth_powGate.x);

    half4 refractionResult = calculateRefraction(uvDisplayPx, nmlW, normal, edge, uAlpha_shapeEdgeThickReflect.z);
    half4 glassMaterial;
    if (isInnerBoxW) {
        glassMaterial = refractionResult;
    } else {
        half4 reflectionResult = calculateReflection(uvDisplayPx, nmlW, normal, uAlpha_shapeEdgeThickReflect.w);
        glassMaterial = mix(refractionResult, reflectionResult, clamp((1.0 - nmlZ) * uRefractIORStrengthLight_clrpow.y, 0.0, 1.0));
        glassMaterial.rgb = addLight(glassMaterial.rgb, reflectionResult.rgb, oneMinusW * uRefractIORStrengthLight_clrpow.z);
    }

    half t_edge = smoothstep(0.0, 1.0, half(screenUV.y));
    glassMaterial.rgb += t_edge * t_edge * uDirLightIntensityOpp_inBottom_unshade.z;

    if (!isInnerBoxW) {
        glassMaterial = processLighting(glassMaterial, normal);
    }

    if (uScale_edgePow_smooth_powGate.w > 0.5) {
        glassMaterial.rgb = pow(max(glassMaterial.rgb, half3(0.0001)), half3(uRefractIORStrengthLight_clrpow.w));
        glassMaterial.a = pow(max(glassMaterial.a, 0.0001), uRefractIORStrengthLight_clrpow.w);
    }

    glassMaterial.rgb = mix(clamp(glassMaterial.rgb, 0.0, 1.0), uGlassColor.rgb, unshade);
    glassMaterial.a *= uAlpha_shapeEdgeThickReflect.x * cornerMask * finalAlpha;
    return half4(glassMaterial.rgb * glassMaterial.a, glassMaterial.a);
}
"""

    /**
     * Standalone `MiBloomStrokeFilter` overlay shader (verbatim port of `shader_28.glsl`).
     */
    @Language("AGSL")
    const val SoftGlassBloomStrokeShaderString = """
uniform float2 uSize;
uniform float4 uCornerRadii;
uniform float uIsSmooth;
uniform float uStrokeWidth;
uniform float uInnerBlurRadius;
uniform half4 uStrokeColor;
uniform float3 uLightDir1;
uniform float3 uLightDir2;
uniform half4 uLightColor1;
uniform half4 uLightColor2;

float roundedBoxSDF(float2 pos, float2 halfSize, float radius) {
    float r = min(radius, min(halfSize.x, halfSize.y));
    float2 d = abs(pos) - halfSize + r;
    return length(max(d, 0.0)) + min(max(d.x, d.y), 0.0) - r;
}

float supercircleCornerSDF(float2 cornerOffset, float radius, float2 halfSize) {
    float absRadius = abs(radius);
    if (absRadius <= 0.001) {
        return max(cornerOffset.x, cornerOffset.y);
    }
    float scaledRadius = 1.5286649465560913 * absRadius;
    float2 axisMix = clamp((float2(scaledRadius) - halfSize) / max(float2(0.5286649465560913 * absRadius), float2(0.0001)), 0.0, 1.0);
    float blendedRadius = mix(scaledRadius, absRadius, max(axisMix.x, axisMix.y));
    float2 shiftedPos = float2(scaledRadius) + cornerOffset;
    float2 normalizedPos = max(float2(0.0), shiftedPos / scaledRadius);
    float2 absNormPos = abs(normalizedPos);
    float maxN = max(absNormPos.x, absNormPos.y);
    float minN = min(absNormPos.x, absNormPos.y);
    float axisRatio = maxN == 0.0 ? 0.0 : clamp(minN / maxN, 0.0, 1.0);
    float polyFit = ((((-0.7391197269 * axisRatio + 2.4034927648) * axisRatio - 2.4907319173) * axisRatio + 0.4768708960) * axisRatio + 0.4747847594);
    float lenN = length(absNormPos);
    float denom = 1.0 - axisRatio * axisRatio * clamp(lenN, 0.0, 1.0) * polyFit;
    float distBase = (lenN + 1.0) - 1.0 / max(denom, 0.0001);
    float distAlt = 0.6541655659675598 * length(max(float2(0.0), 1.5286649465560913 * absNormPos - float2(0.5286650061607361))) + 0.3458344340324402;
    float distMixX = mix(distBase, distAlt, axisMix.x);
    float distMixY = mix(distBase, distAlt, axisMix.y);
    float axisSign = absNormPos.y > absNormPos.x ? 1.0 : -1.0;
    float finalMix = mix(distMixX, distMixY, clamp(0.5 - axisSign + axisSign * axisRatio, 0.0, 1.0));
    float2 radialPos = float2(blendedRadius) + cornerOffset;
    return min(max(radialPos.x, radialPos.y), 0.0) + scaledRadius * (finalMix - 1.0);
}

float3 getNormal(float2 fragcoord, float2 halfView, float sdf, float R) {
    float innerR = max(uInnerBlurRadius, 0.001);
    if (sdf < -innerR) {
        return float3(0.0, 0.0, -1.0);
    }
    float2 xy = fragcoord - floor(halfView);
    float2 xy_a = abs(xy);
    float t = smoothstep(-innerR, 0.0, sdf);
    float z = sqrt(max(0.0, innerR * innerR - t * t));
    float3 coord = float3(xy_a, -z);

    float2 corner = halfView - R;
    corner.x = min(corner.x, xy_a.x);
    corner.y = min(corner.y, xy_a.y);

    float2 diff = coord.xy - corner;
    float lenDiff = length(diff);
    float2 dir = lenDiff > 0.0001 ? diff / lenDiff : float2(0.0);
    corner += dir * (R - innerR);

    if (xy_a.x < corner.x || xy_a.y < corner.y) {
        return float3(0.0, 0.0, -1.0);
    }

    float2 signXY = float2(xy.x >= 0.0 ? 1.0 : -1.0, xy.y >= 0.0 ? 1.0 : -1.0);
    float3 n = normalize(coord - float3(corner, 0.0));
    n.xy *= signXY;
    return n;
}

half4 main(float2 fragcoord) {
    float2 halfView = uSize * 0.5;
    float2 up = fragcoord.y < halfView.y ? uCornerRadii.xy : uCornerRadii.wz;
    float originRadius = fragcoord.x < halfView.x ? up.x : up.y;

    float R = max(originRadius, uInnerBlurRadius);
    float2 centerRect = halfView - R;
    float2 xyAbs = abs(fragcoord - halfView);
    if (xyAbs.x < centerRect.x && xyAbs.y < centerRect.y) {
        return half4(0.0);
    }

    float sdf;
    if (uIsSmooth > 0.5) {
        float2 cornerPos = min(fragcoord, uSize - fragcoord);
        sdf = supercircleCornerSDF(-cornerPos, originRadius, halfView);
    } else {
        sdf = roundedBoxSDF(xyAbs, halfView, originRadius);
    }

    half outMask = half(1.0 - smoothstep(-1.0, 0.0, sdf));
    half strokeAlpha = half(smoothstep(-uStrokeWidth - 0.5, -uStrokeWidth + 0.5, sdf)) * outMask;
    if (outMask <= 0.001) {
        return half4(0.0);
    }

    half4 acc = half4(0.0);
    half4 stroke = uStrokeColor * strokeAlpha;
    acc.rgb = stroke.rgb * stroke.a;
    acc.a = stroke.a;

    float3 n = getNormal(fragcoord, halfView, sdf, R);
    float falloff1 = dot(float3(0.0, -1.0, 0.0), n);
    float light1 = clamp(dot(n, uLightDir1) * falloff1, 0.0, 1.0);
    half3 c1 = half3(light1) * uLightColor1.rgb * uLightColor1.a;
    acc.rgb += c1;
    acc.a = clamp(acc.a + half(light1) * uLightColor1.a, 0.0, 1.0);

    float falloff2 = dot(float3(0.0, 1.0, 0.0), n);
    float light2 = clamp(dot(n, uLightDir2) * falloff2, 0.0, 1.0);
    half3 c2 = half3(light2) * uLightColor2.rgb * uLightColor2.a;
    acc.rgb += c2;
    acc.a = clamp(acc.a + half(light2) * uLightColor2.a, 0.0, 1.0);

    acc = clamp(acc, 0.0, 1.0) * outMask;
    return acc;
}
"""

    /**
     * HyperOS 4 ColorBlend shader (verbatim AGSL port of `shader_73.glsl` & `shader_78.glsl`).
     */
    @Language("AGSL")
    const val SoftGlassColorBlendShaderString = """
uniform shader backgroundImage;
uniform half4 blendColor;
uniform float mode;
uniform float hasAlpha;

const half kMinNormalHalf = 0.00006103515625;
const half kGuardedDivideEpsilon = 0.00000001;

half guarded_divide(half n, half d) {
    return n / (d + kGuardedDivideEpsilon);
}

half3 guarded_divide(half3 n, half d) {
    return n / (d + kGuardedDivideEpsilon);
}

half4 mi_blend_src_over(half4 src, half4 dst) {
    return src + (1.0 - src.a) * dst;
}

half4 mi_blend_screen(half4 src, half4 dst) {
    return src + (1.0 - src) * dst;
}

half mi_blend_overlay_component(half2 s, half2 d) {
    return (2.0 * d.x <= d.y) ? 2.0 * s.x * d.x : s.y * d.y - 2.0 * (d.y - d.x) * (s.y - s.x);
}

half4 mi_blend_overlay(half4 src, half4 dst) {
    half4 result = half4(
        mi_blend_overlay_component(src.ra, dst.ra),
        mi_blend_overlay_component(src.ga, dst.ga),
        mi_blend_overlay_component(src.ba, dst.ba),
        src.a + (1.0 - src.a) * dst.a
    );
    result.rgb += dst.rgb * (1.0 - src.a) + src.rgb * (1.0 - dst.a);
    return result;
}

half4 mi_blend_hard_light(half4 src, half4 dst) {
    return mi_blend_overlay(dst, src);
}

half color_dodge_component(half2 s, half2 d) {
    half delta = min(d.y, abs(s.y - s.x) >= kMinNormalHalf ? guarded_divide(d.x * s.y, s.y - s.x) : d.y);
    return delta * s.y + s.x * (1.0 - d.y) + d.x * (1.0 - s.y);
}

half4 mi_blend_color_dodge(half4 src, half4 dst) {
    return half4(
        color_dodge_component(src.ra, dst.ra),
        color_dodge_component(src.ga, dst.ga),
        color_dodge_component(src.ba, dst.ba),
        src.a + (1.0 - src.a) * dst.a
    );
}

half color_burn_component(half2 s, half2 d) {
    half delta = abs(s.x) >= kMinNormalHalf ? d.y - min(d.y, guarded_divide((d.y - d.x) * s.y, s.x)) : 0.0;
    return delta * s.y + s.x * (1.0 - d.y) + d.x * (1.0 - s.y);
}

half4 mi_blend_color_burn(half4 src, half4 dst) {
    return half4(
        color_burn_component(src.ra, dst.ra),
        color_burn_component(src.ga, dst.ga),
        color_burn_component(src.ba, dst.ba),
        src.a + (1.0 - src.a) * dst.a
    );
}

half soft_light_component(half2 s, half2 d) {
    if (2.0 * s.x <= s.y) {
        return guarded_divide(d.x * d.x * (s.y - 2.0 * s.x), d.y) + (1.0 - d.y) * s.x + d.x * (-s.y + 2.0 * s.x + 1.0);
    } else if (4.0 * d.x <= d.y) {
        half DSqd = d.x * d.x;
        half DCub = DSqd * d.x;
        half DaSqd = d.y * d.y;
        half DaCub = DaSqd * d.y;
        return guarded_divide(
            DaSqd * (s.x - d.x * (3.0 * s.y - 6.0 * s.x - 1.0)) +
                12.0 * d.y * DSqd * (s.y - 2.0 * s.x) -
                16.0 * DCub * (s.y - 2.0 * s.x) -
                DaCub * s.x,
            DaSqd
        );
    } else {
        return d.x * (s.y - 2.0 * s.x + 1.0) + s.x - sqrt(max(d.y * d.x, 0.0)) * (s.y - 2.0 * s.x) - d.y * s.x;
    }
}

half4 mi_blend_soft_light(half4 src, half4 dst) {
    return (dst.a == 0.0) ? src : half4(
        soft_light_component(src.ra, dst.ra),
        soft_light_component(src.ga, dst.ga),
        soft_light_component(src.ba, dst.ba),
        src.a + (1.0 - src.a) * dst.a
    );
}

half mi_blend_color_luminance(half3 color) {
    return dot(half3(0.3, 0.59, 0.11), color);
}

half3 mi_blend_set_color_luminance(half3 hueSatColor, half alpha, half3 lumColor) {
    half lum = mi_blend_color_luminance(lumColor);
    half3 result = lum - mi_blend_color_luminance(hueSatColor) + hueSatColor;
    half minComp = min(min(result.r, result.g), result.b);
    half maxComp = max(max(result.r, result.g), result.b);
    if (minComp < 0.0 && lum != minComp) {
        result = lum + (result - lum) * guarded_divide(lum, (lum - minComp) + kMinNormalHalf);
    }
    if (maxComp > alpha && maxComp != lum) {
        result = lum + guarded_divide((result - lum) * (alpha - lum), (maxComp - lum) + kMinNormalHalf);
    }
    return result;
}

half4 mi_blend_luminosity(half4 src, half4 dst) {
    half alpha = dst.a * src.a;
    half3 sda = src.rgb * dst.a;
    half3 dsa = dst.rgb * src.a;
    return half4(mi_blend_set_color_luminance(dsa, alpha, sda) + dst.rgb - dsa + src.rgb - sda, src.a + dst.a - alpha);
}

half4 mi_blend_plus_lighter(half4 src, half4 dst) {
    half3 color = min(src.rgb + dst.rgb, half3(1.0));
    half alpha = max(src.a + (1.0 - src.a) * dst.a, 0.0001);
    return half4(color, alpha);
}

half4 mi_blend_plus_darker(half4 src, half4 dst) {
    half3 color = max(half3(0.0), 1.0 - ((1.0 - dst.rgb) * dst.a + (1.0 - src.rgb) * src.a));
    half alpha = max(src.a + dst.a * (1.0 - src.a), 0.0001);
    return half4(color, alpha);
}

half4 mi_blend_linear_light(half4 src, half4 dst) {
    half3 s = src.rgb;
    half3 d = dst.rgb;
    half3 ll = clamp(d + 2.0 * s - 1.0, 0.0, 1.0);
    return half4(mix(d, ll, src.a), dst.a);
}

half4 main(float2 xy) {
    half4 dst = backgroundImage.eval(xy);
    half4 src = half4(blendColor.rgb * blendColor.a, blendColor.a);
    half4 outCol;
    if (abs(mode - 15.0) < 0.5) {
        outCol = mi_blend_overlay(src, dst);
    } else if (abs(mode - 14.0) < 0.5) {
        outCol = mi_blend_screen(src, dst);
    } else if (abs(mode - 18.0) < 0.5 || abs(mode - 118.0) < 0.5) {
        outCol = mi_blend_color_dodge(src, dst);
    } else if (abs(mode - 19.0) < 0.5 || abs(mode - 119.0) < 0.5) {
        outCol = mi_blend_color_burn(src, dst);
    } else if (abs(mode - 20.0) < 0.5) {
        outCol = mi_blend_hard_light(src, dst);
    } else if (abs(mode - 21.0) < 0.5) {
        outCol = mi_blend_soft_light(src, dst);
    } else if (abs(mode - 28.0) < 0.5) {
        outCol = mi_blend_luminosity(src, dst);
    } else if (abs(mode - 100.0) < 0.5 || abs(mode - 101.0) < 0.5) {
        outCol = mi_blend_linear_light(blendColor, dst);
    } else if (abs(mode - 120.0) < 0.5) {
        outCol = mi_blend_plus_darker(blendColor, dst);
    } else if (abs(mode - 121.0) < 0.5) {
        outCol = mi_blend_plus_lighter(blendColor, dst);
    } else {
        outCol = mi_blend_src_over(src, dst);
    }
    return hasAlpha > 0.5 ? outCol : half4(outCol.rgb, 1.0);
}
"""
}
