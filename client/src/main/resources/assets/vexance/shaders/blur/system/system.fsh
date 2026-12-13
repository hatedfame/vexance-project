#version 150

in vec2 texCoord;
in vec2 offset;

out vec4 fragColor;

uniform sampler2D Sampler0;

vec4 sampleClamped(vec2 uv) {
    return texture(Sampler0, clamp(uv, vec2(0.0), vec2(1.0)));
}

void main() {
    vec4 sum = sampleClamped(texCoord) * 4.0;
    sum += sampleClamped(texCoord + vec2(-offset.x, -offset.y));
    sum += sampleClamped(texCoord + vec2( offset.x, -offset.y));
    sum += sampleClamped(texCoord + vec2(-offset.x,  offset.y));
    sum += sampleClamped(texCoord + vec2( offset.x,  offset.y));
    fragColor = sum / 8.0;
    fragColor.a = 1.0;
}
