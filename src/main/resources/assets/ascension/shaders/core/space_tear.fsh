#version 150

layout(std140) uniform SpaceTear {
    mat4 InverseView;
    mat4 InverseProjection;
    vec4 CameraAndDepthMode;
    vec4 CenterAndRadius;
    vec4 RightAndTime;
    vec4 UpAndSeed;
    // x = rip progress (0 closed, 1 fully open; runs backwards while closing),
    // y = unused, z = overall fade, w = portal clock
    vec4 Phases;
};

uniform sampler2D WorldDepth;
uniform sampler2D EndSky;
uniform sampler2D EndPortal;

in vec2 screenUv;

out vec4 fragColor;

// Half-height and maximum half-width of the tear, in rift radii. With a rift radius of 1.7 blocks the tear is 4 blocks tall.
// Width: 0.32 radii * 1.7 * 2 = ~1.09 blocks at the base, plus the lip bulge in tearEdge() = roughly 1 block + a couple of pixels.
const float TEAR_HEIGHT = 1.18;
const float TEAR_WIDTH = 0.32;
// Fullness of the blade: 1.0 = thin lens, lower = fatter body that keeps ~1 block of width over most of its length.
const float TEAR_PROFILE = 0.6;
// How visible the smoke that seeps out of the tear is.
const float SMOKE_STRENGTH = 1.0;

// Ground fog that pours out of the tear and rolls across the floor.
const float FLOOR_OFFSET = 0.85;   // floor is this many radii below the tear centre (matches SpaceTearService.spawnAhead)
const float FOG_REACH = 2.4;       // how far the fog spreads, in radii (~4 blocks)
const float FOG_HEIGHT = 2.1;      // top of the fog volume above the floor, in radii (covers the whole opening)
const float FOG_STRENGTH = 1.0;
const float FOG_POUR_SPEED = 0.32; // radii per second the smoke travels outward
const int FOG_STEPS = 12;

// Light the tear throws onto the world around it.
const float LIGHT_STRENGTH = 0.42;  // how strongly nearby surfaces are tinted
const float LIGHT_RANGE = 3.4;      // radii (~5.8 blocks)
const vec3 LIGHT_COLOR = vec3(0.38, 1.0, 0.78);
const vec3 LIGHT_VIOLET = vec3(0.6, 0.3, 1.0);

const vec3 RIM_HOT = vec3(0.85, 1.0, 0.55);
const vec3 RIM_GREEN = vec3(0.2, 1.0, 0.6);
const vec3 SMOKE_PURPLE = vec3(0.2, 0.1, 0.3);
const vec3 SMOKE_TEAL = vec3(0.1, 0.36, 0.34);

vec3 reconstructWorldPosition(float depth) {
    float ndcDepth = mix(depth * 2.0 - 1.0, depth, CameraAndDepthMode.w);
    vec4 viewPosition = InverseProjection * vec4(screenUv * 2.0 - 1.0, ndcDepth, 1.0);
    vec3 cameraOffset = viewPosition.xyz / max(abs(viewPosition.w), 0.00001);
    return CameraAndDepthMode.xyz + (InverseView * vec4(cameraOffset, 0.0)).xyz;
}

vec3 worldRayDirection() {
    vec4 viewPosition = InverseProjection * vec4(screenUv * 2.0 - 1.0, 1.0, 1.0);
    vec3 viewDirection = normalize(viewPosition.xyz / max(abs(viewPosition.w), 0.00001));
    return normalize((InverseView * vec4(viewDirection, 0.0)).xyz);
}

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

vec2 hash22(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.xx + p3.yz) * p3.zy);
}

float valueNoise2(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1.0, 0.0)), u.x),
               mix(hash12(i + vec2(0.0, 1.0)), hash12(i + vec2(1.0, 1.0)), u.x), u.y);
}

