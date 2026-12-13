#version 150

in vec2 texCoord;

out vec4 fragColor;

uniform sampler2D Sampler0;

vec4 sampleClamped(vec2 uv) {
    return texture(Sampler0, clamp(uv, vec2(0.0), vec2(1.0)));
}

void main() {
    vec2 offset = 0.25 / vec2(textureSize(Sampler0, 0));

    vec4 sum = sampleClamped(texCoord + vec2(-offset.x * 2.0, 0.0));
    sum += sampleClamped(texCoord + vec2(0.0, offset.y * 2.0));
    sum += sampleClamped(texCoord + vec2(offset.x * 2.0, 0.0));
    sum += sampleClamped(texCoord + vec2(0.0, -offset.y * 2.0));

    sum += sampleClamped(texCoord + vec2(-offset.x, -offset.y)) * 2.0;
    sum += sampleClamped(texCoord + vec2(-offset.x, offset.y)) * 2.0;
    sum += sampleClamped(texCoord + vec2(offset.x, offset.y)) * 2.0;
    sum += sampleClamped(texCoord + vec2(offset.x, -offset.y)) * 2.0;

    fragColor = sum / 12.0;
    fragColor.a = 1.0;
}
