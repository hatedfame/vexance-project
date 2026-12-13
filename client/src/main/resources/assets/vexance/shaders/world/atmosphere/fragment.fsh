#version 150

layout(std140) uniform AtmosphereData {
    mat4 uViewProjection;
    mat4 uInverseViewProjection;
    vec4 uScreen;
    vec4 uCamera;
    vec4 uPlane;
    vec4 uReflection;
    vec4 uNeon;
    vec4 uColor;
};

in vec2 vScreen;

out vec4 fragColor;

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

vec2 textureUv(vec2 screen) {
    return vec2(screen.x, 1.0 - screen.y);
}

float linearDepth(float raw) {
    float near = uPlane.y;
    float far = uPlane.z;
    float z = raw * 2.0 - 1.0;
    return (2.0 * near * far) / (far + near - z * (far - near));
}

vec3 worldAt(vec2 screen) {
    vec2 clamped = clamp(screen, vec2(0.0), vec2(1.0));
    float raw = texture(Sampler1, textureUv(clamped)).r;
    vec2 ndc = vec2(clamped.x * 2.0 - 1.0, 1.0 - clamped.y * 2.0);
    vec4 point = uInverseViewProjection * vec4(ndc, raw * 2.0 - 1.0, 1.0);
    return point.xyz / point.w;
}

float luminance(vec3 color) {
    return dot(color, vec3(0.2126, 0.7152, 0.0722));
}

vec3 sampleScene(vec2 uv) {
    vec2 clamped = clamp(uv, vec2(0.0), vec2(0.999));
    return texture(Sampler0, clamped).rgb;
}

vec4 reflectionPass(vec2 screen) {
    float strength = uReflection.x;

    if (strength <= 0.001 || uCamera.y <= uPlane.x) {
        return vec4(0.0);
    }

    vec2 uv = textureUv(screen);
    float horizon = uPlane.w;
    float below = horizon - uv.y;

    if (below <= 0.004) {
        return vec4(0.0);
    }

    float raw = texture(Sampler1, uv).r;

    if (raw >= 0.9999) {
        return vec4(0.0);
    }

    vec3 point = worldAt(screen);
    float surface = 1.0 - smoothstep(0.2, 1.2, point.y - uPlane.x);

    if (surface <= 0.001) {
        return vec4(0.0);
    }

    vec3 viewDirection = normalize(point - uCamera.xyz);

    if (viewDirection.y >= -0.001) {
        return vec4(0.0);
    }

    float planeDistance = (uPlane.x - uCamera.y) / viewDirection.y;
    vec3 planePoint = uCamera.xyz + viewDirection * planeDistance;
    float distance = length(planePoint - uCamera.xyz);

    vec2 mirrorUv = vec2(uv.x, horizon + below);
    float ripple = uReflection.y;
    float waveTime = uScreen.z;

    if (ripple > 0.001) {
        float wave = sin(point.x * 2.3 + waveTime * 1.7)
            * cos(point.z * 2.1 - waveTime * 1.3);
        mirrorUv.x += wave * 0.004 * ripple;
        mirrorUv.y += sin(point.x * 1.7 + point.z * 1.9 + waveTime * 2.1) * 0.002 * ripple;
    }

    float mirrorFade = 1.0 - smoothstep(0.88, 1.0, mirrorUv.y);

    if (mirrorFade <= 0.001) {
        return vec4(0.0);
    }

    vec2 texel = 1.0 / vec2(textureSize(Sampler0, 0));
    float blur = 1.0 + distance * 0.075;
    vec2 spread = texel * blur;
    vec3 color = sampleScene(mirrorUv) * 0.36;
    color += sampleScene(mirrorUv + vec2(spread.x, 0.0)) * 0.16;
    color += sampleScene(mirrorUv - vec2(spread.x, 0.0)) * 0.16;
    color += sampleScene(mirrorUv + vec2(0.0, spread.y)) * 0.16;
    color += sampleScene(mirrorUv - vec2(0.0, spread.y)) * 0.16;
    color *= 0.86 + luminance(color) * uReflection.z;

    float grazing = 1.0 - clamp(abs(viewDirection.y), 0.0, 1.0);
    float fresnel = pow(grazing, 2.5);
    float horizonFade = smoothstep(0.0, 0.09, below);
    float distanceFade = pow(clamp(1.0 - distance / uCamera.w, 0.0, 1.0), 1.4);
    float alpha = clamp(strength * surface * mirrorFade * fresnel * horizonFade
        * distanceFade, 0.0, 0.8);

    return vec4(color, alpha);
}

