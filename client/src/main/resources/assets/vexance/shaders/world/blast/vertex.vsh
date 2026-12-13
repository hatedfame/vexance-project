#version 330

layout(std140) uniform BlastVolume {
    vec4 Target;
    mat4 CleanProj;
    mat4 InvView;
    vec4 Camera;
    vec4 Center;
    vec4 Params;
    vec4 Shape;
    vec4 Fire;
    vec4 Smoke;
    vec4 Ground;
};

out vec2 texCoord;
flat out mat4 invProj;

void main() {
    vec2 uv = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
    gl_Position = vec4(uv * 2.0 - 1.0, 0.0, 1.0);
    texCoord = uv;
    invProj = inverse(CleanProj);
}
