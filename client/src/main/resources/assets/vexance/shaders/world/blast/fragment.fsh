#version 330

uniform sampler2D DepthSampler;
uniform sampler2D NoiseSampler;

layout(std140) uniform BlastVolume {
    vec4 Target;
    mat4 CleanProj;
    mat4 InvView;
    vec4 Camera;
    vec4 Center;
    vec4 Params;
    vec4 Shape;
    vec4 Fire;
    vec4 Smoke;
    vec4 Ground;
};

in vec2 texCoord;
flat in mat4 invProj;

out vec4 fragColor;

const mat3 ROT = mat3(0.00, 0.80, 0.60, -0.80, 0.36, -0.48, -0.60, -0.48, 0.64);

float noise3(vec3 x) {
    vec3 p = floor(x);
    vec3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    vec2 uv0 = p.xy + vec2(37.0, 17.0) * p.z;
    vec4 s0 = textureLod(NoiseSampler, (uv0 + f.xy + 0.5) / 256.0, 0.0);
    vec4 s1 = textureLod(NoiseSampler, (uv0 + vec2(37.0, 17.0) + f.xy + 0.5) / 256.0, 0.0);
    return mix(s0.x, s1.x, f.z);
}

float fbm(vec3 s, int octaves) {
    float sum = 0.0;
    float amp = 0.5;
    float norm2 = 0.0;
    for (int i = 0; i < 5; i++) {
        if (i >= octaves) {
            break;
        }
        sum += amp * (noise3(s) - 0.5);
        norm2 += amp * amp;
        s = ROT * s * 2.03;
        amp *= 0.5;
    }
    return sum / max(0.0001, 0.17 * sqrt(norm2));
}

vec3 fireRamp(float x) {
    vec3 color = mix(vec3(0.42, 0.05, 0.01), vec3(1.0, 0.33, 0.03), smoothstep(0.0, 0.55, x));
    color = mix(color, vec3(1.0, 0.72, 0.28), smoothstep(0.5, 0.82, x));
    return mix(color, vec3(1.0, 0.97, 0.85), smoothstep(0.82, 1.0, x));
}

float ign(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy);
    vec2 ndc = (gl_FragCoord.xy / Target.xy) * 2.0 - 1.0;
    vec4 mid = invProj * vec4(ndc, 0.0, 1.0);
    vec3 dirView = normalize(mid.xyz / mid.w);
    vec3 dir = normalize(mat3(InvView) * dirView);

    float depth = texelFetch(DepthSampler, pixel, 0).r;
    float sceneDist = 1.0e6;
    if (depth < 1.0) {
        vec4 scene = invProj * vec4(ndc, depth * 2.0 - 1.0, 1.0);
        sceneDist = length(scene.xyz / scene.w);
    }

    vec3 camera = Camera.xyz;
    float age = Params.x;
    float life = Params.y;
    float opacity = Params.z;
    float turbulence = Params.w;
    float radius = Shape.x;
    float ageNorm = clamp(age / max(life, 0.001), 0.0, 1.0);
    float heat = clamp(1.0 - age / max(Shape.w, 0.001), 0.0, 1.0);

    vec3 origin = camera - Center.xyz;
    float b = dot(origin, dir);
    float c = dot(origin, origin) - radius * radius;
    float disc = b * b - c;
    if (disc <= 0.0) {
        discard;
    }
    float root = sqrt(disc);
    float t0 = max(-b - root, 0.0);
    float t1 = min(-b + root, sceneDist);
    if (t1 <= t0) {
        discard;
    }

    float drift = age * 0.75;
    float invRadius = 1.0 / radius;
    float stepLength = clamp((t1 - t0) / 56.0, 0.05, 0.22);
    int steps = int(clamp(ceil((t1 - t0) / stepLength), 12.0, 56.0));
    float dt = (t1 - t0) / float(steps);
    float jitter = fract(ign(gl_FragCoord.xy) + Target.w * 0.6180339);

    float transmission = 1.0;
    vec3 scatter = vec3(0.0);
    float ringRadius = Ground.y;

    for (int i = 0; i < 56; i++) {
        if (i >= steps) {
            break;
        }
        float t = t0 + (float(i) + jitter) * dt;
        vec3 point = camera + dir * t;
        vec3 q = (point - Center.xyz) * invRadius;
        q.y = q.y / Shape.y + Shape.z * ageNorm;

        float warp = fbm(q * 2.4 + vec3(0.0, -drift, drift * 0.45), 3);
        float fine = fbm(q * 5.1 + vec3(9.3, drift * 1.4, 3.7), 2);
        float shape = smoothstep(1.06, 0.08, length(q) + warp * turbulence * 0.62 + fine * 0.12);
        float density = shape * shape;

        float vertical = clamp(point.y - Ground.x, 0.0, 4.0);
        float horizon = length(point.xz - Center.xz);
        float band = exp(-pow((horizon - ringRadius) / max(Ground.z, 0.05), 2.0))
            * exp(-vertical * 1.9);
        float dust = band * (0.45 + 0.75 * noise3(vec3(point.xz * 2.2, point.y * 2.6 + drift)))
            * Ground.w;

        density += dust * 0.55;
        if (density < 0.004) {
            continue;
        }

        float core = clamp(1.0 - length(q), 0.0, 1.0);
        float flicker = 0.62 + 0.75 * (fine + 0.5);
        float fireHeat = heat * (0.28 + 0.82 * core) * flicker;
        vec3 fire = fireRamp(clamp(fireHeat, 0.0, 1.0)) * (Fire.w * (0.08 + 1.65 * fireHeat));
        vec3 smoke = Smoke.rgb * (0.22 + 0.9 * fireHeat) * Smoke.w;
        vec3 emission = fire + smoke + Smoke.rgb * dust * 0.85;

        float extinction = density * mix(3.4, 1.05, ageNorm) * opacity;
        float absorb = exp(-extinction * dt);
        scatter += transmission * emission * (1.0 - absorb);
        transmission *= absorb;
        if (transmission < 0.012) {
            break;
        }
    }

    if (transmission > 0.995) {
        discard;
    }

    scatter = min(scatter, vec3(7.0));
    float grain = (ign(gl_FragCoord.xy + vec2(11.0, 23.0)) - 0.5) / 255.0;
    fragColor = vec4(scatter + grain * 0.35, (1.0 - transmission) + grain * 0.35);
}
