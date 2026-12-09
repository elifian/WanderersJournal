#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV1;
layout(location = 4) in ivec2 UV2;
layout(location = 5) in vec3 Normal;

layout(location = 0) out vec2 texCoord0;
layout(location = 1) flat out vec4 region;
layout(location = 2) flat out vec3 tint;
layout(location = 3) flat out vec4 shade;
layout(location = 4) flat out vec3 style;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    texCoord0 = UV0;
    region = vec4(UV1 & 0x3FFF, UV2 & 0x3FFF) / 16383.0;
    tint = Color.rgb;
    shade = vec4(Normal, Color.a);
    style = vec3((UV1.x >> 14) & 1, (UV1.y >> 14) & 1, (UV2.x >> 14) & 1);
}
