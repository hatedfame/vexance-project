#version 330

uniform sampler2D DepthSampler;
uniform sampler2D NoiseSampler;

layout(std140) uniform Fog {
    vec4 FogColor;
    float FogEnvironmentalStart;
    float FogEnvironmentalEnd;
    float FogRenderDistanceStart;
    float FogRenderDistanceEnd;
    float FogSkyEnd;
    float FogCloudsEnd;
};

layout(std140) uniform FlowFog {
    vec4 Target;
    vec4 Frame;
    mat4 CleanProj;
    mat4 InvView;
    mat4 PrevView;
    vec4 CamDelta;
    vec4 Camera;
    vec4 LightDir;
    vec4 LightColor;
    vec4 Ambient;
    vec4 Glow;
    vec4 Tone1;
    vec4 Tone2;
    vec4 Shape;
    vec4 Drift;
    vec4 Swirl;
    vec4 March;
    vec4 WakeBound;
    vec4 Wake[8];
    vec4 WakeVel[8];
};

in vec2 texCoord;
flat in mat4 invProj;

out vec4 fragColor;

const mat3 ROT = mat3(0.00, 0.80, 0.60, -0.80, 0.36, -0.48, -0.60, -0.48, 0.64);

vec2 noise2(vec3 x) {
    vec3 p = floor(x);
    vec3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    vec2 uv = p.xy + vec2(37.0, 17.0) * p.z + f.xy;
    vec4 t = textureLod(NoiseSampler, (uv + 0.5) / 256.0, 0.0);
    return mix(t.ga, t.rb, f.z);
}

