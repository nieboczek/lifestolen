#version 330 core
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;
layout(location = 3) in vec2 UV1;
layout(location = 4) in ivec2 UV2;
layout(location = 5) in float LineWidth;
layout(location = 6) in vec4 Normal;

layout (std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

layout (std140) uniform Projection {
    mat4 ProjMat;
};

layout(location = 0) out vec2 texCoord0;
layout(location = 1) out vec4 vertexColor;
layout(location = 2) out vec2 rectHalfSize;
layout(location = 3) out float cornerRadius;
layout(location = 4) out vec4 outlineColor;
layout(location = 5) out float outlineWidth;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    texCoord0 = UV0;
    vertexColor = Color;
    rectHalfSize = UV1;
    cornerRadius = LineWidth;
    outlineColor = Normal;
    outlineColor.a = float(UV2.y) / 255.0;
    outlineWidth = float(UV2.x) / 256.0;
}
