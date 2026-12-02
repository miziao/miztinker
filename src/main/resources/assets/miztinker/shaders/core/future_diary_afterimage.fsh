#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec4 vertexColor;
in vec4 lightMapColor;
in vec4 overlayColor;
in vec2 texCoord0;
in vec4 normal;

out vec4 fragColor;

void main() {
    vec4 skin = texture(Sampler0, texCoord0);
    if (skin.a < 0.1) discard;

    // Desaturate the texture itself; a white vertex tint alone leaves colored skin unchanged.
    vec4 shaded = skin * vertexColor * ColorModulator;
    shaded.rgb = mix(overlayColor.rgb, shaded.rgb, overlayColor.a);
    shaded *= lightMapColor;
    float luminance = dot(shaded.rgb, vec3(0.299, 0.587, 0.114));
    float monochrome = smoothstep(0.18, 0.78, luminance);
    vec4 color = vec4(vec3(monochrome), shaded.a);
    float fogGray = dot(FogColor.rgb, vec3(0.299, 0.587, 0.114));
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, vec4(vec3(fogGray), FogColor.a));
}