float ign(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

float hg(float mu, float g) {
    float g2 = g * g;
    return (1.0 - g2) / pow(max(1.0 + g2 - 2.0 * g * mu, 1.0e-4), 1.5);
}

vec3 wake(vec3 p, out float hole) {
    hole = 0.0;
    vec3 b = p - WakeBound.xyz;
    if (WakeBound.w <= 0.0 || dot(b, b) > WakeBound.w * WakeBound.w) {
        return p;
    }
    vec3 q = p;
    for (int i = 0; i < 8; i++) {
        vec4 w = Wake[i];
        if (w.w <= 0.0) {
            continue;
        }
        vec4 v = WakeVel[i];
        vec3 d = q - w.xyz;
        vec3 e = d * vec3(1.0, 0.55, 1.0);
        float k = w.w * exp(-dot(e, e) / (v.w * v.w));
        if (k < 0.002) {
            continue;
        }
        float spin = dot(vec2(-v.z, v.x), d.xz) / v.w;
        float a = k * spin * Swirl.y;
        float c = cos(a);
        float s = sin(a);
        d.xz = mat2(c, s, -s, c) * d.xz;
        q = w.xyz + d - v.xyz * (k * Swirl.z);
        hole = max(hole, k);
    }
    return q;
}

vec3 warped(vec3 p, float fine, out float tone) {
    float t = Drift.w;
    vec3 q = (p - Drift.xyz) * Shape.w;
    q.y *= 1.2;
    vec2 wa = noise2(q * 0.45 + vec3(0.0, t * 0.05, t * 0.03));
    vec2 wb = noise2(q * 0.45 + vec3(13.7, 5.3 - t * 0.04, 29.1 + t * 0.025));
    tone = wb.y;
    q += (vec3(wa.x, wb.x, wa.y) - 0.5) * (Swirl.x * 1.5);
    if (fine > 0.0) {
        vec2 wc = noise2(q * 1.7 + vec3(t * 0.09, -t * 0.16, -t * 0.07));
        q += vec3(wc.x - 0.5, (wc.y - 0.5) * 0.6, wc.y - wc.x) * (Swirl.x * 0.55 * fine);
    }
    return q;
}

float fbm(vec3 s, float octaves) {
    float t = Drift.w;
    float f = 0.0;
    float amp = 0.5;
    float norm2 = 0.0;
    for (int i = 0; i < 6; i++) {
        float w = clamp(octaves - float(i), 0.0, 1.0);
        if (w <= 0.0) {
            break;
        }
        float a = amp * w;
        float n = noise2(s + vec3(0.0, t * 0.06 * float(i), 0.0)).x;
        if (i > 0) {
            n = mix(n, 1.0 - abs(n * 2.0 - 1.0), 0.3);
        }
        f += a * (n - 0.5);
        norm2 += a * a;
        s = ROT * s * 2.07;
        amp *= 0.52;
    }
    return f / (0.17 * sqrt(norm2));
}

float cover(float tone) {
    return 0.35 + (0.5 - tone) * 0.9;
}

float profile(float y) {
    return exp(-max(y - Shape.y, 0.0) * Shape.z);
}

const float profileCutoff = 0.003;

float shoulder(float x) {
    const float k = 0.62;
    return x < k ? x : k + (1.0 - k) * (1.0 - exp(-(x - k) / (1.0 - k)));
}

void main() {
    ivec2 lp = ivec2(gl_FragCoord.xy);
    ivec2 fp = min(ivec2((vec2(lp) + 0.5) * Target.zw / Target.xy), ivec2(Target.zw) - 1);
    float depth = texelFetch(DepthSampler, fp, 0).r;
    vec2 ndc = (vec2(fp) + 0.5) / Target.zw * 2.0 - 1.0;
    vec4 mid = invProj * vec4(ndc, 0.0, 1.0);
    vec3 dirView = normalize(mid.xyz / mid.w);
    float sceneDist = 1.0e6;
    if (depth < 1.0) {
        vec4 v = invProj * vec4(ndc, depth * 2.0 - 1.0, 1.0);
        sceneDist = length(v.xyz / v.w);
    }
    vec3 dir = normalize(mat3(InvView) * dirView);
    float farEnd = min(sceneDist, Camera.w);
    float tEnd = min(farEnd, March.x);
    int steps = int(clamp(ceil(tEnd / 0.6), 6.0, March.y));
    float lod = 2.2 / March.x;
    float jitter = fract(ign(gl_FragCoord.xy) + Frame.x * 0.6180339);

    float mu = dot(dir, LightDir.xyz);
    float phase = mix(hg(mu, 0.4), hg(mu, -0.2), 0.4);
    
    vec3 natural = max(mix(FogColor.rgb, Ambient.rgb, Ambient.w), vec3(0.62, 0.68, 0.8) * CamDelta.w);
    float lum = dot(natural, vec3(0.2126, 0.7152, 0.0722));
    vec3 ambient = (mix(natural, vec3(lum), 0.35) * Glow.w + Glow.rgb) * Tone1.w;
    vec3 sun = LightColor.rgb * (LightDir.w * Glow.w * Tone1.w);
    bool lit = LightDir.w > 0.001;
    vec3 lightStep = LightDir.xyz * (1.6 * Shape.w) * vec3(1.0, 1.2, 1.0);
    float clubs = Swirl.w;

    float T = 1.0;
    vec3 S = vec3(0.0);
    float inv = 1.0 / float(steps);
    float prev = 0.0;
    float profileReach = log(1.0 / profileCutoff) / Shape.z;
    bool rayMissesLayer = dir.y < 0.0 && Camera.y - Shape.y >= profileReach - dir.y * tEnd;
    if (!rayMissesLayer) {
        for (int i = 0; i < 256; i++) {
            if (i >= steps) {
                break;
            }
            float x1 = float(i + 1) * inv;
            float t1 = tEnd * x1 * sqrt(x1);
            float xs = (float(i) + jitter) * inv;
            float ts = tEnd * xs * sqrt(xs);
            float dt = t1 - prev;
            prev = t1;
            vec3 wp = Camera.xyz + dir * ts;
            float hp = profile(wp.y);
            if (hp < profileCutoff) {
                if (dir.y >= 0.0) {
                    break;
                }
                continue;
            }
            float hole;
            vec3 p = wake(wp, hole);
            float ce = clubs * (1.0 - smoothstep(March.x * 0.6, March.x, ts));
            float dm = 0.0;
            float tone = 0.5;
            vec3 q = vec3(0.0);
            float oct = max(2.0, March.z - ts * lod);
            if (ce > 0.002) {
                q = warped(p, 1.0 - smoothstep(18.0, 36.0, ts), tone);
                float c = cover(tone);
                dm = smoothstep(c, c + 1.0, fbm(q, oct));
            }
            float sigma = Shape.x * hp * mix(1.0, 3.2 * dm + 0.02, ce) * (1.0 - 0.95 * hole);
            if (sigma < 1.0e-5) {
                continue;
            }
            float dl = 0.0;
            if (lit && ce * dm > 0.04) {
                float lc = cover(tone);
                dl = smoothstep(lc, lc + 1.0, fbm(q + lightStep, min(oct, March.w)));
            }
            float shadow = exp(-dl * ce * 2.2);
            vec3 albedo = mix(Tone1.rgb, Tone2.rgb, smoothstep(0.25, 0.75, tone));
            vec3 col = albedo * (ambient * (1.0 - 0.3 * dl * ce) + sun * (phase * shadow));
            float st = exp(-sigma * dt);
            S += T * col * (1.0 - st);
            T *= st;
            if (T < 0.01) {
                break;
            }
        }
    }
    if (farEnd > tEnd + 0.01 && T >= 0.01) {
        float a = max(tEnd, 0.5);
        float ratio = farEnd / a;
        vec3 col = mix(Tone1.rgb, Tone2.rgb, 0.5) * (ambient + sun * (phase * 0.6));
        for (int k = 0; k < 8; k++) {
            float t0 = a * pow(ratio, float(k) / 8.0);
            float t1 = a * pow(ratio, float(k + 1) / 8.0);
            vec3 wp = Camera.xyz + dir * sqrt(t0 * t1);
            float st = exp(-Shape.x * profile(wp.y) * (t1 - t0));
            S += T * col * (1.0 - st);
            T *= st;
        }
    }
    S = vec3(shoulder(S.r), shoulder(S.g), shoulder(S.b)) * Tone2.w;
    float n = (fract(ign(gl_FragCoord.xy + vec2(17.0, 31.0)) + Frame.x * 0.7548777) - 0.5) / 255.0;
    fragColor = vec4(S + n, (1.0 - T) * Tone2.w + n);
}