float fbm2(vec2 p) {
    float value = 0.0;
    float amplitude = 0.5;
    for (int i = 0; i < 4; i++) {
        value += valueNoise2(p) * amplitude;
        p = p * 2.03 + vec2(17.1, 9.3);
        amplitude *= 0.5;
    }
    return value;
}

float fbm2Lite(vec2 p) {
    float value = 0.0;
    float amplitude = 0.5;
    for (int i = 0; i < 3; i++) {
        value += valueNoise2(p) * amplitude;
        p = p * 2.03 + vec2(17.1, 9.3);
        amplitude *= 0.5;
    }
    return value;
}

vec4 over(vec4 base, vec3 color, float alpha) {
    alpha = clamp(alpha, 0.0, 1.0);
    float a = alpha + base.a * (1.0 - alpha);
    vec3 c = (color * alpha + base.rgb * base.a * (1.0 - alpha)) / max(a, 0.0001);
    return vec4(c, a);
}

float easeInOutCubic(float x) {
    return x < 0.5 ? 4.0 * x * x * x : 1.0 - pow(-2.0 * x + 2.0, 3.0) * 0.5;
}

// ---- Tear geometry: a tall blade with pointed ends. The shape is fixed: same for every tear, never animated. ----

// A very slight kink in the centre line.
float centerPath(float y) {
    return (fbm2(vec2(y * 1.8 + 2.3, 3.7)) - 0.5) * 0.1;
}

// Half-width of the lip at height y on one side (side is 0 or 1): gentle waves with a few small jags.
float tearEdge(float y, float side, float height, float halfWidth) {
    float t = clamp(abs(y) / max(height, 0.0001), 0.0, 1.0);
    float profile = pow(1.0 - t, TEAR_PROFILE);
    float width = halfWidth * profile;
    float wavy = (fbm2(vec2(y * 4.0 + 7.3, side * 19.0)) - 0.5) * 0.7
               + (valueNoise2(vec2(y * 17.0, side * 7.0 + 3.1)) - 0.5) * 0.3;
    // Biased slightly outward so the opening never pinches below one block in the middle.
    float bulge = 0.06 + wavy * 0.35;
    return max(width + bulge * halfWidth * smoothstep(0.0, 0.3, profile), width * 0.15);
}

// Approximate distance (plane units) to the lip. Negative inside.
float tearDistance(vec2 p, float height, float halfWidth) {
    float t = abs(p.y) / max(height, 0.0001);
    if (t >= 1.0) {
        return length(vec2(p.x, abs(p.y) - height)) + 0.0001;
    }
    float side = p.x >= 0.0 ? 1.0 : 0.0;
    float d = abs(p.x) - tearEdge(p.y, side, height, halfWidth);
    float slope = TEAR_PROFILE * halfWidth / max(height, 0.0001) * pow(max(1.0 - t, 0.12), -0.15);
    return d / sqrt(1.0 + slope * slope * 4.0);
}

// Cheap smooth version of the same blade, for the smoke.
float lensDistance(vec2 p, float height, float halfWidth) {
    float t = abs(p.y) / max(height, 0.0001);
    if (t >= 1.0) {
        return length(vec2(p.x, abs(p.y) - height));
    }
    return max(abs(p.x) - halfWidth * pow(1.0 - t, TEAR_PROFILE), 0.0);
}

// ---- Space behind the tear ----

vec2 deepLocal(vec3 ray, float denom, float depthFactor) {
    vec3 center = CenterAndRadius.xyz;
    vec3 normal = normalize(cross(RightAndTime.xyz, UpAndSeed.xyz));
    float radius = max(CenterAndRadius.w, 0.1);
    vec3 deepCenter = center + normal * depthFactor * radius * sign(denom);
    float distanceToPlane = dot(deepCenter - CameraAndDepthMode.xyz, normal) / denom;
    vec3 point = CameraAndDepthMode.xyz + ray * distanceToPlane;
    return vec2(dot(point - center, RightAndTime.xyz), dot(point - center, UpAndSeed.xyz)) / radius;
}

