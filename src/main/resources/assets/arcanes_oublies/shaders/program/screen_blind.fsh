#version 150

// The blind screen (/ecran ... aveugle, arcanes_oublies): all black, but every sound sends out a wave, and where it
// passes the outlines of what is there light up a moment (the edges of the blocks, the silhouettes of creatures),
// then fade into the dark again. The picture's depth gives each pixel's place in the world, relative to the camera
// (the inverse of the projection and the camera's turn, M); CamX/Y/Z is where the camera stands within a block grid,
// for the blocks' edges; the waves (P0 to P7) are where each sound was, how far its front has gone, how
// strong it still is. Written by tools/screen_assets.py.

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;

in vec2 texCoord;
in vec2 oneTexel;

uniform float Amount;
uniform float ColR;
uniform float ColG;
uniform float ColB;
uniform float FwdX;
uniform float FwdY;
uniform float FwdZ;
uniform float CamX;
uniform float CamY;
uniform float CamZ;
uniform float M00;
uniform float M01;
uniform float M02;
uniform float M03;
uniform float M10;
uniform float M11;
uniform float M12;
uniform float M13;
uniform float M20;
uniform float M21;
uniform float M22;
uniform float M23;
uniform float M30;
uniform float M31;
uniform float M32;
uniform float M33;
uniform float P0X;
uniform float P0Y;
uniform float P0Z;
uniform float P0R;
uniform float P0A;
uniform float P1X;
uniform float P1Y;
uniform float P1Z;
uniform float P1R;
uniform float P1A;
uniform float P2X;
uniform float P2Y;
uniform float P2Z;
uniform float P2R;
uniform float P2A;
uniform float P3X;
uniform float P3Y;
uniform float P3Z;
uniform float P3R;
uniform float P3A;
uniform float P4X;
uniform float P4Y;
uniform float P4Z;
uniform float P4R;
uniform float P4A;
uniform float P5X;
uniform float P5Y;
uniform float P5Z;
uniform float P5R;
uniform float P5A;
uniform float P6X;
uniform float P6Y;
uniform float P6Z;
uniform float P6R;
uniform float P6A;
uniform float P7X;
uniform float P7Y;
uniform float P7Z;
uniform float P7R;
uniform float P7A;

out vec4 fragColor;

vec3 placeAt(vec2 uv, float depth) {
    mat4 inv = mat4(M00, M01, M02, M03, M10, M11, M12, M13, M20, M21, M22, M23, M30, M31, M32, M33);
    vec4 w = inv * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return w.xyz / w.w;
}

float nearness(vec2 uv) {
    vec3 q = placeAt(uv, texture(DepthSampler, uv).r);
    return 1.0 / max(dot(q, vec3(FwdX, FwdY, FwdZ)), 0.001);
}

