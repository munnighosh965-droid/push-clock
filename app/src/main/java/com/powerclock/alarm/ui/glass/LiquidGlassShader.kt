package com.powerclock.alarm.ui.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import kotlin.math.max
import kotlin.math.min

/**
 * AGSL port of bilalgursen/liquid-glass (`src/components/liquid-glass/engine.ts`).
 * Runs on Android 13+ (API 33+) via RenderEffect.createRuntimeShaderEffect.
 *
 * All coordinates are in pixels relative to the widget bounds.
 * Samples [uContent] (the backdrop slice, optionally pre-blurred by RenderEffect.createBlurEffect).
 */
private const val LIQUID_GLASS_AGSL = """
uniform shader uContent;
uniform float2 uSize;
uniform float4 uRadii;
uniform float uBevel;
uniform float uBendMode;
uniform float uRefract;
uniform float uBendDepth;
uniform float uBendCurve;
uniform float uMagnify;
uniform float uDispersion;
uniform float uSaturation;
uniform float3 uTintColor;
uniform float uFrostCover;
uniform float uRim;
uniform float uInner;
uniform float uTopRefl;
uniform float3 uBorderColor;
uniform float uBorderAlpha;
uniform float uBorderWidth;
uniform float3 uOutlineColor;
uniform float uOutlineAlpha;
uniform float uOutlineWidth;
uniform float4 uGlow;
uniform float2 uLightDir;
uniform float uStrength;

float roundRect(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float bodyRect(float2 p, float2 halfSize, float4 r) {
    float corner = p.x < 0.0
        ? (p.y < 0.0 ? r.x : r.w)
        : (p.y < 0.0 ? r.y : r.z);
    corner = clamp(corner, 0.0, min(halfSize.x, halfSize.y));
    return roundRect(p, halfSize, corner);
}

float3 dimSrgb(float3 k) {
    return pow(clamp(k, 0.0001, 1.0), float3(1.0 / 2.2));
}

float heightAt(float2 p, float2 halfSize, float4 radii, float bevel) {
    float d = bodyRect(p, halfSize, radii);
    float t = pow(clamp(-d / max(bevel, 1.0), 0.0001, 1.0), 1.0 / 1.4);
    return sqrt(max(1.0 - (1.0 - t) * (1.0 - t), 0.0));
}

float3 sampleBackdrop(float2 coord) {
    float2 limit = max(uSize - float2(0.5, 0.5), float2(0.5, 0.5));
    float2 clamped = clamp(coord, float2(0.5, 0.5), limit);
    half4 c = uContent.eval(clamped);
    float a = float(c.a);
    float3 rgb = float3(c.rgb) / max(a, 0.001);
    return mix(uTintColor, rgb, clamp(a, 0.0, 1.0));
}

half4 main(float2 fragCoord) {
    float2 halfSize = max(uSize * 0.5, float2(1.0, 1.0));
    float2 center = halfSize;
    float2 local = fragCoord - center;

    float dist = bodyRect(local, halfSize, uRadii);
    float aa = 1.0;
    float mask = 1.0 - smoothstep(-aa, aa, dist);
    if (mask <= 0.001) {
        return half4(0.0);
    }

    float minHalf = min(halfSize.x, halfSize.y);
    float bevel = clamp(uBevel, 2.0, minHalf);
    float e = max(1.25, bevel * 0.04);

    float h = heightAt(local, halfSize, uRadii, bevel);
    float hxSample = heightAt(local + float2(e, 0.0), halfSize, uRadii, bevel);
    float hySample = heightAt(local + float2(0.0, e), halfSize, uRadii, bevel);
    float2 grad = float2(hxSample - h, hySample - h) / e;
    float3 normal = normalize(float3(-grad * 0.85, 1.0));

    float2 rawDir = float2(
        bodyRect(local + float2(e, 0.0), halfSize, uRadii) - dist,
        bodyRect(local + float2(0.0, e), halfSize, uRadii) - dist
    );
    float dirLen = length(rawDir);
    float2 dir = dirLen > 1e-4 ? rawDir / dirLen : float2(0.0, -1.0);

    float3 glass;
    if (uBendMode > 0.5) {
        // Radial bend (GlassCard / GlassDialog): pulls backdrop towards center along rim
        float band = max(minHalf * max(uBendDepth, 0.05), 2.0);
        float ratio = clamp(1.0 - abs(dist) / band, 0.0, 1.0);
        float k = pow(max(ratio, 1e-4), max(uBendCurve, 0.5));
        float locLen = length(local);
        float2 pullDir = locLen > 1e-4 ? -local / locLen : float2(0.0, 0.0);
        float2 bend = pullDir * (uRefract * k);
        float split = uDispersion * 0.35;
        if (split > 0.005) {
            float2 base = fragCoord + bend;
            glass = float3(
                sampleBackdrop(base + bend * split).r,
                sampleBackdrop(base).g,
                sampleBackdrop(base - bend * split).b
            );
        } else {
            glass = sampleBackdrop(fragCoord + bend);
        }
    } else {
        // Edge refraction + center magnification (GlassButton, GlassLens, Switch, Slider)
        float edge = 1.0 - smoothstep(0.0, max(bevel * uBendDepth, 2.0), -dist);
        float2 magnified = local / (uMagnify * h + 1.0);
        float2 bend = -dir * uRefract * pow(max(edge, 1e-4), max(uBendCurve, 0.5));
        float2 at = center + magnified;
        float split = uDispersion * 0.35;
        if (split > 0.005) {
            glass = float3(
                sampleBackdrop(at + bend * (1.0 + split)).r,
                sampleBackdrop(at + bend).g,
                sampleBackdrop(at + bend * (1.0 - split)).b
            );
        } else {
            glass = sampleBackdrop(at + bend);
        }
    }

    // Saturation boost (1.5x on cards/dialogs, 1.0-1.35x on clear lenses)
    if (uSaturation != 1.0) {
        float luma = dot(glass, float3(0.2126, 0.7152, 0.0722));
        glass = max(mix(float3(luma), glass, uSaturation), 0.0);
    }

    float lit = uStrength;
    float ny = local.y / halfSize.y;
    float nx = local.x / halfSize.x;

    // Top reflection dim
    float top = (1.0 - smoothstep(-0.05, 0.75, ny)) * (1.0 - nx * 0.12) * uTopRefl * 0.6 * lit;
    glass *= dimSrgb(1.0 - float3(1.0, 1.0, 0.72) * top);

    // Blend with glass tint / frost cover
    glass = mix(glass, uTintColor, clamp(uFrostCover, 0.0, 1.0));

    // Inner bevel shading
    float up = clamp(-dir.y, 0.0, 1.0);
    float right = clamp(dir.x, 0.0, 1.0);
    float left = clamp(-dir.x, 0.0, 1.0);
    float down = clamp(dir.y, 0.0, 1.0);
    float inner = uInner * lit;
    float innerBand = smoothstep(-bevel * 0.19, -bevel * 0.024, dist);
    glass *= dimSrgb(float3(1.0 - innerBand * (up + left * 0.6 + right * 0.3 + down * 0.15) * inner * 2.2));
    float deepBand = smoothstep(-bevel * 0.73, -bevel * 0.13, dist);
    glass *= dimSrgb(float3(1.0 - deepBand * left * inner * 2.0));
    float hx = (dist + bevel * 0.45) / max(bevel * 0.26, 1.0);
    float ring = exp(-hx * hx);
    glass *= dimSrgb(float3(1.0 - ring * (right * 0.9 + up * 0.5 + left * 0.4 + down * 0.3) * inner * 1.5));

    // Rim light + Fresnel (leans towards touch light direction when pressed)
    float fresnel = pow(clamp(1.0 - normal.z, 0.0, 1.0), 6.0);
    float rimW = max(1.6, bevel * 0.06);
    float rimLine = 1.0 - smoothstep(0.0, rimW * 1.6, abs(dist + rimW * 1.5));
    float lyNorm = local.y / max(minHalf * 0.6, 12.0);
    float fall = exp(-(lyNorm * lyNorm));
    float studio = right * right * fall * 0.9 + down * down * 0.2 + left * left * 0.55;
    float lightCos = dot(dir, uLightDir);
    float facing = clamp(lightCos, 0.0, 1.0);
    float aimed = facing * facing * 0.9 + clamp(-lightCos, 0.0, 1.0) * 0.45;
    float rimDir = mix(studio, aimed, 0.45);
    float front = mix(right, facing, 0.45);
    glass += float3(1.0) * (rimLine * rimDir * uRim + fresnel * front * 0.45 * step(0.001, uRim)) * lit;

    // Luminance-preserving press glow (GLOW in engine.ts)
    if (uGlow.w > 0.001) {
        float2 gd = (local - uGlow.xy) / max(uGlow.z, 1.0);
        float glowAt = uGlow.w * exp(-dot(gd, gd));
        if (glowAt > 0.001) {
            float luma = max(dot(glass, float3(0.2126, 0.7152, 0.0722)), 0.001);
            float lifted = pow(clamp(luma, 0.001, 1.0), 1.0 / (1.0 + glowAt));
            glass = clamp(glass * (lifted / luma), 0.0, 1.0);
        }
    }

    // Crisp specular border inside the rim + hairline outer edge outline
    if (uBorderAlpha > 0.001 && uBorderWidth > 0.001) {
        float bw = max(uBorderWidth, 0.75);
        float bLine = 1.0 - smoothstep(0.0, bw * 1.35, abs(dist + bw * 0.9));
        glass = mix(glass, uBorderColor, clamp(bLine * uBorderAlpha, 0.0, 1.0));
    }
    if (uOutlineAlpha > 0.001 && uOutlineWidth > 0.001) {
        float ow = max(uOutlineWidth, 0.5);
        float oLine = 1.0 - smoothstep(0.0, ow * 1.4, abs(dist));
        glass = mix(glass, uOutlineColor, clamp(oLine * uOutlineAlpha, 0.0, 1.0));
    }

    glass = clamp(glass, 0.0, 1.0);
    return half4(half3(glass * mask), half(mask));
}
"""

