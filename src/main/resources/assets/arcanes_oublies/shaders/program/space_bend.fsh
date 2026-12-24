#version 150

// Space bent on the picture (Black Rift, Swallowed Light: client/render/umbra/SpaceBend): up to four places, about each of
// which what is seen is drawn in (Pull) and turned (Turn), less and less out to R (of the picture's height).
// Written by tools/umbra_assets.py.

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
in vec2 oneTexel;

uniform float X0;
uniform float Y0;
uniform float R0;
uniform float Pull0;
uniform float Turn0;
uniform float X1;
uniform float Y1;
uniform float R1;
uniform float Pull1;
uniform float Turn1;
uniform float X2;
uniform float Y2;
uniform float R2;
uniform float Pull2;
uniform float Turn2;
uniform float X3;
uniform float Y3;
uniform float R3;
uniform float Pull3;
uniform float Turn3;

out vec4 fragColor;

vec2 bend(vec2 uv, float aspect, vec2 at, float r, float pull, float turn) {
    if (r < 0.001) {
        return uv;
    }
    vec2 d = (uv - at) * vec2(aspect, 1.0);
    float q = length(d) / r;
    if (q >= 1.0) {
        return uv;
    }
    float k = (1.0 - q) * (1.0 - q);
    float a = turn * k * q * 2.2;
    float c = cos(a), s = sin(a);
    d = vec2(d.x * c - d.y * s, d.x * s + d.y * c) * (1.0 - pull * k * 1.6 * q);
    return at + d / vec2(aspect, 1.0);
}

void main() {
    float aspect = oneTexel.y / max(oneTexel.x, 1e-6);
    vec2 uv = texCoord;
    uv = bend(uv, aspect, vec2(X0, Y0), R0, Pull0, Turn0);
    uv = bend(uv, aspect, vec2(X1, Y1), R1, Pull1, Turn1);
    uv = bend(uv, aspect, vec2(X2, Y2), R2, Pull2, Turn2);
    uv = bend(uv, aspect, vec2(X3, Y3), R3, Pull3, Turn3);
    fragColor = vec4(texture(DiffuseSampler, clamp(uv, oneTexel, 1.0 - oneTexel)).rgb, 1.0);
}
