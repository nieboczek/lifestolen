#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform EffectData {
    float alpha;
    float blurStrength;
    vec2 resolution;
};

uniform sampler2D inTexture;
uniform sampler2D bgTexture;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec4 tex = texture(inTexture, texCoord);
    if (tex.a < 0.01) discard;

    if (blurStrength > 0.0) {
        vec4 sum = vec4(0.0);
        vec2 offset = (blurStrength * 0.5) / resolution;
        sum += texture(bgTexture, texCoord + vec2(-offset.x * 1.5, -offset.y * 1.5)) * 0.09;
        sum += texture(bgTexture, texCoord + vec2(0.0, -offset.y * 1.5)) * 0.12;
        sum += texture(bgTexture, texCoord + vec2(offset.x * 1.5, -offset.y * 1.5)) * 0.09;
        sum += texture(bgTexture, texCoord + vec2(-offset.x * 1.5, 0.0)) * 0.12;
        sum += texture(bgTexture, texCoord) * 0.16;
        sum += texture(bgTexture, texCoord + vec2(offset.x * 1.5, 0.0)) * 0.12;
        sum += texture(bgTexture, texCoord + vec2(-offset.x * 1.5, offset.y * 1.5)) * 0.09;
        sum += texture(bgTexture, texCoord + vec2(0.0, offset.y * 1.5)) * 0.12;
        sum += texture(bgTexture, texCoord + vec2(offset.x * 1.5, offset.y * 1.5)) * 0.09;
        vec4 bgColor = sum;
        vec3 glassColor = mix(bgColor.rgb, tex.rgb, 0.4) + vec3(tex.a * 0.1);
        fragColor = vec4(glassColor, tex.a * alpha);
    } else {
        fragColor = vec4(tex.rgb, tex.a * alpha);
    }
}