vec4 neonPass(vec2 screen) {
    float strength = uNeon.x;

    if (strength <= 0.001) {
        return vec4(0.0);
    }

    vec2 uv = textureUv(screen);
    vec2 pixel = 1.0 / max(uScreen.xy, vec2(1.0));
    float raw = texture(Sampler1, uv).r;

    if (raw >= 0.9999) {
        return vec4(0.0);
    }

    float center = linearDepth(raw);
    float edge = 0.0;

    for (int index = 0; index < 8; index++) {
        float angle = float(index) * 0.785398;
        vec2 offset = vec2(cos(angle), sin(angle)) * pixel * uNeon.y;
        float sampleDepth = linearDepth(texture(Sampler1, uv + offset).r);
        edge += abs(sampleDepth - center) / max(center, 0.001);
    }

    edge = edge / 8.0 * (0.6 + uNeon.z);
    float line = smoothstep(0.012, 0.07, edge);
    float pulse = 0.78 + 0.22 * sin(uScreen.z * 2.2 + screen.y * 6.0);
    float intensity = clamp(line * strength * pulse * (1.0 + uNeon.z), 0.0, 1.0);

    if (intensity <= 0.001) {
        return vec4(0.0);
    }

    return vec4(uColor.rgb * intensity, 1.0);
}

float hashSnow(vec2 point) {
    vec2 value = fract(point * vec2(123.34, 456.21));
    value += dot(value, value + 45.32);
    return fract(value.x * value.y);
}

float noiseSnow(vec2 point) {
    vec2 cell = floor(point);
    vec2 fraction = fract(point);
    fraction = fraction * fraction * (3.0 - 2.0 * fraction);
    float bottom = mix(hashSnow(cell), hashSnow(cell + vec2(1.0, 0.0)), fraction.x);
    float top = mix(hashSnow(cell + vec2(0.0, 1.0)), hashSnow(cell + vec2(1.0, 1.0)), fraction.x);
    return mix(bottom, top, fraction.y);
}

vec4 snowPass(vec2 screen) {
    float intensity = uReflection.x;

    if (intensity <= 0.001) {
        return vec4(0.0);
    }

    float time = uScreen.z;
    vec2 uv = screen;
    float blobs = smoothstep(0.42, 0.78, noiseSnow(uv * 6.0 + vec2(time * 0.05, time * 0.19)));
    blobs += smoothstep(0.5, 0.86, noiseSnow(uv * 12.0 - vec2(time * 0.07, time * 0.31))) * 0.72;
    float coverage = clamp(blobs, 0.0, 1.0);

    vec2 grid = uv * vec2(30.0, 18.0);
    grid.y += time * 1.1;
    vec2 cell = floor(grid);
    vec2 local = fract(grid) - 0.5;
    float seed = hashSnow(cell);
    vec2 wobble = vec2(sin(time * 1.7 + seed * 6.28), cos(time * 1.3 + seed * 6.28)) * 0.16;
    float flake = 1.0 - smoothstep(0.03, 0.15, length(local - wobble));
    flake *= step(0.68, seed);

    float white = clamp(coverage * 0.78 + flake * 0.55, 0.0, 1.0) * intensity;
    return vec4(vec3(0.95, 0.98, 1.0), white * 0.94);
}

void main() {
    if (uScreen.w < 0.5) {
        fragColor = reflectionPass(vScreen);
    } else if (uScreen.w < 1.5) {
        fragColor = neonPass(vScreen);
    } else {
        fragColor = snowPass(vScreen);
    }
}
