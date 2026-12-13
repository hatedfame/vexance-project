#version 330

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

out vec2 texCoord;
flat out mat4 invProj;

void main() {
    vec2 uv = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
    gl_Position = vec4(uv * 2.0 - 1.0, 0.0, 1.0);
    texCoord = uv;
    invProj = inverse(CleanProj);
}
