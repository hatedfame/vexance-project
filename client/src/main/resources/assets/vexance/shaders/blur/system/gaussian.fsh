#version 150

in vec2 texCoord;

out vec4 fragColor;

uniform sampler2D Sampler0;

vec4 sampleClamped(vec2 uv) {
    return texture(Sampler0, clamp(uv, vec2(0.0), vec2(1.0)));
}

layout(std140) uniform BlurData {
    mat4 uProjection;
    vec4 rect;
    vec4 screen;
    vec4 framebufferSize;
    vec4 radii;
    vec4 color;
    float uZ;
};

void main() {
    float radius = radii.x;
    vec2 texel = color.xy / framebufferSize.xy;

    if (radius <= 0.0) {
        fragColor = sampleClamped(texCoord);
        fragColor.a = 1.0;
        return;
    }

    float sigma = max(radius * 0.333, 0.5);
    float twoSigmaSq = 2.0 * sigma * sigma;
    float stepSize = radius * 0.16666667;

    vec4 sum = sampleClamped(texCoord);
    float wSum = 1.0;

    for (int i = 1; i <= 6; i++) {
        float d = float(i) * stepSize;
        float w = exp(-(d * d) / twoSigmaSq);
        vec2 off = texel * d;
        sum += (sampleClamped(texCoord + off) + sampleClamped(texCoord - off)) * w;
        wSum += w * 2.0;
    }

    fragColor = sum / wSum;
    fragColor.a = 1.0;
}
