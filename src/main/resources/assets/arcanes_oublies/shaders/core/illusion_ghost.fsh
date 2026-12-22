#version 150

// An illusion's body: the very look of what it is an image of (its own texture, lit as the game lights it), which comes
// and goes in small squares of light.
//
// The colour each point is drawn with is not a colour but how it looks:
//   red    light where it turns away from us           green  how much it is seen to be only light (an image far off)
//   blue   glints of gold that pass over it            alpha  how much of it is there

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;

in vec3 way;
in vec3 facing;
in vec4 tint;
in vec3 lit;
in vec2 uv;

out vec4 fragColor;

const vec3 EMERALD = vec3(0.16, 0.92, 0.52), GOLD = vec3(1.0, 0.80, 0.36);

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

void main() {
    vec4 t = texture(Sampler0, uv);
    if (t.a < 0.1) {
        discard;
    }
    float time = GameTime * 1200.0;
    float there = tint.a * ColorModulator.a, edge = 0.0;
    if (there < 0.995) {
        // As many squares as a skin has points, however fine the skin itself is
        float square = 0.04 + 0.92 * hash(floor(uv * 64.0) + 7.0);
        if (square > there) {
            discard;
        }
        edge = smoothstep(0.20, 0.0, there - square);
    }
    vec3 n = normalize(facing), d = normalize(way);
    float day = min(1.0, (max(0.0, dot(n, normalize(vec3(0.2, 1.0, -0.7)))) + max(0.0, dot(n, normalize(vec3(-0.2, 1.0, 0.7))))) * 0.6 + 0.4);
    float turned = 1.0 - abs(dot(n, d));
    vec3 c = t.rgb * day * lit;
    float row = uv.y * 64.0;
    if (tint.g > 0.01) {
        float grey = dot(t.rgb, vec3(0.30, 0.59, 0.11));
        vec3 image = t.rgb * 0.62 + EMERALD * (0.10 + 0.34 * grey);
        // Rows of it, one a little brighter than the next, and a wave that runs up them
        image *= 0.90 + 0.10 * sin(row * 6.2832);
        image += EMERALD * 0.22 * smoothstep(0.10, 0.0, abs(fract(uv.y * 1.5 + time * 0.22) - 0.5));
        c = mix(c, image, tint.g);
    }
    c += mix(EMERALD, GOLD, 0.35) * pow(turned, 2.6) * tint.r;
    c += GOLD * smoothstep(0.045, 0.0, abs(fract(uv.x * 0.8 + uv.y * 1.4 - time * 0.30) - 0.5)) * tint.b * 0.6;
    c += mix(EMERALD, GOLD, 0.5) * edge * 1.3;
    fragColor = vec4(c * ColorModulator.rgb, t.a * (1.0 - 0.24 * tint.g));
}