void main() {
    vec4 base = texture(DiffuseSampler, texCoord);
    float depth = texture(DepthSampler, texCoord).r;
    vec3 colour = vec3(ColR, ColG, ColB);
    // Each pixel's place, and how it changes from one pixel to the next: worked out for every pixel, sky or not
    // (derivatives are only sound outside branches that differ between neighbours)
    vec3 p = placeAt(texCoord, depth);
    vec3 n = cross(dFdx(p), dFdy(p));
    vec3 wp = p + vec3(CamX, CamY, CamZ);
    vec3 fw = max(fwidth(wp), vec3(1e-4));
    vec3 dark = vec3(0.0);
    if (depth < 0.99999) {
        // Silhouettes: where the nearness bends (flat faces have none)
        vec2 ox = vec2(oneTexel.x, 0.0), oy = vec2(0.0, oneTexel.y);
        float c = nearness(texCoord);
        float bend = (abs(nearness(texCoord - ox) + nearness(texCoord + ox) - 2.0 * c)
                + abs(nearness(texCoord - oy) + nearness(texCoord + oy) - 2.0 * c)) / c;
        float edge = smoothstep(0.02, 0.12, bend);
        // The blocks' edges: lines where a face meets the block grid (only faces along the world's axes)
        float nl = length(n);
        float grid = 0.0;
        if (nl > 1e-9) {
            vec3 an = abs(n / nl);
            if (max(an.x, max(an.y, an.z)) > 0.97) {
                vec3 g = abs(fract(wp - 0.5) - 0.5) / fw;
                float line = 1e4;
                if (an.x < 0.9) line = min(line, g.x);
                if (an.y < 0.9) line = min(line, g.y);
                if (an.z < 0.9) line = min(line, g.z);
                grid = 1.0 - clamp(line - 0.6, 0.0, 1.0);
            }
        }
        float reveal = 0.0, ring = 0.0;
        {
            vec3 o = vec3(P0X, P0Y, P0Z);
            float d = length(p - o), r = P0R, a = P0A;
            float front = exp(-((d - r) * (d - r)) / 0.5);
            float trail = d < r ? exp(-(r - d) / 4.0) : 0.0;
            reveal = max(reveal, a * (front + 0.6 * trail));
            ring = max(ring, a * front);
        }
        {
            vec3 o = vec3(P1X, P1Y, P1Z);
            float d = length(p - o), r = P1R, a = P1A;
            float front = exp(-((d - r) * (d - r)) / 0.5);
            float trail = d < r ? exp(-(r - d) / 4.0) : 0.0;
            reveal = max(reveal, a * (front + 0.6 * trail));
            ring = max(ring, a * front);
        }
        {
            vec3 o = vec3(P2X, P2Y, P2Z);
            float d = length(p - o), r = P2R, a = P2A;
            float front = exp(-((d - r) * (d - r)) / 0.5);
            float trail = d < r ? exp(-(r - d) / 4.0) : 0.0;
            reveal = max(reveal, a * (front + 0.6 * trail));
            ring = max(ring, a * front);
        }
        {
            vec3 o = vec3(P3X, P3Y, P3Z);
            float d = length(p - o), r = P3R, a = P3A;
            float front = exp(-((d - r) * (d - r)) / 0.5);
            float trail = d < r ? exp(-(r - d) / 4.0) : 0.0;
            reveal = max(reveal, a * (front + 0.6 * trail));
            ring = max(ring, a * front);
        }
        {
            vec3 o = vec3(P4X, P4Y, P4Z);
            float d = length(p - o), r = P4R, a = P4A;
            float front = exp(-((d - r) * (d - r)) / 0.5);
            float trail = d < r ? exp(-(r - d) / 4.0) : 0.0;
            reveal = max(reveal, a * (front + 0.6 * trail));
            ring = max(ring, a * front);
        }
        {
            vec3 o = vec3(P5X, P5Y, P5Z);
            float d = length(p - o), r = P5R, a = P5A;
            float front = exp(-((d - r) * (d - r)) / 0.5);
            float trail = d < r ? exp(-(r - d) / 4.0) : 0.0;
            reveal = max(reveal, a * (front + 0.6 * trail));
            ring = max(ring, a * front);
        }
        {
            vec3 o = vec3(P6X, P6Y, P6Z);
            float d = length(p - o), r = P6R, a = P6A;
            float front = exp(-((d - r) * (d - r)) / 0.5);
            float trail = d < r ? exp(-(r - d) / 4.0) : 0.0;
            reveal = max(reveal, a * (front + 0.6 * trail));
            ring = max(ring, a * front);
        }
        {
            vec3 o = vec3(P7X, P7Y, P7Z);
            float d = length(p - o), r = P7R, a = P7A;
            float front = exp(-((d - r) * (d - r)) / 0.5);
            float trail = d < r ? exp(-(r - d) / 4.0) : 0.0;
            reveal = max(reveal, a * (front + 0.6 * trail));
            ring = max(ring, a * front);
        }
        reveal = min(reveal, 1.0);
        float lit = reveal * (clamp(edge + 0.55 * grid, 0.0, 1.0) + 0.05) + 0.22 * ring;
        dark = colour * lit;
    }
    fragColor = vec4(mix(base.rgb, clamp(dark, 0.0, 1.0), clamp(Amount, 0.0, 1.0)), 1.0);
}
