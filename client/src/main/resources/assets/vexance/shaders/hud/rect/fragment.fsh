#version 410 core

layout(std140) uniform Uniforms {
    mat4 uProjection;
    vec4 uRect;
    vec4 uRadii;
    float uZ;
    float uSmoothing;
    vec2 uFlags;
    vec4 uColors[9];
};

in vec2 vUV;
in vec2 vSize;

out vec4 fragColor;

float cornerNorm(vec2 v) {
    float l2 = length(v);
    float l4 = sqrt(sqrt(v.x * v.x * v.x * v.x + v.y * v.y * v.y * v.y));
    return mix(l2, l4, uSmoothing);
}

float sdRoundedBox(vec2 p, vec2 b, vec4 r) {
    r.xy = (p.x > 0.0) ? r.xy : r.zw;
    r.x  = (p.y < 0.0) ? r.x  : r.y;
    vec2 q = abs(p) - b + r.x;
    return min(max(q.x, q.y), 0.0) + cornerNorm(max(q, 0.0)) - r.x;
}

float dither(vec2 uv) {
    return (fract(sin(dot(uv.xy, vec2(12.9898, 78.233))) * 43758.5453123) - 0.5) * (1.0 / 255.0);
}

vec3 hsv2rgb(vec3 c) {
    vec4 k = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
    vec3 p = abs(fract(c.xxx + k.xyz) * 6.0 - k.www);
    return c.z * mix(k.xxx, clamp(p - k.xxx, 0.0, 1.0), c.y);
}

vec4 sampleColor(vec2 uv) {
    float x = uv.x * 2.0;
    float y = uv.y * 2.0;

    int ix = int(floor(x));
    int iy = int(floor(y));
    ix = clamp(ix, 0, 1);
    iy = clamp(iy, 0, 1);

    float fx = fract(x);
    float fy = fract(y);

    fx = fx * fx * fx * (fx * (fx * 6.0 - 15.0) + 10.0);
    fy = fy * fy * fy * (fy * (fy * 6.0 - 15.0) + 10.0);

    vec4 c00 = uColors[iy * 3 + ix];
    vec4 c10 = uColors[iy * 3 + ix + 1];
    vec4 c01 = uColors[(iy + 1) * 3 + ix];
    vec4 c11 = uColors[(iy + 1) * 3 + ix + 1];

    vec4 top = mix(c00, c10, fx);
    vec4 bot = mix(c01, c11, fx);
    return mix(top, bot, fy);
}

void main() {
    vec2 pixelPos = vUV * vSize;
    vec2 center = vSize * 0.5;

    float dist = sdRoundedBox(pixelPos - center, center, uRadii);
    float gradient = max(length(vec2(dFdx(dist), dFdy(dist))), 0.0001);
    float alpha = clamp(0.5 - dist / (gradient * 1.15), 0.0, 1.0);

    if (alpha <= 0.0) discard;

    vec4 color;

    if (uFlags.x > 0.5) {
        float hue = fract(mix(0.0, 0.78, vUV.x) + vUV.y * 0.12);
        color = vec4(hsv2rgb(vec3(hue, 0.62, 0.98)), uColors[0].a);
    } else {
        color = sampleColor(vUV);
    }

    color.rgb += dither(pixelPos);

    fragColor = vec4(color.rgb, color.a * alpha);
}
