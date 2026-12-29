#version 150

// a pack cut out of the night: stars stand still behind it, others fall into the black hole in its window
uniform float Clock;

in vec2 at;
in float front;

out vec4 fragColor;

float rnd(vec2 p) { return fract(sin(dot(mod(p, 512.0), vec2(127.1, 311.7))) * 43758.5453); }
float soft(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f); return mix(mix(rnd(i), rnd(i + vec2(1, 0)), f.x), mix(rnd(i + vec2(0, 1)), rnd(i + vec2(1, 1)), f.x), f.y); }
vec3 rain(float h) { return clamp(abs(fract(h + vec3(0.0, 0.667, 0.333)) * 6.0 - 3.0) - 1.0, 0.0, 1.0); }

void main() {
    float r = length(at) + 0.001, a = atan(at.y, at.x);
    vec3 c = vec3(0.012, 0.012, 0.045);
    float mist = soft(at * 0.32 + 3.0) * soft(at * 0.75 + vec2(9.0, Clock * 0.03));
    c += vec3(0.13, 0.07, 0.27) * mist * 1.1;
    // far stars, on the screen
    for (int k = 0; k < 2; k++) {
        float size = k == 0 ? 9.0 : 21.0; vec2 g = gl_FragCoord.xy / size, i = floor(g); float h = rnd(i + float(k) * 71.0);
        if (h > 0.62) { vec2 d = (fract(g) - 0.2 - 0.6 * vec2(rnd(i + 5.0), rnd(i + 11.0))) * size; float glow = 0.55 + 0.45 * sin(Clock * (1.0 + 2.0 * h) + h * 60.0); float s = k == 0 ? step(max(abs(d.x), abs(d.y)), 0.8) * 0.75 : max(step(max(abs(d.x), abs(d.y)), 1.2), step(min(abs(d.x), abs(d.y)), 0.6) * step(max(abs(d.x), abs(d.y)), 3.2) * 0.55); c += vec3(0.86, 0.9, 1.0) * s * glow; }
    }
    // near stars, in rings that run inward and wind up as they go
    float turn = a + 1.5 * log(9.0 / (r + 0.6));
    for (int k = 0; k < 2; k++) {
        float rays = 13.0 + 8.0 * float(k), u = fract(turn / 6.28318 + float(k) * 0.37) * rays, way = pow(r / 11.0, 1.5) * 3.0 + Clock * (0.55 + 0.2 * float(k));
        vec2 i = vec2(floor(u), 0.0); float lane = rnd(i + float(k) * 31.0); way += lane * 7.0; float n = floor(way), f = fract(way);
        float there = step(0.45, rnd(vec2(i.x + 3.0, n + float(k) * 17.0))); float side = abs(fract(u) - 0.5) / rays * 6.28318 * r;
        float near = clamp(1.0 - r / 11.0, 0.0, 1.0), tail = smoothstep(0.0, 0.02, f) * exp(-f * mix(16.0, 5.0, near));
        c += mix(vec3(0.9, 0.93, 1.0), rain(a / 6.28318 + 0.1), 0.25 + 0.6 * near) * there * tail * smoothstep(0.24, 0.06, side) * front * 1.25;
    }
    c += rain(a / 6.28318 + Clock * 0.05) * exp(-r * 0.75) * 0.35 * front;
    fragColor = vec4(c, 1.0);
}
