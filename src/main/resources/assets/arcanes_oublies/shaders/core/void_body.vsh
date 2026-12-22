#version 150

// A body turned into a window on space (see void_body.fsh). Positions come from the camera, along the world's axes.

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec3 toBody;
out vec4 look;
out vec2 texCoord0;
out vec3 facing;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    toBody = Position;
    look = Color;
    texCoord0 = UV0;
    facing = Normal;
}
