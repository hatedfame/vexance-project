#version 410 core

#define MAX_SHAPES 128

struct Shape {
    mat4 projection;
    vec4 rect;
    vec4 params;
    vec4 color;
};

layout(std140) uniform Uniforms {
    Shape shapes[MAX_SHAPES];
};

out vec2 vUV;
out vec2 vSize;
out vec4 vShape;
out vec4 vColor;

void main() {
    vec2 vertices[4] = vec2[](
        vec2(0.0, 0.0),
        vec2(1.0, 0.0),
        vec2(1.0, 1.0),
        vec2(0.0, 1.0)
    );

    int indices[6] = int[](0, 1, 2, 2, 3, 0);
    int shape = gl_VertexID / 6;
    Shape data = shapes[shape];
    vec2 vertex = vertices[indices[gl_VertexID - shape * 6]];

    vUV = vertex;
    vSize = data.rect.zw;
    vShape = data.params;
    vColor = data.color;

    vec2 pos = data.rect.xy + vertex * data.rect.zw;
    gl_Position = data.projection * vec4(pos, 0.0, 1.0);
}
