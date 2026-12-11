#version 330

#moj_import <minecraft:dynamictransforms.glsl>

#moj_import <minecraft:fog.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexColor;
in vec4 lightMapColor;
in vec4 overlayColor;
in vec2 texCoord0;
in vec4 normal;

out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
    if (color.a < 0.1) {
        discard;
    }
    color.rgb = mix(overlayColor.rgb, color.rgb, overlayColor.a);
    color *= lightMapColor;

    float targetR = .9;
    float targetG = .3;
    float targetB = .05;

    float colorVal = color.r;
    if(color.g > colorVal){
        colorVal = color.g;
    }
    if(color.b > colorVal){
        colorVal = color.b;
    }
    vec4 ghostColor = vec4(colorVal * targetR, colorVal * targetG, colorVal * targetB, color.a);
    fragColor = apply_fog(ghostColor, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}