#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

layout(location = 0) in vec2 texCoord0;
layout(location = 1) flat in vec4 region;
layout(location = 2) flat in vec3 tint;
layout(location = 3) flat in vec4 shade;
layout(location = 4) flat in vec3 style;

layout(location = 0) out vec4 fragColor;

const vec3 INK = vec3(0.18, 0.125, 0.13);
const vec3 PAPER = vec3(0.976, 0.929, 0.855);

vec4 premultiplied(ivec2 texel, ivec2 low, ivec2 high) {
    vec4 color = texelFetch(Sampler0, clamp(texel, low, high), 0);
    return vec4(color.rgb * color.a, color.a);
}

void main() {
    ivec2 size = textureSize(Sampler0, 0);
    vec2 texel = texCoord0 * vec2(size);
    ivec2 low = ivec2(floor(min(region.xy, region.zw) * vec2(size) + 0.5));
    ivec2 high = ivec2(floor(max(region.xy, region.zw) * vec2(size) + 0.5)) - 1;
    vec2 seam = floor(texel + 0.5);
    vec2 footprint = max(fwidth(texel), vec2(1.0e-5));
    vec2 sharp = seam + clamp((texel - seam) / footprint, -0.5, 0.5) - 0.5;
    ivec2 base = ivec2(floor(sharp));
    vec2 blend = sharp - vec2(base);
    vec4 top = mix(premultiplied(base, low, high), premultiplied(base + ivec2(1, 0), low, high), blend.x);
    vec4 bottom = mix(premultiplied(base + ivec2(0, 1), low, high), premultiplied(base + ivec2(1, 1), low, high), blend.x);
    vec4 color = mix(top, bottom, blend.y);
    if (color.a == 0.0) discard;
    vec3 rgb = color.rgb / color.a;
    rgb = mix(rgb, tint, style.z);
    if (style.x > 0.5) rgb = mix(INK, PAPER, 0.15 + 0.65 * dot(rgb, vec3(0.299, 0.587, 0.114)));
    rgb = clamp(rgb * mix(1.0, 2.4, style.y), 0.0, 1.0);
    fragColor = vec4(rgb, color.a) * shade * ColorModulator;
}