vec3 starLayer(vec2 uv, float scale, float seed, float time, float brightness) {
    vec2 g = uv * scale;
    vec2 cell = floor(g);
    vec2 f = fract(g) - 0.5;
    float h = hash12(cell + seed);
    if (h < 0.8) {
        return vec3(0.0);
    }
    vec2 jitter = (hash22(cell + seed * 1.7) - 0.5) * 0.6;
    float dist = length(f - jitter);
    float size = mix(0.02, 0.08, hash12(cell * 1.3 + seed));
    float twinkle = 0.7 + 0.3 * sin(time * (1.5 + 3.0 * h) + h * 50.0);
    float star = smoothstep(size, 0.0, dist) * twinkle;
    vec3 tint = mix(vec3(0.7, 0.85, 1.0), vec3(1.0, 0.9, 0.85), hash12(cell + 9.1));
    return tint * star * brightness;
}

// Deep purple and crimson space with cosmic-web filaments and stars. Every layer drifts at its own speed (parallax)
// and the clouds are domain-warped over time, so the void is always slowly churning.
vec3 tearInterior(vec3 ray, float denom, float time, float seed) {
    vec2 nearUv = deepLocal(ray, denom, 1.2) + vec2(sin(time * 0.23) * 0.07, time * 0.24);
    vec2 midUv = deepLocal(ray, denom, 2.6) + vec2(cos(time * 0.17) * 0.06, time * 0.12);
    vec2 farUv = deepLocal(ray, denom, 5.0) + vec2(sin(time * 0.11) * 0.05, time * 0.05);

    // Slowly evolving warp field that makes clouds and filaments writhe.
    vec2 warpMid = vec2(fbm2(midUv * 0.9 + vec2(time * 0.07, 3.0)),
                        fbm2(midUv * 0.9 + vec2(8.0, -time * 0.06))) - 0.5;
    vec2 warpFar = vec2(fbm2(farUv * 0.8 + vec2(-time * 0.04, 5.5)),
                        fbm2(farUv * 0.8 + vec2(2.2, time * 0.05))) - 0.5;
    float breathe = 0.88 + 0.12 * sin(time * 0.9 + seed);

    vec3 color = vec3(0.035, 0.012, 0.07);
    float cloud = fbm2(midUv * 1.5 + 4.2 + warpMid * 1.8);
    color += vec3(0.30, 0.05, 0.16) * cloud * cloud * 1.5 * breathe;
    color += vec3(0.16, 0.05, 0.34) * pow(fbm2(farUv * 2.0 + 11.7 + warpFar * 1.6), 2.0) * 1.2;

    float web = 1.0 - abs(2.0 * fbm2(midUv * 2.2 + vec2(3.1, 8.4) + warpMid * 2.4) - 1.0);
    color += vec3(0.85, 0.45, 0.75) * pow(web, 14.0) * 0.28 * breathe;
    float webNear = 1.0 - abs(2.0 * fbm2(nearUv * 1.6 + vec2(9.2, 1.1) + warpMid * 1.6) - 1.0);
    color += vec3(0.55, 0.35, 0.9) * pow(webNear, 16.0) * 0.22;

    color += texture(EndSky, farUv * 0.25 + 0.5 + warpFar * 0.05).rgb * 0.18;
    color += texture(EndPortal, midUv * 0.3 + 0.5 + warpMid * 0.05).rgb * 0.08;

    color += starLayer(nearUv, 9.0, seed, time, 1.4);
    color += starLayer(midUv, 16.0, seed + 3.0, time, 1.0);
    color += starLayer(farUv, 30.0, seed + 7.0, time, 0.7);
    return color;
}

