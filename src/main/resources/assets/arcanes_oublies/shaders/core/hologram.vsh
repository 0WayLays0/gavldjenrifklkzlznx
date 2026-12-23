#version 150

// A thing made of light (see hologram.fsh). The overlay's two numbers are not an overlay here: what it is, and how high (64 a metre).

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float GameTime;

out vec3 toBody;
out vec4 look;
out vec2 texCoord0;
out vec3 facing;
out float high;
flat out int what;

void main() {
    vec4 at = ProjMat * ModelViewMat * vec4(Position, 1.0);
    high = float(UV1.y) / 64.0;
    what = UV1.x;
    // Now and then a band of it slips aside
    float time = GameTime * 1200.0, beat = floor(time * 0.5), band = floor(high * 5.0);
    float slip = fract(sin(beat * 12.9898 + band * 78.233) * 43758.5453), when = fract(sin(beat * 3.17) * 9871.3);
    if (what == 1 && when > 0.93) {
        at.x += (slip - 0.5) * 0.10 * at.w / max(1.0, length(Position) * 0.5);
    }
    gl_Position = at;
    toBody = Position;
    look = Color;
    texCoord0 = UV0;
    facing = Normal;
}
