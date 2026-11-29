#version 150

// Aberration's effect on the screen (arcanes_oublies): the light split into its colours, slices of the picture
// slipping sideways now and then, the colour drained out of the world with thin streaks of colour left in it, and a
// white radiance. Written by tools/aberration_assets.py.

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
in vec2 oneTexel;

uniform vec2 InSize;
uniform float Clock;
uniform float Aberrate;
uniform float Drain;
uniform float Radiance;

out vec4 fragColor;

float hash(float n) {
    return fract(sin(n) * 43758.5453);
}

void main() {
    vec2 uv = texCoord;
    float tick = floor(Clock * 12.0);
    float band = floor(uv.y * 48.0);
    float slip = (hash(band * 13.1 + tick * 7.7) - 0.5) * step(0.88, hash(band * 3.3 + tick)) * 0.05 * Aberrate;
    uv.x = clamp(uv.x + slip, 0.0, 1.0);
    vec2 fromCentre = uv - 0.5;
    vec2 split = fromCentre * 0.02 * Aberrate + vec2(0.003 * Aberrate, 0.0);
    float r = texture(DiffuseSampler, clamp(uv + split, 0.0, 1.0)).r;
    float g = texture(DiffuseSampler, uv).g;
    float b = texture(DiffuseSampler, clamp(uv - split, 0.0, 1.0)).b;
    vec3 c = vec3(r, g, b);
    float grey = dot(c, vec3(0.299, 0.587, 0.114));
    c = mix(c, vec3(grey), Drain);
    float streak = step(0.988, hash(floor(uv.y * 200.0) + tick * 0.37)) * Drain;
    vec3 rainbow = 0.5 + 0.5 * cos(6.2831 * (uv.x * 1.5 + Clock * 0.3 + vec3(0.0, 0.33, 0.67)));
    c = mix(c, rainbow, streak * 0.85);
    float glow = Radiance * (1.0 - smoothstep(0.0, 0.8, length(fromCentre)));
    c = mix(c, vec3(1.0), glow * 0.5);
    fragColor = vec4(c, 1.0);
}
