#version 150

layout(std140) uniform BlurData {
    mat4 uProjection;
    vec4 uRect;
    vec4 uScreen;
    vec4 uTexSize;
    vec4 uRadii;
    float uZ;
    float _pad0;
    float _pad1;
    float uSmoothing;
    vec4 uStyle;
};

in vec2 texCoord;
in vec2 pixelCoord;
in vec2 rectSize;
in vec4 cornerRadii;

out vec4 fragColor;

uniform sampler2D Sampler0;

vec4 sampleClamped(vec2 uv) {
    return texture(Sampler0, clamp(uv, vec2(0.0), vec2(1.0)));
}

float cornerNorm(vec2 v) {
    float l2 = length(v);
    float l4 = sqrt(sqrt(v.x * v.x * v.x * v.x + v.y * v.y * v.y * v.y));
    return mix(l2, l4, uSmoothing);
}

float roundedBoxSDF(vec2 p, vec2 b, vec4 r) {
    r.xy = (p.x > 0.0) ? r.yz : r.xw;
    r.x = (p.y > 0.0) ? r.y : r.x;
    vec2 q = abs(p) - b + r.x;
    return min(max(q.x, q.y), 0.0) + cornerNorm(max(q, 0.0)) - r.x;
}

void main() {
    vec3 blurred = sampleClamped(texCoord).rgb;

    float lum = dot(blurred, vec3(0.2126, 0.7152, 0.0722));
    blurred = mix(vec3(lum), blurred, uStyle.y);
    blurred *= uStyle.z;

    vec2 halfSize = rectSize * 0.5;
    vec2 center = pixelCoord - halfSize;
    float maxRadius = min(halfSize.x, halfSize.y);
    vec4 rRadii = min(cornerRadii, vec4(maxRadius));
    float dist = roundedBoxSDF(center, halfSize, rRadii);

    float smoothing = max(fwidth(dist), 0.5);
    float alpha = 1.0 - smoothstep(-smoothing, smoothing, dist);

    if (alpha < 0.01) discard;

    fragColor = vec4(blurred, alpha * uStyle.x);
}
