#version 150

// The light on an illusion, that only its caster sees: laid over the body drawn as it is (added to it).
// Red: light at its edges; blue: the glints of gold that pass over it; alpha: how much of all that.

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;

in vec3 way;
in vec3 facing;
in vec4 tint;
in vec3 lit;
in vec2 uv;

out vec4 fragColor;

void main() {
    if (texture(Sampler0, uv).a < 0.1) {
        discard;
    }
    float time = GameTime * 1200.0;
    float turned = 1.0 - abs(dot(normalize(facing), normalize(way)));
    vec3 c = vec3(0.30, 0.95, 0.55) * pow(turned, 2.4) * tint.r;
    c += vec3(1.0, 0.80, 0.36) * smoothstep(0.035, 0.0, abs(fract(uv.x * 0.8 + uv.y * 1.4 - time * 0.22) - 0.5)) * tint.b;
    fragColor = vec4(c * ColorModulator.rgb, tint.a * ColorModulator.a);
}
