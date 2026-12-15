#version 410 core

in vec2 vUV;
in vec2 vSize;
in vec4 vShape;
in vec4 vColor;

out vec4 fragColor;

void main() {
    vec2 pixelPos = vUV * vSize;
    vec2 center = vSize * 0.5;
    float dist = length(pixelPos - center);
    float alpha;

    if (vShape.z < 0.5) {
        float ring = abs(dist - vShape.x) - vShape.y * 0.5;
        float edge = max(fwidth(ring), 0.5);
        alpha = 1.0 - smoothstep(-edge, edge, ring);
    } else if (vShape.z < 1.5) {
        float edge = max(fwidth(dist), 0.5);
        alpha = 1.0 - smoothstep(vShape.x - edge, vShape.x + edge, dist);
    } else if (vShape.z < 2.5) {
        alpha = pow(clamp(1.0 - dist / max(vShape.x, 0.0001), 0.0, 1.0), max(vShape.y, 0.0001));
    } else if (vShape.z < 3.5) {
        float ring = abs(dist - vShape.x) - vShape.y * 0.5;
        float edge = max(fwidth(ring), 0.5);
        float ringAlpha = 1.0 - smoothstep(-edge, edge, ring);

        vec2 delta = pixelPos - center;
        float turn = mod(atan(delta.y, delta.x) + 1.5707963, 6.2831853) / 6.2831853;
        float progress = clamp(vShape.w, 0.0, 1.0);

        if (progress >= 0.999) {
            alpha = ringAlpha;
        } else {
            float aa = max(fwidth(turn), 0.0001);
            float start = smoothstep(0.0, aa, turn);
            float end = 1.0 - smoothstep(progress - aa, progress, turn);
            alpha = ringAlpha * start * end;
        }
    } else if (vShape.z < 4.5) {
        float edgeX = max(fwidth(vUV.x), 0.0001);
        float edgeY = max(fwidth(vUV.y), 0.0001);
        float dpx = min(min(vUV.x, 1.0 - vUV.x) / edgeX,
            min(vUV.y, 1.0 - vUV.y) / edgeY);
        alpha = smoothstep(0.0, 0.6, dpx);
    } else if (vShape.z < 6.5 && vShape.z > 5.5) {
        float edge = max(fwidth(dist), 0.5);
        float circleEdge = 1.0 - smoothstep(vShape.x - edge, vShape.x + edge, dist);
        vec2 delta = pixelPos - center;
        float angle = atan(delta.y, delta.x);
        float span = vShape.w - vShape.y;
        float rel = mod(angle - vShape.y, 6.2831853);
        float angular = 1.0;

        if (span < 6.2831853) {
            float aa = max(fwidth(rel), 0.0001);
            float startEdge = smoothstep(0.0, aa, rel);
            float endEdge = 1.0 - smoothstep(span - aa, span, rel);
            angular = startEdge * endEdge;
        }

        alpha = circleEdge * angular;
    } else {
        float pad = vShape.y * 0.5 + 2.0;
        vec2 halfSize = max(vSize * 0.5 - vec2(pad), vec2(0.0001));
        vec2 point = pixelPos - center;
        float radius = clamp(vShape.x, 0.0, min(halfSize.x, halfSize.y));
        vec2 corner = abs(point) - halfSize + vec2(radius);
        float sd = min(max(corner.x, corner.y), 0.0)
            + length(max(corner, vec2(0.0))) - radius;
        float band = abs(sd) - vShape.y * 0.5;
        float edge = max(fwidth(sd), 0.5);
        alpha = 1.0 - smoothstep(-edge, edge, band);
    }

    if (alpha <= 0.0) {
        discard;
    }

    fragColor = vec4(vColor.rgb, vColor.a * alpha);
}
