#version 150

layout(std140) uniform HandFxData {
    vec4 uFx;
    vec4 uColor;
    vec4 uAnchor0;
    vec4 uAnchor1;
    vec4 uAnchor2;
    vec4 uScreen;
    vec4 uDepth;
};

in vec2 vScreen;

out vec4 fragColor;

uniform sampler2D Sampler0;

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash12(i), hash12(i + vec2(1.0, 0.0)), u.x),
        mix(hash12(i + vec2(0.0, 1.0)), hash12(i + vec2(1.0, 1.0)), u.x),
        u.y
    );
}

float fbm(vec2 p) {
    float value = 0.0;
    float amplitude = 0.5;
    for (int i = 0; i < 4; i++) {
        value += noise(p) * amplitude;
        p = p * 2.03 + vec2(17.13, 9.27);
        amplitude *= 0.5;
    }
    return value;
}

float ridged(vec2 p) {
    float value = 0.0;
    float amplitude = 0.5;
    for (int i = 0; i < 3; i++) {
        float n = 1.0 - abs(noise(p) * 2.0 - 1.0);
        value += n * n * amplitude;
        p = p * 2.05 + vec2(3.7, 8.1);
        amplitude *= 0.5;
    }
    return value;
}

float starLayer(vec2 uv, float density, float time) {
    vec2 grid = floor(uv);
    vec2 cell = fract(uv);
    float seed = hash12(grid);

    if (seed < density) {
        return 0.0;
    }

    vec2 center = vec2(hash12(grid + 1.7), hash12(grid + 3.3)) * 0.6 + 0.2;
    float distance = length((cell - center) * 2.0);
    float core = pow(max(0.0, 1.0 - smoothstep(0.0, 0.4, distance)), 2.0);
    float twinkle = 0.35 + 0.65 * sin(time * 2.6 + seed * 47.0);
    return core * max(twinkle, 0.0) * smoothstep(density, 1.0, seed);
}

float linearDepth(vec2 uv) {
    float raw = texture(Sampler0, uv).r;
    float z = raw * 2.0 - 1.0;
    float near = uDepth.x;
    float far = uDepth.y;
    return (2.0 * near * far) / (far + near - z * (far - near));
}

float handMask(vec2 uv) {
    vec2 texel = 1.0 / uScreen.xy;
    float closest = linearDepth(uv);

    for (int i = 0; i < 8; i++) {
        float angle = float(i) * 0.7854;
        vec2 offset = vec2(cos(angle), sin(angle)) * 10.0;
        closest = min(closest, linearDepth(uv + offset * texel));
    }

    closest = min(closest, linearDepth(uv - vec2(0.0, 24.0) * texel));
    closest = min(closest, linearDepth(uv - vec2(0.0, 44.0) * texel));

    return 1.0 - smoothstep(0.6, 1.2, closest);
}

float handFlame(vec2 uv, vec4 anchor, float time, float aspect) {
    float radius = max(anchor.z, 0.04);
    vec2 distance = vec2(uv.x - anchor.x, (uv.y - anchor.y) / aspect) / radius;
    float reach = length(distance);
    float envelope = 1.0 - smoothstep(0.2, 1.0, reach);

    if (envelope <= 0.001) {
        return 0.0;
    }

    float wobble = sin(uv.y * 26.0 + time * 2.2 + anchor.x * 20.0) * 0.012;
    vec2 flameUv = vec2((uv.x + wobble) * 5.0, uv.y * 3.0 - time * 0.55);
    float body = fbm(flameUv) * 0.7 + fbm(flameUv * 2.1 + 4.7) * 0.3;
    float heightFraction = clamp((anchor.y - uv.y) / (radius * aspect) * 0.4 + 0.55,
        0.0, 1.0);
    float shape = smoothstep(0.24, 0.72, body + heightFraction * 0.45);
    return envelope * shape;
}

vec2 aspectUv(vec2 uv, float aspect) {
    return vec2(uv.x * aspect, uv.y);
}

float nebulaDensity(vec2 p, float time) {
    vec2 warp = vec2(
        fbm(p + vec2(0.0, time * 0.12)),
        fbm(p + vec2(5.2, -time * 0.10))
    );
    vec2 swirl = vec2(
        fbm(p + 3.0 * warp + vec2(1.7, 9.2)),
        fbm(p + 3.0 * warp + vec2(8.3, 2.8))
    );
    return fbm(p + 2.2 * swirl);
}

float spaceShape(vec2 uv, float time, float aspect) {
    vec2 p = aspectUv(uv, aspect) * 4.5;
    float n = nebulaDensity(p, time);
    float filaments = ridged(aspectUv(uv, aspect) * 7.0 + vec2(time * 0.1, -time * 0.07));
    n = mix(n, n * 0.55 + filaments * 0.6, 0.4);
    float density = smoothstep(0.18, 0.95, n);
    return clamp(density * (1.0 - smoothstep(0.35, 0.05, n) * 0.85), 0.0, 1.0);
}

