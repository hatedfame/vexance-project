#version 410 core

in vec2 vUv;
out vec4 fragColor;

layout(std140) uniform ScanData {
    mat4 uInvMvp;
    vec4 uCenter;
    vec4 uBoxMin;
    vec4 uBoxMax;
    vec4 uMisc;
    vec4 uColor;
};

uniform sampler2D DepthSampler;

const float BAND_HALF = 0.02;
const float WAVE_AMP = 0.03;
const float TRAIL_LEN = 0.5;
const float TRAIL_STRENGTH = 0.5;
const float GLOW_LEN = 0.12;
const float GLOW_STRENGTH = 0.6;
const float AMBIENT_LEN = 0.55;
const float AMBIENT_STRENGTH = 0.12;
const float HOT_MIX = 0.7;

void main() {
    float rawDepth = texture(DepthSampler, vUv).r;

    if (rawDepth >= 0.99999) {
        discard;
    }

    vec4 clip = vec4(vUv * 2.0 - 1.0, rawDepth * 2.0 - 1.0, 1.0);
    vec4 wp = uInvMvp * clip;
    vec3 pos = wp.xyz / wp.w;

    if (pos.x < uBoxMin.x || pos.x > uBoxMax.x || pos.y < uBoxMin.y
        || pos.y > uBoxMax.y || pos.z < uBoxMin.z || pos.z > uBoxMax.z) {
        discard;
    }

    vec2 radial = pos.xz - uCenter.xz;
    float theta = atan(radial.y, radial.x);
    float wave = WAVE_AMP * (sin(theta * 3.0 + uMisc.w * 2.6)
        + 0.45 * sin(theta * 5.0 - uMisc.w * 3.4));
    float d = pos.y - (uMisc.x + wave);
    float dist = abs(d);

    float core = 1.0 - smoothstep(BAND_HALF * 0.7, BAND_HALF, dist);
    float hot = 1.0 - smoothstep(BAND_HALF * 0.25, BAND_HALF * 0.45, dist);
    float glow = exp(-dist / GLOW_LEN) * GLOW_STRENGTH;
    float ambient = exp(-dist / AMBIENT_LEN) * AMBIENT_STRENGTH;

    float trail = 0.0;
    float behind = -d * uMisc.y - BAND_HALF;

    if (behind > 0.0) {
        float trailLen = TRAIL_LEN * (0.25 + 0.75 * uMisc.z);
        trail = (1.0 - clamp(behind / trailLen, 0.0, 1.0)) * TRAIL_STRENGTH;
    }

    vec3 hotColor = mix(uColor.rgb, vec3(1.0), HOT_MIX);
    vec3 result = uColor.rgb * (core + glow + ambient + trail) + hotColor * hot;
    fragColor = vec4(result, uColor.a);
}
