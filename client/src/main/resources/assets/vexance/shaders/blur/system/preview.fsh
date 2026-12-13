#version 150

layout(std140) uniform PreviewData {
    mat4 uProjection;
    vec4 uRect;
    vec4 uParams;
    vec2 uSource;
    float uSmoothing;
    float _pad;
};

in vec2 vLocal;
in vec2 vSize;
in float vAlpha;

out vec4 fragColor;

uniform sampler2D Sampler0;

const float TAU = 6.28318530718;

float cornerNorm(vec2 v) {
    float l2 = length(v);
    float l4 = sqrt(sqrt(v.x * v.x * v.x * v.x + v.y * v.y * v.y * v.y));
    return mix(l2, l4, uSmoothing);
}

float roundedBoxSDF(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + r;
    return min(max(q.x, q.y), 0.0) + cornerNorm(max(q, vec2(0.0))) - r;
}

float hashCell(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

vec3 scene(vec2 uv) {
    float horizon = 0.44;

    vec3 col = mix(vec3(0.085, 0.105, 0.19), vec3(0.86, 0.52, 0.34),
        smoothstep(0.78, horizon - 0.05, uv.y));

    float sun = length((uv - vec2(0.64, 0.58)) * vec2(1.0, 0.78) * 4.6);
    col += vec3(1.0, 0.88, 0.62) * smoothstep(0.52, 0.0, sun) * 0.8;
    col += vec3(0.95, 0.60, 0.42) * smoothstep(0.78, 0.0, sun) * 0.2;

    col += vec3(1.0, 0.93, 0.74) * exp(-abs(uv.y - (horizon + 0.032)) * 250.0) * 0.85;

    float py = horizon - uv.y;
    float depth = clamp(1.0 / max(py, 0.016), 0.35, 30.0);
    float chk = mod(floor((uv.x - 0.5) * depth * 2.2) + floor(depth * 1.7), 2.0);
    vec3 ground = mix(vec3(0.45, 0.47, 0.52), vec3(0.15, 0.16, 0.21), chk);

    ground += vec3(0.9, 0.58, 0.40) * exp(-abs(uv.x - 0.60 - py * 0.35) * 5.0)
        * smoothstep(horizon, 0.02, uv.y) * 0.22;

    ground = mix(ground, vec3(0.62, 0.40, 0.30), smoothstep(0.0, horizon * 0.55, py) * 0.55);

    float bx = floor(uv.x * 9.0);
    float top = horizon - 0.045 - hashCell(vec2(bx, 1.0)) * 0.135
        - 0.025 * hashCell(vec2(bx, 5.0));
    float building = step(top, uv.y) * step(uv.y, horizon + 0.001);
    vec3 buildingCol = vec3(0.13, 0.14, 0.19);
    vec2 wcell = vec2(floor(uv.x * 72.0), floor(uv.y * 96.0));
    float lit = step(0.60, hashCell(wcell + bx * 37.0));
    buildingCol = mix(buildingCol, vec3(1.0, 0.85, 0.56), lit * 0.7);
    col = mix(col, buildingCol, building);

    return col;
}

void main() {
    float radius = min(uParams.x, min(vSize.x, vSize.y) * 0.5);
    vec2 halfSize = vSize * 0.5;
    float dist = roundedBoxSDF(vLocal * vSize - halfSize, halfSize, radius);
    float alpha = clamp(0.5 - dist, 0.0, 1.0) * vAlpha;

    if (alpha < 0.004) {
        discard;
    }

    float mode = uParams.z;
    vec2 texel = 1.35 / max(vSize, vec2(1.0));
    vec2 uv = vLocal;

    float grain = texture(Sampler0, uv * 0.25).r;
    vec3 color;

    if (mode < 0.5) {
        color = (scene(uv) * 4.0
            + scene(uv + vec2(-texel.x, -texel.y))
            + scene(uv + vec2(texel.x, -texel.y))
            + scene(uv + vec2(-texel.x, texel.y))
            + scene(uv + vec2(texel.x, texel.y))) / 8.0;
    } else if (mode < 1.5) {
        vec3 sum = scene(uv) * 2.0;
        float total = 2.0;

        for (int i = 0; i < 8; i++) {
            float a = float(i) / 8.0 * TAU;
            float r = 0.8 + float(i % 2) * 1.3;
            vec2 offset = vec2(cos(a), sin(a)) * texel * r;
            sum += scene(uv + offset);
            total += 1.0;
        }

        color = sum / total;
    } else if (mode < 2.5) {
        vec3 sum = scene(uv) * 3.0;
        float total = 3.0;

        for (int i = 0; i < 12; i++) {
            float a = float(i) / 12.0 * TAU;
            float r = 1.2 + float(i % 3) * 0.9;
            vec2 offset = vec2(cos(a), sin(a)) * texel * r;
            float weight = 1.0 / (0.8 + float(i % 3));
            sum += scene(uv + offset) * weight;
            total += weight;
        }

        color = sum / total;
    } else if (mode < 3.5) {
        vec3 sum = scene(uv) * 2.0;
        float total = 2.0;

        for (int i = 0; i < 12; i++) {
            float a = float(i) / 12.0 * TAU + length(uv - 0.5) * 2.0;
            float r = 1.4 + float(i % 2) * 1.6;
            vec2 offset = vec2(cos(a), sin(a)) * texel * r;
            sum += scene(uv + offset);
            total += 1.0;
        }

        color = sum / total;
    } else if (mode < 4.5) {
        vec3 sum = scene(uv) * 2.0;
        float total = 2.0;
        float swirl = atan(uv.y - 0.5, uv.x - 0.5) + length(uv - 0.5) * 5.0;

        for (int i = 0; i < 12; i++) {
            float t = float(i) / 11.0;
            float a = swirl + t * TAU;
            float r = 0.8 + t * 3.4;
            vec2 offset = vec2(cos(a), sin(a)) * texel * r;
            float weight = 1.0 - abs(t - 0.5) * 0.7;
            sum += scene(uv + offset) * weight;
            total += weight;
        }

        color = sum / total;
    } else if (mode < 5.5) {
        vec3 sum = scene(uv) * 2.0;
        float total = 2.0;

        for (int d = 0; d < 16; d++) {
            float a = float(d) / 16.0 * TAU;

            for (int r = 1; r <= 3; r++) {
                float rad = float(r) * 1.55;
                float weight = 1.0 / (0.7 + float(r) * 0.55);
                vec2 offset = vec2(cos(a), sin(a)) * texel * rad;
                sum += scene(uv + offset) * weight;
                total += weight;
            }
        }

        color = sum / total;
    } else {
        vec3 sum = scene(uv) * 2.0;
        float total = 2.0;

        for (int d = 0; d < 16; d++) {
            float a = float(d) / 16.0 * TAU;
            float petal = 0.52 + 0.48 * sin(a * 5.0 + length(uv - 0.5) * 9.0);

            for (int r = 1; r <= 3; r++) {
                float rad = float(r) * (0.9 + petal * 1.35);
                float weight = 0.65 + petal * 0.35;
                vec2 offset = vec2(cos(a), sin(a)) * texel * rad;
                sum += scene(uv + offset) * weight;
                total += weight;
            }
        }

        color = sum / total;
    }

    color *= 0.998 + 0.002 * grain;

    fragColor = vec4(color, alpha);
}
