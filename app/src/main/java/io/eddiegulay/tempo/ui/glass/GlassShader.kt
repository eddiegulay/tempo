package io.eddiegulay.tempo.ui.glass

import org.intellij.lang.annotations.Language

/**
 * Bends what is behind one beveled pane, splits its colours at the edge, tints it and lights the rim.
 *
 * Adapted from Rahkeen/MaterialGlass (MIT, see licenses/materialglass). Two differences: one shape
 * per pane, and the output keeps the backdrop's transparency. The original writes opaque pixels, which
 * over a system wallpaper turns every empty part of the page black.
 */
@Language("AGSL")
internal const val GlassShaderSource = """
    uniform shader background;
    uniform float2 center;
    uniform float2 halfSize;
    uniform float4 radii;
    uniform float4 tint;
    uniform float extrusion;
    uniform float bevelWidth;
    uniform float strength;
    uniform float aberration;

    const float eps = 2.0;

    // Positive inside. radii: top-left, top-right, bottom-right, bottom-left.
    float sdf(float2 point) {
        float2 p = point - center;
        float2 side = p.x > 0.0 ? radii.yz : radii.xw;
        float r = clamp(p.y > 0.0 ? side.y : side.x, 0.0, min(halfSize.x, halfSize.y));
        float2 q = abs(p) - halfSize + r;
        return -(length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r);
    }

    float surfaceHeight(float2 point) {
        float t = clamp(sdf(point) / bevelWidth, 0.0, 1.0);
        return extrusion * sqrt(1.0 - (1.0 - t) * (1.0 - t));
    }

    half4 tinted(half4 seen) {
        return half4(mix(seen.rgb, half3(tint.rgb), tint.a), mix(seen.a, 1.0, tint.a));
    }

    half4 main(float2 point) {
        float d = sdf(point);
        float mask = smoothstep(-1.0, 1.0, d);
        if (mask <= 0.0) return half4(0.0);
        if (d > bevelWidth + eps) return tinted(background.eval(point));

        float3 n = normalize(float3(
            surfaceHeight(point - float2(eps, 0.0)) - surfaceHeight(point + float2(eps, 0.0)),
            surfaceHeight(point - float2(0.0, eps)) - surfaceHeight(point + float2(0.0, eps)),
            2.0 * eps));
        float3 viewDir = float3(0.0, 0.0, 1.0);
        float2 bend = refract(viewDir, n, 1.0 / 1.5).xy;
        float2 offset = bend * strength;
        float2 split = bend * aberration;
        half4 red = background.eval(point + offset + split);
        half4 green = background.eval(point + offset);
        half4 blue = background.eval(point + offset - split);
        half4 seen = half4(red.r, green.g, blue.b, max(red.a, max(green.a, blue.a)));

        float2 rimDir = normalize(n.xy + float2(1e-5, 0.0));
        float directional = pow(abs(dot(rimDir, float2(0.7071, 0.7071))), 4.0);
        half rim = half((1.0 - dot(n, viewDir)) * (0.15 + 0.85 * directional));

        half4 lit = tinted(seen);
        lit.a = min(lit.a + rim, 1.0);
        lit.rgb = clamp(lit.rgb + rim, half3(0.0), half3(lit.a));
        return lit * half(mask);
    }
"""
