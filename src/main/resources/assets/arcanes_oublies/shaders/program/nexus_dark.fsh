#version 150

// The light of a place put out, and that of the Nexus in its stead (client/render/nexus/NexusShow): each point of the picture is found again where it is (from its depth), turned as its neighbours say
// it is, and lit from the heart of the Nexus, over the origin: the same sums as Stage.lit, so that what is drawn after is lit alike.
// Written by tools/nexus_assets.py.

uniform sampler2D DiffuseSampler;
uniform sampler2D DiffuseDepthSampler;

in vec2 texCoord;
in vec2 oneTexel;

uniform float TanX;
uniform float TanY;
uniform float DepthA;
uniform float DepthB;
uniform float EyeX;
uniform float EyeY;
uniform float EyeZ;
uniform float OnX;
uniform float OnY;
uniform float OnZ;
uniform float UpX;
uniform float UpY;
uniform float UpZ;
uniform float RightX;
uniform float RightY;
uniform float RightZ;
uniform float Day;
uniform float Dusk;
uniform float Heart;
uniform float HeartR;
uniform float HeartG;
uniform float High;
uniform float Flash;
uniform float Gain;
uniform float Near;

out vec4 fragColor;

float deep(vec2 uv) {
    return texture(DiffuseDepthSampler, uv).r;
}

vec3 place(vec2 uv, float d) {
    float far = DepthB / (d * 2.0 - 1.0 + DepthA);
    vec2 n = uv * 2.0 - 1.0;
    return vec3(EyeX, EyeY, EyeZ) + (vec3(OnX, OnY, OnZ) + vec3(RightX, RightY, RightZ) * n.x * TanX + vec3(UpX, UpY, UpZ) * n.y * TanY) * far;
}

// The way from this point to a neighbour of it: to whichever side is the same thing
vec3 along(vec2 uv, vec2 o, float d, vec3 p) {
    float a = deep(uv + o), b = deep(uv - o);
    return abs(a - d) < abs(b - d) ? place(uv + o, a) - p : p - place(uv - o, b);
}

void main() {
    vec4 seen = texture(DiffuseSampler, texCoord);
    float d = deep(texCoord);
    vec3 lit;
    if (d > 0.99999) {
        // The sky: a night with nothing in it
        lit = seen.rgb * Gain * Dusk * 0.42 + seen.rgb * Flash * 0.35;
    } else {
        vec3 p = place(texCoord, d);
        vec3 n = cross(along(texCoord, vec2(oneTexel.x, 0.0), d, p), along(texCoord, vec2(0.0, oneTexel.y), d, p));
        n = length(n) > 0.0 ? normalize(n) : vec3(0.0, 1.0, 0.0);
        if (dot(n, vec3(EyeX, EyeY, EyeZ) - p) < 0.0) {
            n = -n;
        }
        vec3 to = vec3(0.0, High, 0.0) - p;
        float far = length(to) + 0.001, turned = max(dot(n, to) / far, 0.0) * 0.8 + 0.2, k = Heart * turned * 2.3 / (1.0 + far * far / 60.0);
        vec3 light = Dusk * vec3(0.86, 0.89, 1.0) + k * vec3(HeartR, HeartG, 1.0);
        lit = seen.rgb * Gain * light + (seen.rgb * 0.75 + 0.12) * Flash * (0.5 + 0.5 * turned) / (1.0 + far / 26.0);
    }
    // Past white it rolls over
    lit = mix(lit, 0.745 + 0.255 * (1.0 - exp((0.745 - lit) / 0.255)), step(0.745, lit));
    fragColor = vec4(mix(seen.rgb, mix(lit, seen.rgb, Day), Near), 1.0);
}
