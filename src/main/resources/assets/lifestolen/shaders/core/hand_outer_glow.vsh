#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform EffectData {
    vec3 glowColor1;
    vec3 glowColor2;
    float alpha;
    int useHandColorAsGlow;
};

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 0) out vec2 texCoord;
void main() {
    texCoord = UV0;
    gl_Position = vec4(Position.xy, 0.0, 1.0);
}