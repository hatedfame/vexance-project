#version 150

layout(std140) uniform MenuData {
    vec4 uParams;
    vec4 uAccent;
    vec4 uBase;
    vec4 uCursor;
};

in vec2 vScreen;

out vec4 fragColor;

float hash(vec2 point) {
    return fract(sin(dot(point, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 point) {
    vec2 cell = floor(point);
    vec2 offset = fract(point);
    vec2 blend = offset * offset * (3.0 - 2.0 * offset);

    return mix(
        mix(hash(cell), hash(cell + vec2(1.0, 0.0)), blend.x),
        mix(hash(cell + vec2(0.0, 1.0)), hash(cell + vec2(1.0, 1.0)), blend.x),
        blend.y);
}

float fbm(vec2 point) {
    float value = 0.0;
    float amplitude = 0.5;

    for (int index = 0; index < 3; index++) {
        value += amplitude * noise(point);
        point = point * 2.07 + vec2(11.3, 7.1);
        amplitude *= 0.5;
    }

    return value;
}

void main() {
    float time = uParams.x;
    float variant = uParams.y;
    float alpha = uParams.z;
    float aspect = uParams.w;

    vec2 drift = (uCursor.xy - 0.5) * 0.055;
    vec2 center = vec2(0.5, 0.48)
        + vec2(sin(variant * 2.1), cos(variant * 1.7)) * 0.055 + drift;
    vec2 point = (vScreen - center) * vec2(aspect, 1.0);
    float flow = fbm(point * 1.45 + variant * 3.7);
    float detail = fbm(point * 3.2 + variant * 8.2);

    float pulse = 0.5 + 0.5 * sin(time * 0.62);
    float glow = exp(-dot(point * vec2(0.78, 1.12), point * vec2(0.78, 1.12)) * 3.4);
    vec3 tint = mix(uAccent.rgb, vec3(0.32, 0.52, 0.95), fract(variant * 0.37));
    vec3 color = uBase.rgb;
    color += vec3(0.016, 0.017, 0.019) * glow * (0.92 + 0.16 * pulse);
    color += tint * glow * (0.010 + 0.004 * pulse) * (0.6 + 0.4 * uAccent.a);
    color += (flow - 0.5) * 0.012 + (detail - 0.5) * 0.005;
    color += tint * (flow * 0.010 + detail * 0.004) * (0.85 + 0.3 * pulse)
        * (0.6 + 0.4 * uAccent.a);

    vec2 cursorDelta = (vScreen - uCursor.xy) * vec2(aspect, 1.0);
    float cursorGlow = exp(-dot(cursorDelta, cursorDelta) * 7.0);
    color += tint * cursorGlow * 0.006 * (0.85 + 0.3 * pulse);

    float edge = length((vScreen - 0.5) * vec2(aspect * 0.72, 1.0));
    color *= 1.0 - smoothstep(0.34, 1.05, edge) * 0.28;

    fragColor = vec4(max(color, vec3(0.0)), alpha);
}
