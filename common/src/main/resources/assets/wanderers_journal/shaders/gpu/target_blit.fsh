#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0);
#ifdef OPAQUE
    fragColor = vec4(color.rgb * vertexColor.rgb * ColorModulator.rgb, 1.0);
#else
    if (color.a == 0.0) discard;
    fragColor = color * vertexColor * ColorModulator;
#endif
}
