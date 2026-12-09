#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
layout(std140) uniform TileClearings {
    vec4 Clearings[64];
    int ClearingCount;
};

layout(std140) uniform TileSheet {
    vec2 Sheet;
};

layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec2 screenPosition;
layout(location = 2) in vec4 vertexColor;

layout(location = 0) out vec4 fragColor;

const float OBJECT_BIAS = 128.0;

vec2 cell;
vec2 texel;
vec2 screenPerTexel;

bool cleared(vec2 boxMin, vec2 boxMax) {
    for (int i = 0; i < ClearingCount; i++) {
        vec2 center = Clearings[i].xy;
        if (distance(clamp(center, boxMin, boxMax), center) < Clearings[i].z) return true;
    }
    return false;
}

vec4 premultiplied(ivec2 tap, ivec2 size) {
    ivec2 clamped = clamp(tap, ivec2(0), size - 1);
    vec4 object = texelFetch(Sampler1, min(clamped, textureSize(Sampler1, 0) - 1), 0);
    if (object.a > 0.0) {
        vec4 bounds = object * 255.0 - OBJECT_BIAS;
        vec2 from = screenPosition + (cell + bounds.rg - texel) * screenPerTexel;
        vec2 to = screenPosition + (cell + bounds.ba - texel) * screenPerTexel;
        if (cleared(min(from, to), max(from, to))) return vec4(0.0);
    }
    vec4 color = texelFetch(Sampler0, clamped, 0);
    return vec4(color.rgb * color.a, color.a);
}

void main() {
    ivec2 size = textureSize(Sampler0, 0);
    texel = texCoord0 * vec2(size);
    vec2 quarter = vec2(size) / Sheet;
    cell = floor(texel / quarter) * quarter;
    screenPerTexel = vec2(dFdx(screenPosition.x) / dFdx(texel.x), dFdy(screenPosition.y) / dFdy(texel.y));
    vec2 seam = floor(texel + 0.5);
    vec2 footprint = max(fwidth(texel), vec2(1.0e-5));
    vec2 sharp = clamp(seam + clamp((texel - seam) / footprint, -0.5, 0.5), cell + 0.5, cell + quarter - 0.5) - 0.5;
    ivec2 base = ivec2(floor(sharp));
    vec2 blend = sharp - vec2(base);
    vec4 top = mix(premultiplied(base, size), premultiplied(base + ivec2(1, 0), size), blend.x);
    vec4 bottom = mix(premultiplied(base + ivec2(0, 1), size), premultiplied(base + ivec2(1, 1), size), blend.x);
    vec4 color = mix(top, bottom, blend.y);
    if (color.a == 0.0 || texelFetch(Sampler2, ivec2(gl_FragCoord.xy), 0).a > 0.0) discard;
    fragColor = vec4(color.rgb / color.a, color.a) * vertexColor * ColorModulator;
}
