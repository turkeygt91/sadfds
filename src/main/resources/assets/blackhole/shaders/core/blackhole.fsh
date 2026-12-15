#version 150

/*
 * SpaceEngine-inspired black-hole shading prototype.
 * This is a shader source prototype, not yet connected to the mod's
 * Minecraft render pipeline. It expects a screen-aligned quad and the
 * uniforms listed below.
 */
in vec2 texCoord;
out vec4 fragColor;

uniform float Time;
uniform vec2 Resolution;
uniform vec3 CameraPos;
uniform mat3 CameraBasis;
uniform float BlackHoleMass;
uniform float DiskInnerRadius;
uniform float DiskOuterRadius;
uniform float DiskThickness;
uniform float DiskBrightness;
uniform float Turbulence;
uniform float LensStrength;

const float PI = 3.14159265359;
const int RAY_STEPS = 140;
const int DISK_STEPS = 90;

float hash31(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

float noise3(vec3 x) {
    vec3 i = floor(x);
    vec3 f = fract(x);
    f = f*f*(3.0 - 2.0*f);

    float n000 = hash31(i + vec3(0,0,0));
    float n100 = hash31(i + vec3(1,0,0));
    float n010 = hash31(i + vec3(0,1,0));
    float n110 = hash31(i + vec3(1,1,0));
    float n001 = hash31(i + vec3(0,0,1));
    float n101 = hash31(i + vec3(1,0,1));
    float n011 = hash31(i + vec3(0,1,1));
    float n111 = hash31(i + vec3(1,1,1));

    float x00 = mix(n000, n100, f.x);
    float x10 = mix(n010, n110, f.x);
    float x01 = mix(n001, n101, f.x);
    float x11 = mix(n011, n111, f.x);
    return mix(mix(x00, x10, f.y), mix(x01, x11, f.y), f.z);
}

float fbm(vec3 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 5; i++) {
        v += noise3(p) * a;
        p *= 2.03;
        a *= 0.5;
    }
    return v;
}

vec3 temperatureColor(float t) {
    // Hot inner disk: white/yellow; cooler outer disk: orange/red.
    vec3 redOrange = vec3(1.0, 0.12, 0.018);
    vec3 orange = vec3(1.0, 0.39, 0.055);
    vec3 yellow = vec3(1.0, 0.82, 0.38);
    vec3 whiteHot = vec3(1.0, 0.97, 0.84);
    vec3 c = mix(redOrange, orange, smoothstep(0.0, 0.42, t));
    c = mix(c, yellow, smoothstep(0.36, 0.76, t));
    c = mix(c, whiteHot, smoothstep(0.72, 1.0, t));
    return c;
}

vec3 diskEmission(vec3 p, vec3 rayDir) {
    float radius = length(p.xz);
    if (radius < DiskInnerRadius || radius > DiskOuterRadius) return vec3(0.0);

    float radial = (radius - DiskInnerRadius) /
                   max(0.001, DiskOuterRadius - DiskInnerRadius);

    float heightFalloff = exp(-abs(p.y) / max(0.001, DiskThickness));
    float angle = atan(p.z, p.x);

    // Differential rotation: inner material orbits faster than outer material.
    float orbitalSpeed = sqrt(max(0.0, BlackHoleMass / max(radius, 0.01)));
    float phase = angle - Time * (0.35 + orbitalSpeed * 0.8);

    vec3 turbulencePos = vec3(
        cos(phase) * radius * 2.0,
        p.y * 7.0,
        sin(phase) * radius * 2.0
    );

    float broad = fbm(turbulencePos * 1.8 + vec3(0.0, Time * 0.08, 0.0));
    float fineDust = noise3(turbulencePos * 12.0 + Time * 0.3);
    float clumps = smoothstep(0.42, 0.82, broad * 0.72 + fineDust * 0.28);

    // Patchy filaments, not uniform concentric bands.
    float filament = 0.55 + 0.45 * sin(phase * 13.0 + broad * 8.0);
    float structure = mix(0.35, 1.35, clumps) * filament;
    float innerGlow = pow(1.0 - radial, 1.7);
    float outerFade = 1.0 - smoothstep(0.82, 1.0, radial);
    float density = heightFalloff * structure * innerGlow * outerFade;

    // Approximate relativistic Doppler beaming: approaching side is brighter.
    vec3 tangent = normalize(vec3(-p.z, 0.0, p.x));
    float beta = clamp(0.42 * orbitalSpeed, 0.0, 0.72);
    float doppler = 1.0 / max(0.18, 1.0 - beta * dot(tangent, -rayDir));
    float beaming = pow(clamp(doppler, 0.35, 2.8), 2.4);

    vec3 color = temperatureColor(1.0 - radial);
    float grain = mix(0.72, 1.25, fineDust);
    return color * density * beaming * grain * DiskBrightness;
}

void main() {
    vec2 screen = (texCoord * 2.0 - 1.0);
    screen.x *= Resolution.x / max(1.0, Resolution.y);

    vec3 rayOrigin = CameraPos;
    vec3 rayDir = normalize(CameraBasis * vec3(screen, 1.55));

    vec3 pos = rayOrigin;
    vec3 accumulated = vec3(0.0);
    float transmittance = 1.0;
    float horizonHit = 0.0;

    // Approximate curved light path around a Schwarzschild-like mass.
    // This is a visual approximation, not a physically exact GR integrator.
    float stepSize = 0.075;
    for (int i = 0; i < RAY_STEPS; i++) {
        float r = length(pos);
        if (r < 0.42 * BlackHoleMass) {
            horizonHit = 1.0;
            break;
        }

        vec3 radialDir = -pos / max(r, 0.001);
        float bend = LensStrength * BlackHoleMass /
                     max(0.03, r * r);
        rayDir = normalize(rayDir + radialDir * bend * stepSize);

        vec3 nextPos = pos + rayDir * stepSize;

        // Integrate emissive accretion disk along the bent ray.
        vec3 midpoint = (pos + nextPos) * 0.5;
        vec3 emission = diskEmission(midpoint, rayDir);
        accumulated += emission * transmittance * stepSize * 0.72;

        // Dense inner photon region produces a narrow luminous ring.
        float photonRadius = length(midpoint) - 1.55 * BlackHoleMass;
        float photonBand = exp(-photonRadius * photonRadius /
                               max(0.002, 0.018 * BlackHoleMass * BlackHoleMass));
        float photonGlow = photonBand * (0.18 + 0.12 * fbm(midpoint * 5.0));
        accumulated += vec3(1.0, 0.76, 0.43) * photonGlow * stepSize * 1.8;

        pos = nextPos;
        if (r > 80.0 || transmittance < 0.01) break;
    }

    // A very dark, soft-edged event-horizon silhouette.
    float horizon = 1.0 - smoothstep(0.40, 0.47, length(screen));
    vec3 result = accumulated;
    if (horizonHit > 0.5 || horizon > 0.98) {
        result = vec3(0.001, 0.0015, 0.003);
    }

    // Subtle halo from strongly bent light near the photon region.
    float halo = exp(-pow((length(screen) - 0.43) * 18.0, 2.0));
    result += vec3(1.0, 0.48, 0.16) * halo * 0.12;

    float alpha = clamp(max(max(result.r, result.g), result.b), 0.0, 1.0);
    fragColor = vec4(result, alpha);
}
