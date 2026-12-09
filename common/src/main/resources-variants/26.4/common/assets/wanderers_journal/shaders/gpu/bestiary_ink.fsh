#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
layout(std140) uniform BestiaryInk {
    vec3 Ink;
    vec3 Paper;
    float Stroke;
};

layout(location = 0) in vec2 texCoord0;

layout(location = 0) out vec4 fragColor;

const vec2 DIRECTIONS[4] = vec2[](vec2(1.0, 0.0), vec2(-1.0, 0.0), vec2(0.0, 1.0), vec2(0.0, -1.0));
const int MAX_STROKE = 8;
const int HOLE_REACH = 6;

// Any coverage counts, like the probe that sized the portrait: translucent bodies (ghosts, jellies) blend to low alpha.
bool solid(vec2 uv) {
    return texture(Sampler0, uv).a > 0.0;
}

bool reaches(vec2 direction, vec2 step) {
    for (int i = 1; i <= HOLE_REACH; i++) {
        if (solid(texCoord0 + direction * step * float(i))) return true;
    }
    return false;
}

void main() {
    vec2 texel = 1.0 / vec2(textureSize(Sampler0, 0));
    vec4 center = texture(Sampler0, texCoord0);
    if (center.a > 0.0) {
        float shade = dot(min(center.rgb / center.a, vec3(1.0)), vec3(0.299, 0.587, 0.114));
        fragColor = vec4(mix(Ink, Paper, 0.15 + 0.65 * shade), 1.0) * ColorModulator;
        return;
    }
    bool touching = false;
    for (int k = 1; k <= MAX_STROKE && float(k) <= Stroke; k++) {
        for (int i = 0; i < 4; i++) touching = touching || solid(texCoord0 + DIRECTIONS[i] * texel * float(k));
    }
    if (!touching) discard;
    vec2 step = texel * Stroke;
    bool hole = true;
    for (int i = 0; i < 4; i++) hole = hole && reaches(DIRECTIONS[i], step);
    if (hole) discard;
    fragColor = vec4(Ink, 1.0) * ColorModulator;
}