/**
 * Subtle ambient mesh shader for the screen stage behind cards & floating bars.
 * Uses pure bilalgursen/liquid-glass neutral tones (#ececee / #121315) + soft #3291FF glow
 * so glass edge refraction always has rich gradients to bend without hurting text legibility.
 */
private const val STAGE_MESH_AGSL = """
uniform float2 uSize;
uniform float3 uBase;
uniform float3 uAccent;
uniform float3 uHighlight;
uniform float uIsDark;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uSize, float2(1.0, 1.0));
    float2 p1 = uv - float2(0.18, 0.14);
    float2 p2 = uv - float2(0.86, 0.36);
    float2 p3 = uv - float2(0.32, 0.84);
    float orb1 = exp(-dot(p1 * float2(1.0, 1.35), p1 * float2(1.0, 1.35)) * 4.2);
    float orb2 = exp(-dot(p2 * float2(1.0, 1.25), p2 * float2(1.0, 1.25)) * 3.8);
    float orb3 = exp(-dot(p3 * float2(1.0, 1.30), p3 * float2(1.0, 1.30)) * 3.5);

    float accentMix = uIsDark > 0.5 ? 0.13 : 0.085;
    float hiMix = uIsDark > 0.5 ? 0.065 : 0.22;
    float3 col = uBase;
    col = mix(col, uAccent, clamp(orb1 * accentMix + orb3 * (accentMix * 0.72), 0.0, 0.25));
    col = mix(col, uHighlight, clamp(orb2 * hiMix, 0.0, 0.35));
    return half4(half3(col), 1.0);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
class GlassShaderState {
    private val shader = RuntimeShader(LIQUID_GLASS_AGSL)

    fun buildRenderEffect(
        size: Size,
        cornerRadiiPx: FloatArray,
        bevelPx: Float,
        blurPx: Float,
        optics: GlassOptics,
        glowCenterPx: Offset,
        glowRadiusPx: Float,
        glowIntensity: Float,
        lightDir: Offset,
    ): ComposeRenderEffect? {
        if (size.width < 2f || size.height < 2f) return null
        val r0 = cornerRadiiPx.getOrElse(0) { 0f }
        val r1 = cornerRadiiPx.getOrElse(1) { r0 }
        val r2 = cornerRadiiPx.getOrElse(2) { r0 }
        val r3 = cornerRadiiPx.getOrElse(3) { r1 }

        shader.setFloatUniform("uSize", size.width, size.height)
        shader.setFloatUniform("uRadii", r0, r1, r2, r3)
        shader.setFloatUniform("uBevel", bevelPx)
        shader.setFloatUniform("uBendMode", optics.bendMode.uniformValue)
        shader.setFloatUniform("uRefract", optics.refractionPx)
        shader.setFloatUniform("uBendDepth", optics.bendDepth)
        shader.setFloatUniform("uBendCurve", optics.bendCurve)
        shader.setFloatUniform("uMagnify", optics.magnify)
        shader.setFloatUniform("uDispersion", optics.dispersion)
        shader.setFloatUniform("uSaturation", optics.saturation)
        shader.setFloatUniform("uTintColor", optics.tintColor.red, optics.tintColor.green, optics.tintColor.blue)
        shader.setFloatUniform("uFrostCover", optics.tintAlpha)
        shader.setFloatUniform("uRim", optics.rimIntensity)
        shader.setFloatUniform("uInner", optics.innerShading)
        shader.setFloatUniform("uTopRefl", optics.topReflection)
        shader.setFloatUniform(
            "uBorderColor",
            optics.borderColor.red,
            optics.borderColor.green,
            optics.borderColor.blue,
        )
        shader.setFloatUniform("uBorderAlpha", optics.borderAlpha)
        shader.setFloatUniform("uBorderWidth", max(optics.borderWidthDp * 2f, 0.6f))
        shader.setFloatUniform(
            "uOutlineColor",
            optics.outlineColor.red,
            optics.outlineColor.green,
            optics.outlineColor.blue,
        )
        shader.setFloatUniform("uOutlineAlpha", optics.outlineAlpha)
        shader.setFloatUniform("uOutlineWidth", max(optics.outlineWidthDp * 2f, 0.4f))
        shader.setFloatUniform(
            "uGlow",
            glowCenterPx.x,
            glowCenterPx.y,
            max(glowRadiusPx, 1f),
            glowIntensity,
        )
        shader.setFloatUniform("uLightDir", lightDir.x, lightDir.y)
        shader.setFloatUniform("uStrength", optics.lightStrength)

        val glassEffect = RenderEffect.createRuntimeShaderEffect(shader, "uContent")
        val finalEffect = if (blurPx > 0.5f) {
            val blur = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
            RenderEffect.createChainEffect(glassEffect, blur)
        } else {
            glassEffect
        }
        return finalEffect.asComposeRenderEffect()
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
class StageMeshShaderState {
    private val shader = RuntimeShader(STAGE_MESH_AGSL)

    fun asShaderBrush(size: Size, tokens: GlassThemeTokens): Shader {
        shader.setFloatUniform("uSize", max(size.width, 1f), max(size.height, 1f))
        shader.setFloatUniform("uBase", tokens.stage.red, tokens.stage.green, tokens.stage.blue)
        shader.setFloatUniform("uAccent", tokens.accent.red, tokens.accent.green, tokens.accent.blue)
        val highlight = if (tokens.isDark) Color(0xFF162238) else Color(0xFFFFFFFF)
        shader.setFloatUniform("uHighlight", highlight.red, highlight.green, highlight.blue)
        shader.setFloatUniform("uIsDark", if (tokens.isDark) 1f else 0f)
        return shader
    }
}

fun buildFallbackBlurEffect(blurPx: Float): ComposeRenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || blurPx <= 0.5f) return null
    return RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP).asComposeRenderEffect()
}

fun Color.luminanceApprox(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

fun computeCornerRadiiPx(
    size: Size,
    topStartPx: Float,
    topEndPx: Float = topStartPx,
    bottomEndPx: Float = topStartPx,
    bottomStartPx: Float = topStartPx,
): FloatArray {
    val maxR = min(size.width, size.height) * 0.5f
    return floatArrayOf(
        topStartPx.coerceIn(0f, maxR),
        topEndPx.coerceIn(0f, maxR),
        bottomEndPx.coerceIn(0f, maxR),
        bottomStartPx.coerceIn(0f, maxR),
    )
}