// ---- Ground fog: smoke that has poured out of the tear, rolling outward across the floor on both sides ----
// Ray-marched through a low slab around the tear's base. nearFog is in front of the tear plane (seen from the camera),
// farFog behind it, both as straight (non-premultiplied) colour + alpha.
void groundFog(vec3 ray, float sceneDistance, float time, float seed, float emit, float camSide,
               out vec4 nearFog, out vec4 farFog) {
    nearFog = vec4(0.0);
    farFog = vec4(0.0);
    if (emit < 0.001) {
        return;
    }
    vec3 camera = CameraAndDepthMode.xyz;
    vec3 center = CenterAndRadius.xyz;
    float radius = max(CenterAndRadius.w, 0.1);
    vec3 right = RightAndTime.xyz;
    vec3 normal = normalize(cross(right, UpAndSeed.xyz));

    vec3 base = center - vec3(0.0, FLOOR_OFFSET * radius, 0.0);
    float reach = FOG_REACH * radius;

    // Clip the ray to a sphere around the tear base...
    vec3 oc = camera - base;
    float b = dot(oc, ray);
    float disc = b * b - (dot(oc, oc) - reach * reach);
    if (disc <= 0.0) {
        return;
    }
    float sq = sqrt(disc);
    float t0 = max(-b - sq, 0.0);
    float t1 = min(-b + sq, sceneDistance);

    // ...and to the low slab just above the floor.
    float yLo = base.y;
    float yHi = base.y + FOG_HEIGHT * radius;
    if (abs(ray.y) < 0.0001) {
        if (camera.y < yLo || camera.y > yHi) {
            return;
        }
    } else {
        float ta = (yLo - camera.y) / ray.y;
        float tb = (yHi - camera.y) / ray.y;
        t0 = max(t0, min(ta, tb));
        t1 = min(t1, max(ta, tb));
    }
    if (t1 <= t0) {
        return;
    }

    float dt = (t1 - t0) / float(FOG_STEPS);
    float jitter = hash12(gl_FragCoord.xy);
    vec4 nearAcc = vec4(0.0);
    vec4 farAcc = vec4(0.0);

    for (int i = 0; i < FOG_STEPS; i++) {
        float t = t0 + (float(i) + jitter) * dt;
        vec3 rel = (camera + ray * t - base) / radius;
        float h = rel.y;
        float along = dot(rel, right);
        float sd = dot(rel, normal);
        float r = abs(sd);
        float dr = length(vec2(along, sd));
        float side = sd >= 0.0 ? 1.0 : 0.0;

        // Fans out from the mouth, fades with distance, hugs the floor more the further it travels.
        float lateralW = 0.30 + 0.85 * r;
        float lat = exp(-(along * along) / (lateralW * lateralW));
        float reachFade = 1.0 - smoothstep(FOG_REACH * 0.45, FOG_REACH, dr);
        float hScale = mix(0.85, 0.10, smoothstep(0.0, 1.6, dr));
        float heightD = exp(-max(h, 0.0) / hScale) * (1.0 - smoothstep(1.7, 2.1, h));

        // Noise travels outward over time, so the smoke visibly pours away from the tear in rolling puffs.
        float warp = fbm2Lite(vec2(r * 1.2 - time * FOG_POUR_SPEED * 0.5 + seed, along * 1.3 + side * 4.1));
        float n = fbm2Lite(vec2(r * 2.0 - time * FOG_POUR_SPEED, along * 2.2 + h * 1.6 + time * 0.45 + side * 7.7)
                           + warp * 1.4 + vec2(seed * 0.37, 1.9));
        float puff = 0.75 + 0.25 * sin(r * 5.0 - time * 1.4 + warp * 3.0);
        float density = smoothstep(0.3, 0.75, n) * puff * lat * reachFade * heightD * emit * FOG_STRENGTH;

        float a = clamp(1.0 - exp(-density * dt * 2.6), 0.0, 0.5);
        float glow = exp(-dr * 1.4);
        vec3 col = mix(SMOKE_PURPLE, SMOKE_TEAL, warp) * (1.4 + 2.2 * glow) + LIGHT_COLOR * glow * 0.55;

        if (sd * camSide > 0.0) {
            nearAcc.rgb += (1.0 - nearAcc.a) * a * col;
            nearAcc.a += (1.0 - nearAcc.a) * a;
        } else {
            farAcc.rgb += (1.0 - farAcc.a) * a * col;
            farAcc.a += (1.0 - farAcc.a) * a;
        }
    }
    nearFog = vec4(nearAcc.rgb / max(nearAcc.a, 0.0001), nearAcc.a);
    farFog = vec4(farAcc.rgb / max(farAcc.a, 0.0001), farAcc.a);
}

