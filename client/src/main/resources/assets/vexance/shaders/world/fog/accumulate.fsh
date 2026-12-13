#version 330

uniform sampler2D RawSampler;
uniform sampler2D HistorySampler;
uniform sampler2D DepthSampler;

layout(std140) uniform FlowFog {
    vec4 Target;
    vec4 Frame;
    mat4 CleanProj;
    mat4 InvView;
    mat4 PrevView;
    vec4 CamDelta;
    vec4 Camera;
    vec4 LightDir;
    vec4 LightColor;
    vec4 Ambient;
    vec4 Glow;
    vec4 Tone1;
    vec4 Tone2;
    vec4 Shape;
    vec4 Drift;
    vec4 Swirl;
    vec4 March;
    vec4 WakeBound;
    vec4 Wake[8];
    vec4 WakeVel[8];
};

in vec2 texCoord;
flat in mat4 invProj;

out vec4 fragColor;

float ign(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

void main() {
    ivec2 lp = ivec2(gl_FragCoord.xy);
    ivec2 maxLow = ivec2(Target.xy) - 1;
    vec4 cur = texelFetch(RawSampler, lp, 0);
    if (Frame.y < 0.5) {
        fragColor = cur;
        return;
    }
    vec4 m1 = vec4(0.0);
    vec4 m2 = vec4(0.0);
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            vec4 c = texelFetch(RawSampler, clamp(lp + ivec2(i, j), ivec2(0), maxLow), 0);
            m1 += c;
            m2 += c * c;
        }
    }
    m1 /= 9.0;
    vec4 sigma = sqrt(max(m2 / 9.0 - m1 * m1, vec4(0.0)));
    vec4 lo = m1 - sigma * 1.4 - 1.5 / 255.0;
    vec4 hi = m1 + sigma * 1.4 + 1.5 / 255.0;

    ivec2 fp = min(ivec2((vec2(lp) + 0.5) * Target.zw / Target.xy), ivec2(Target.zw) - 1);
    float depth = texelFetch(DepthSampler, fp, 0).r;
    vec2 ndc = (vec2(fp) + 0.5) / Target.zw * 2.0 - 1.0;
    vec4 mid = invProj * vec4(ndc, 0.0, 1.0);
    vec3 dirView = normalize(mid.xyz / mid.w);
    float dist = March.x * 0.5;
    if (depth < 1.0) {
        vec4 v = invProj * vec4(ndc, depth * 2.0 - 1.0, 1.0);
        dist = min(length(v.xyz / v.w), dist);
    }
    vec3 dir = mat3(InvView) * dirView;
    vec4 clip = CleanProj * (PrevView * vec4(dir * dist + CamDelta.xyz, 1.0));
    if (clip.w <= 0.01) {
        fragColor = cur;
        return;
    }
    vec2 uv = clip.xy / clip.w * 0.5 + 0.5;
    if (uv.x < 0.0 || uv.y < 0.0 || uv.x > 1.0 || uv.y > 1.0) {
        fragColor = cur;
        return;
    }
    vec4 hist = clamp(texture(HistorySampler, uv), lo, hi);
    float n = (fract(ign(gl_FragCoord.xy + vec2(5.0, 11.0)) + Frame.x * 0.5698403) - 0.5) / 255.0;
    fragColor = mix(hist, cur, 0.14) + n;
}
