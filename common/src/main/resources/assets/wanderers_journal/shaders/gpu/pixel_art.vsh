#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

out vec2 texCoord0;
flat out vec4 region;
flat out vec3 tint;
flat out vec4 shade;
flat out vec3 style;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    texCoord0 = UV0;
    region = vec4(UV1 & 0x3FFF, UV2 & 0x3FFF) / 16383.0;
    tint = Color.rgb;
    shade = vec4(Normal, Color.a);
    style = vec3((UV1.x >> 14) & 1, (UV1.y >> 14) & 1, (UV2.x >> 14) & 1);
}
