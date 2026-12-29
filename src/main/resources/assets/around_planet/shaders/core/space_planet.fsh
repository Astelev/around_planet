#version 150
uniform vec3 SunDirection;
uniform sampler2D PlanetAtlas;
uniform sampler2D CloudFrame;
uniform sampler2D NextCloudFrame;
uniform int HasAtlas;
uniform int CloudPass;
uniform float CloudBlend;
in vec3 normal;
in vec3 fixedNormal;
in vec4 baseColor;
out vec4 fragColor;

void main() {
    float sun = dot(normalize(normal), SunDirection);
    vec3 n = normalize(fixedNormal);
    vec2 uv = vec2(atan(-n.x, n.y)/6.28318530718 + .5, -asin(clamp(n.z, -1.0, 1.0))/3.14159265359 + .5);
    if (CloudPass != 0) {
        float opacity = mix(texture(CloudFrame, uv).r, texture(NextCloudFrame, uv).r, CloudBlend);
        float light = .035 + .965 * smoothstep(-.04, .74, sun);
        fragColor = vec4(vec3(.94, .97, 1.0) * light, opacity * .85);
    } else {
        vec3 albedo = HasAtlas != 0 ? texture(PlanetAtlas, uv).rgb : baseColor.rgb;
        fragColor = vec4(albedo * (.045 + .955 * max(0.0, sun)), 1.0);
    }
}