// Light cast onto world surfaces by the tear: falls off with distance from the slit, faces toward it, and flickers.
// Returned as straight colour + alpha, to be composited underneath everything else.
vec4 sceneLight(vec3 scenePos, vec3 sceneNormal, float time, float seed, float emit, float fullHeight) {
    if (emit < 0.001) {
        return vec4(0.0);
    }
    vec3 center = CenterAndRadius.xyz;
    float radius = max(CenterAndRadius.w, 0.1);
    vec3 up = UpAndSeed.xyz;

    // Closest point on the vertical slit, so the whole length of the tear lights its surroundings.
    vec3 a = center - up * fullHeight * radius * 0.7;
    vec3 ab = up * fullHeight * radius * 1.4;
    float k = clamp(dot(scenePos - a, ab) / max(dot(ab, ab), 0.0001), 0.0, 1.0);
    vec3 source = a + ab * k;

    float d = distance(scenePos, source) / radius;
    float lit = 1.0 - smoothstep(0.15, LIGHT_RANGE, d);
    lit *= lit;
    float facing = clamp(dot(sceneNormal, normalize(source - scenePos)), 0.0, 1.0);
    lit *= 0.5 + 0.5 * facing;

    float flicker = 0.9 + 0.1 * sin(time * 2.1 + seed) + 0.05 * sin(time * 5.3 + seed * 2.0);
    vec3 color = mix(LIGHT_COLOR, LIGHT_VIOLET, 0.3 + 0.2 * sin(time * 0.7 + d * 2.0));
    return vec4(color * 1.1, clamp(lit * LIGHT_STRENGTH * emit * flicker, 0.0, 0.6));
}

