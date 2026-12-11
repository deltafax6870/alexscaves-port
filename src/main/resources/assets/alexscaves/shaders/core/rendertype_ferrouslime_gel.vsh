#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:globals.glsl>

#moj_import <minecraft:light.glsl>
#moj_import <minecraft:fog.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler1;
uniform sampler2D Sampler2;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexColor;
out vec4 lightMapColor;
out vec4 overlayColor;
out vec2 texCoord0;
out vec4 normal;

void main() {
    float animation = GameTime * 3000.0;
    float xs = cos(Position.x + animation);
    float ys = sin(Position.y + animation + 1.4);
    float zs = -sin(Position.z  + animation);
    vec4 animatedPos = vec4(Position, 1) + vec4(xs * 0.12, abs(ys) * 0.12, zs * 0.12, 0);
    gl_Position = ProjMat * ModelViewMat * animatedPos;
    sphericalVertexDistance = fog_spherical_distance((ModelViewMat * animatedPos).xyz);
    cylindricalVertexDistance = fog_cylindrical_distance((ModelViewMat * animatedPos).xyz);
    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, Normal, Color);
    lightMapColor = texelFetch(Sampler2, UV2 / 16, 0);
    overlayColor = texelFetch(Sampler1, UV1, 0);
    texCoord0 = UV0;
    normal = ProjMat * ModelViewMat * vec4(Normal, 0.0);
}
