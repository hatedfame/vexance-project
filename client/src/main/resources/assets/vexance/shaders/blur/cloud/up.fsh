#version 150

in vec2 texCoord;

out vec4 fragColor;

uniform sampler2D Sampler0;

vec4 sampleClamped(vec2 uv) {
    return texture(Sampler0, clamp(uv, vec2(0.0), vec2(1.0)));
}

void main() {
    vec2 halfTexel = 1.0 / vec2(textureSize(Sampler0, 0));

    fragColor = (
        sampleClamped(texCoord + vec2(-halfTexel.x * 2.0, 0.0)) +
        sampleClamped(texCoord + vec2(-halfTexel.x, halfTexel.y)) * 2.0 +
        sampleClamped(texCoord + vec2(0.0, halfTexel.y * 2.0)) +
        sampleClamped(texCoord + halfTexel) * 2.0 +
        sampleClamped(texCoord + vec2(halfTexel.x * 2.0, 0.0)) +
        sampleClamped(texCoord + vec2(halfTexel.x, -halfTexel.y)) * 2.0 +
        sampleClamped(texCoord + vec2(0.0, -halfTexel.y * 2.0)) +
        sampleClamped(texCoord - halfTexel) * 2.0
    ) / 12.0;
    fragColor.a = 1.0;
}
