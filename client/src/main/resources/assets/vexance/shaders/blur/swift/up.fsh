#version 150

in vec2 texCoord;

out vec4 fragColor;

uniform sampler2D Sampler0;

vec4 sampleClamped(vec2 uv) {
    return texture(Sampler0, clamp(uv, vec2(0.0), vec2(1.0)));
}

const float TAU = 6.28318530718;

void main() {
    vec2 texel = 1.0 / vec2(textureSize(Sampler0, 0));
    vec4 sum = sampleClamped(texCoord) * 2.0;
    float total = 2.0;

    for (int d = 0; d < 16; d++) {
        float angle = (float(d) + 0.5) / 16.0 * TAU + length(texCoord - 0.5) * 0.9;

        for (int r = 1; r <= 2; r++) {
            float radius = 0.65 + float(r) * 1.15;
            float weight = 1.0 / (0.8 + float(r) * 0.7);
            vec2 offset = vec2(cos(angle), sin(angle)) * texel * radius;
            sum += sampleClamped(texCoord + offset) * weight;
            total += weight;
        }
    }

    fragColor = sum / total;
    fragColor.a = 1.0;
}
