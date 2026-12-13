#version 150

layout(std140) uniform PreviewData {
    mat4 uProjection;
    vec4 uRect;
    vec4 uParams;
    vec2 uSource;
    float uSmoothing;
    float _pad;
};

out vec2 vLocal;
out vec2 vSize;
out float vAlpha;

void main() {
    vec2 vertices[4] = vec2[](
        vec2(0.0, 0.0),
        vec2(1.0, 0.0),
        vec2(1.0, 1.0),
        vec2(0.0, 1.0)
    );
    int indices[6] = int[](0, 1, 2, 2, 3, 0);
    vec2 vertex = vertices[indices[gl_VertexID]];

    vec2 pos = uRect.xy + vertex * uRect.zw;
    gl_Position = uProjection * vec4(pos, 0.0, 1.0);

    vLocal = vertex;
    vSize = uRect.zw;
    vAlpha = uParams.y;
}
