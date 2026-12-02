#version 150

// The game masters' colour filter over a player's screen (/ecran, arcanes_oublies): the colour drained (black and
// white), the picture coloured by its own light (sepia, red, night...), multiplied, turned negative, darkened or made
// brighter, its contrast changed, its edges darkened; Amount mixes it with the picture as it was.
// Written by tools/screen_assets.py.

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
in vec2 oneTexel;

uniform float Amount;
uniform float Saturation;
uniform float Colorize;
uniform float ColorR;
uniform float ColorG;
uniform float ColorB;
uniform float MulR;
uniform float MulG;
uniform float MulB;
uniform float Invert;
uniform float Brightness;
uniform float Contrast;
uniform float Vignette;

out vec4 fragColor;

void main() {
    vec3 base = texture(DiffuseSampler, texCoord).rgb;
    const vec3 LUMA = vec3(0.299, 0.587, 0.114);
    float light = dot(base, LUMA);
    vec3 c = mix(vec3(light), base, Saturation);
    // Coloured by its own light: the dark stays dark, the light takes the colour, the brightest goes towards white
    vec3 tone = vec3(ColorR, ColorG, ColorB);
    tone = tone / max(dot(tone, LUMA), 0.05);
    vec3 toned = mix(light * tone, vec3(1.0), smoothstep(0.7, 1.0, light) * 0.4);
    c = mix(c, toned, Colorize);
    c *= vec3(MulR, MulG, MulB);
    c = mix(c, 1.0 - c, Invert);
    c = (c - 0.5) * Contrast + 0.5;
    c *= Brightness;
    float edge = smoothstep(0.3, 0.95, length((texCoord - 0.5) * vec2(1.25, 1.0)) * 1.25);
    c *= 1.0 - Vignette * edge;
    fragColor = vec4(mix(base, clamp(c, 0.0, 1.0), clamp(Amount, 0.0, 1.0)), 1.0);
}
