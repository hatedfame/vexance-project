#version 150

layout(std140) uniform ImageData {
    mat4 uProjection;
    vec4 uRect;
    vec4 uParams;
    float _depth;
    float uSmoothing;
    float _pad1;
    float _pad2;
    vec4 uTail;
    vec4 uTint;
};

in vec2 vLocal;
in vec2 vUV;
in vec2 vSize;
in float vAlpha;

out vec4 fragColor;

uniform sampler2D Sampler0;

float cornerNorm(vec2 v) {
    float l2 = length(v);
    float l4 = sqrt(sqrt(v.x * v.x * v.x * v.x + v.y * v.y * v.y * v.y));
    return mix(l2, l4, uSmoothing);
}

void main() {
    float radius = min(uParams.x, min(vSize.x, vSize.y) * 0.5);
    vec2 half = vSize * 0.5;
    vec2 q = abs(vLocal * vSize - half) - (half - vec2(radius));
    float sd = cornerNorm(max(q, vec2(0.0))) + min(max(q.x, q.y), 0.0) - radius;
    float alpha = clamp(0.5 - sd, 0.0, 1.0);

    if (alpha < 0.004) {
        discard;
    }

    vec4 tex = texture(Sampler0, vUV);
    fragColor = vec4(tex.rgb * uTint.rgb, tex.a * alpha * vAlpha * uTint.a);
}