vec3 spaceColor(vec2 uv, float time, float aspect, vec3 accent) {
    float density = spaceShape(uv, time, aspect);
    vec3 deep = accent * 0.10;
    vec3 mid = accent * 0.75;
    vec3 hot = mix(accent, vec3(1.0), 0.6);
    vec3 col = mix(deep, mid, density);
    col = mix(col, hot, smoothstep(0.7, 1.0, density));
    vec2 starUv = aspectUv(uv, aspect);
    float stars = starLayer(starUv * 90.0, 0.955, time) * 1.4
        + starLayer(starUv * 42.0 + 7.0, 0.975, time * 0.7) * 2.4
        + starLayer(starUv * 18.0 + 19.4, 0.992, time * 0.5) * 3.5;
    col += mix(vec3(1.0), accent, 0.12) * stars;
    col += accent * smoothstep(0.55, 0.9, density) * 0.55;
    col += vec3(1.0) * smoothstep(0.85, 0.99, density) * 0.6;
    return col;
}

float plasmaShape(vec2 uv, float time, float aspect) {
    vec2 p = aspectUv(uv, aspect);
    float wave = sin(p.x * 12.0 + sin(p.y * 9.0 + time * 0.9) * 2.4)
        + sin(p.y * 15.0 - time * 1.3)
        + sin((p.x + p.y) * 8.0 + time * 0.6);
    return clamp(wave / 6.0 + 0.5, 0.0, 1.0);
}

vec3 plasmaColor(vec2 uv, float time, float aspect, vec3 accent) {
    float band = plasmaShape(uv, time, aspect);
    vec3 col = mix(accent * 0.25, accent, band);
    return mix(col, mix(accent, vec3(1.0), 0.75), smoothstep(0.7, 1.0, band));
}

float iceShape(vec2 uv, float time, float aspect) {
    vec2 p = aspectUv(uv, aspect) * 9.0;
    float veins = ridged(p + vec2(time * 0.05, time * 0.03));
    float cracks = smoothstep(0.55, 0.95, veins);
    float sparkle = smoothstep(0.7, 1.0, noise(p * 2.7 + time * 0.2));
    return clamp(cracks * 0.85 + sparkle * 0.35, 0.0, 1.0);
}

vec3 iceColor(vec2 uv, float time, float aspect, vec3 accent) {
    float shape = iceShape(uv, time, aspect);
    vec3 col = mix(accent * 0.35, mix(accent, vec3(1.0), 0.55), shape);
    return mix(col, vec3(1.0), smoothstep(0.7, 1.0, shape) * 0.7);
}

void main() {
    vec2 uv = vec2(vScreen.x, 1.0 - vScreen.y);
    float time = uFx.x;
    float strength = uFx.y;
    float opacity = uFx.z;
    float anchors = uFx.w;
    float fill = clamp(uDepth.z, 0.0, 1.0);
    float style = uScreen.w;

    if (strength <= 0.001 || opacity <= 0.001) {
        discard;
    }

    float aspect = max(uScreen.z, 0.1);
    float mask = handMask(uv);

    if (mask <= 0.001) {
        discard;
    }

    vec3 accent = uColor.rgb;
    float luma = dot(accent, vec3(0.299, 0.587, 0.114));

    if (luma > 0.45) {
        accent *= 0.45 / luma;
    }

    float shape = 0.0;
    vec3 col = accent;

    if (style < 0.5) {
        if (anchors > 0.5) {
            shape += handFlame(uv, uAnchor0, time, aspect);
        }

        if (anchors > 1.5) {
            shape += handFlame(uv, uAnchor1, time + 3.1, aspect) * 0.9;
        }

        if (anchors > 2.5) {
            shape += handFlame(uv, uAnchor2, time + 1.7, aspect) * 0.9;
        }

        shape = clamp(shape, 0.0, 1.0);
    } else if (style < 1.5) {
        shape = spaceShape(uv, time, aspect);
        col = spaceColor(uv, time, aspect, accent);
    } else if (style < 2.5) {
        shape = plasmaShape(uv, time, aspect);
        col = plasmaColor(uv, time, aspect, accent);
    } else {
        shape = iceShape(uv, time, aspect);
        col = iceColor(uv, time, aspect, accent);
    }

    float amount = mix(shape, 1.0, fill) * mask;

    if (amount <= 0.003) {
        discard;
    }

    if (style < 0.5) {
        vec3 core = min(accent * 1.55 + vec3(0.08), vec3(1.0));
        vec3 mid = accent * 0.85;
        vec3 tip = accent * 0.32;
        col = mix(core, mid, smoothstep(0.12, 0.55, amount));
        col = mix(col, tip, smoothstep(0.55, 1.0, amount));
    }

    float strengthCurve = 1.0 - exp(-clamp(strength, 0.0, 4.0) * 0.95);
    float alpha = clamp(amount * strengthCurve * opacity, 0.0, 1.0);

    if (alpha < 0.004) {
        discard;
    }

    fragColor = vec4(col, alpha);
}
