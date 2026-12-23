#version 150

// The potions' vertices, for the five shaders that draw them (glass, brew, plasma, soft, metal).

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec3 way;
out vec3 facing;
out vec4 tint;
out vec3 lit;
out vec2 uv;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    way = Position;
    facing = Normal;
    if (ProjMat[3][3] > 0.5) {
        // In a menu there is no eye to look from: all is seen from straight ahead, and Y runs down
        way = vec3(0.0, 0.0, -1.0);
        facing.y = -facing.y;
    }
    tint = Color;
    lit = texelFetch(Sampler2, UV2 / 16, 0).rgb;
    uv = UV0;
}
