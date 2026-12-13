#version 150

in vec2 texCoord;

out vec4 fragColor;

uniform sampler2D Sampler0;

vec4 sampleClamped(vec2 uv) {
    return texture(Sampler0, clamp(uv, vec2(0.0), vec2(1.0)));
}

void main() {
    vec2 texel = 1.0 / vec2(textureSize(Sampler0, 0));
    vec2 p = texCoord - 0.5;
    float swirl = atan(p.y, p.x) + length(p) * 1.8;
    vec4 sum = sampleClamped(texCoord) * 2.0;
    float total = 2.0;

    for (int i = 0; i < 8; i++) {
        float t = float(i) / 8.0;
        float angle = swirl + t * 6.2831853;
        float radius = 0.5 + t * 2.5;
        vec2 offset = vec2(cos(angle), sin(angle)) * texel * radius;
        float weight = 1.0 - abs(t - 0.5) * 0.5;
        sum += sampleClamped(texCoord + offset) * weight;
        total += weight;
    }

    fragColor = sum / total;
    fragColor.a = 1.0;
}
