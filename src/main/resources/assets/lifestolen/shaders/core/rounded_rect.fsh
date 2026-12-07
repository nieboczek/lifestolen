#version 330 core
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;
layout(location = 2) in vec2 rectHalfSize;
layout(location = 3) in float cornerRadius;
layout(location = 4) in vec4 outlineColor;
layout(location = 5) in float outlineWidth;

layout(location = 0) out vec4 fragColor;

void main() {
    vec2 p = texCoord0;
    float r = min(cornerRadius, min(rectHalfSize.x, rectHalfSize.y));
    vec2 q = abs(p - rectHalfSize) - (rectHalfSize - r);
    float sdf = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;

    // Size of one screen pixel in SDF units. The gradient length of a true SDF is ~1
    // everywhere; fwidth() (|dx|+|dy|) overshoots to ~1.41 on diagonals, which is exactly
    // where the corners are.
    float aa = max(length(vec2(dFdx(sdf), dFdy(sdf))), 1e-5);

    // Edge-centered coverage: 50% at sdf == 0, so the shape never grows past its real
    // boundary. (The old 1 - smoothstep(0, aa, sdf) put the whole ramp *outside* the edge.)
    float outerAlpha = clamp(0.5 - sdf / aa, 0.0, 1.0);
    if (outerAlpha < 0.001) discard;

    // Same idea for the outline: transition centered on sdf == -outlineWidth.
    float outlineMix = outlineWidth > 0.0
        ? clamp(0.5 + (sdf + outlineWidth) / aa, 0.0, 1.0)
        : 0.0;

    vec4 color = mix(vertexColor, outlineColor, outlineMix);
    fragColor = vec4(color.rgb, color.a * outerAlpha);
}