void main() {
    vec3 camera = CameraAndDepthMode.xyz;
    vec3 ray = worldRayDirection();
    vec3 center = CenterAndRadius.xyz;
    float radius = max(CenterAndRadius.w, 0.1);
    vec3 right = RightAndTime.xyz;
    vec3 up = UpAndSeed.xyz;
    vec3 normal = normalize(cross(right, up));
    float time = RightAndTime.w;
    float seed = UpAndSeed.w;
    float rip = Phases.x;
    float fade = Phases.z;

    float depth = texture(WorldDepth, screenUv).r;
    float sceneDistance = depth < 1.0 ? distance(reconstructWorldPosition(depth), camera) : 1.0e6;
    // Surface normal from screen-space derivatives (computed here so it is in uniform control flow).
    vec3 scenePos = camera + ray * min(sceneDistance, 4096.0);
    vec3 sceneNormal = normalize(cross(dFdx(scenePos), dFdy(scenePos)) + vec3(0.0, 1.0e-6, 0.0));
    if (dot(sceneNormal, ray) > 0.0) {
        sceneNormal = -sceneNormal;
    }

    // Opening: a small crack grows until it is the full height, then the lips slowly part. Closing plays it backwards.
    float ripLength = rip > 0.0 ? mix(0.04, 1.0, easeInOutCubic(clamp(rip / 0.3, 0.0, 1.0))) : 0.0;
    float ripWidth = easeInOutCubic(clamp((rip - 0.3) / 0.7, 0.0, 1.0));
    float fullHeight = TEAR_HEIGHT * ripLength;
    float halfWidth = TEAR_WIDTH * ripWidth;
    bool tearActive = ripWidth > 0.01 && halfWidth > 0.002;

    // ---- the tear itself, on the rift plane ----
    vec4 tearLayer = vec4(0.0);
    float denom = dot(ray, normal);
    float hitDistance = abs(denom) > 0.0001 ? dot(center - camera, normal) / denom : -1.0;
    bool planeValid = hitDistance > 0.0 && hitDistance <= sceneDistance;
    if (planeValid) {
        vec3 hitPoint = camera + ray * hitDistance;
        vec2 local = vec2(dot(hitPoint - center, right), dot(hitPoint - center, up)) / radius;
        planeValid = abs(local.x) <= 1.6 && abs(local.y) <= 1.9;

        if (planeValid) {
            vec2 pc = vec2(local.x - centerPath(local.y), local.y);
            float d = tearActive ? tearDistance(pc, fullHeight, halfWidth) : 1.0;
            float aa = 0.006;
            float holeMask = tearActive ? 1.0 - smoothstep(-aa, aa, d) : 0.0;
            float dOut = max(d, 0.0);
            float activeMask = tearActive ? 1.0 : 0.0;

            // Soft pale haze, then a thin hot rim along the lip.
            float flare = min(1.0 + 2.2 * (1.0 - rip) * (1.0 - rip), 1.6);
            float halo = (1.0 - holeMask) * activeMask * exp(-dOut * 14.0);
            tearLayer = over(tearLayer, mix(RIM_GREEN, vec3(0.8, 1.0, 0.85), 0.35), halo * 0.3 * flare);
            float core = (1.0 - holeMask) * activeMask * exp(-dOut * 85.0);
            tearLayer = over(tearLayer, mix(RIM_GREEN, RIM_HOT, core), core * 0.95);

            // The void.
            if (holeMask > 0.001) {
                vec3 interior = tearInterior(ray, denom, time, seed);
                interior += vec3(0.5, 0.2, 0.5) * exp(min(d, 0.0) * 40.0) * 0.25;
                interior += RIM_GREEN * exp(min(d, 0.0) * 90.0) * 0.35;
                tearLayer = over(tearLayer, interior, holeMask);
            }

            // Hairline crack with a spark at each tip while it is still only a crack.
            float crackT = abs(local.y) / max(fullHeight, 0.0001);
            float crackMask = (1.0 - smoothstep(0.92, 1.0, crackT)) * step(0.001, fullHeight);
            float crackFade = 1.0 - smoothstep(0.0, 0.35, ripWidth);
            float crackLine = (exp(-abs(pc.x) * 110.0) + exp(-abs(pc.x) * 22.0) * 0.18) * crackMask * crackFade;
            tearLayer = over(tearLayer, mix(RIM_GREEN, vec3(0.9, 1.0, 0.9), 0.6), crackLine);
            float tipY = local.y > 0.0 ? fullHeight : -fullHeight;
            float tipSpark = exp(-length(vec2(pc.x, local.y - tipY)) * 38.0)
                           * (1.0 - smoothstep(0.25, 0.45, rip)) * step(0.001, rip);
            tearLayer = over(tearLayer, vec3(0.9, 1.0, 0.9), tipSpark);
        }
    }

    // ---- composite back to front: smoke sheets on both sides of the tear plane ----
    float emit = smoothstep(0.1, 0.7, ripWidth);
    float camSide = dot(camera - center, normal);
    vec4 nearFog;
    vec4 farFog;
    groundFog(ray, sceneDistance, time, seed, emit, camSide, nearFog, farFog);

    // Back to front: fog behind the tear plane, the tear itself, fog in front of it.
    vec4 result = vec4(0.0);
    if (depth < 1.0) {
        vec4 light = sceneLight(scenePos, sceneNormal, time, seed, emit, fullHeight);
        result = over(result, light.rgb, light.a);
    }
    result = over(result, farFog.rgb, farFog.a);
    result = over(result, tearLayer.rgb, tearLayer.a);
    result = over(result, nearFog.rgb, nearFog.a);

    result.a *= fade;
    fragColor = result;
}
