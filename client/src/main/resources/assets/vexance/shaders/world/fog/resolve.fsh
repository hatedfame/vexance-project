#version 330

uniform sampler2D FogSampler;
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

float viewDepth(ivec2 p) {
    float d = texelFetch(DepthSampler, p, 0).r;
    vec2 ndc = (vec2(p) + 0.5) / Target.zw * 2.0 - 1.0;
    vec4 v = vec4(ndc, d * 2.0 - 1.0, 1.0);
    float vz = invProj[0].z * v.x + invProj[1].z * v.y + invProj[2].z * v.z + invProj[3].z * v.w;
    float vw = invProj[0].w * v.x + invProj[1].w * v.y + invProj[2].w * v.z + invProj[3].w * v.w;
    return -vz / vw;
}

void main() {
    ivec2 full = ivec2(gl_FragCoord.xy);
    float z0 = viewDepth(full);
    vec2 lowPos = gl_FragCoord.xy * Target.xy / Target.zw - 0.5;
    ivec2 center = ivec2(floor(lowPos + 0.5));
    ivec2 maxLow = ivec2(Target.xy) - 1;
    ivec2 maxFull = ivec2(Target.zw) - 1;
    float tol = 0.025 * abs(z0) + 0.06;
    vec4 sum = vec4(0.0);
    float wsum = 0.0;
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            ivec2 lp = clamp(center + ivec2(i, j), ivec2(0), maxLow);
            ivec2 fp = min(ivec2((vec2(lp) + 0.5) * Target.zw / Target.xy), maxFull);
            float dz = (viewDepth(fp) - z0) / tol;
            vec2 o = vec2(lp) - lowPos;
            float w = exp(-dot(o, o) * 1.3) / (1.0 + dz * dz) + 1.0e-6;
            sum += texelFetch(FogSampler, lp, 0) * w;
            wsum += w;
        }
    }
    vec4 fog = sum / wsum;
    fragColor = fog;
}
