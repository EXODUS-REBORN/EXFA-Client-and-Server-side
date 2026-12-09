#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

layout(std140) uniform Projection {
    mat4 ProjMat;
};

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in float LineWidth;

out vec4 vertexColor;
out vec2 localPos;
out vec2 halfSize;
out float cornerRadius;
out float edgeFeather;
out vec2 gradUv;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);
    vertexColor = Color;
    halfSize = max(UV0, vec2(0.0001));
    localPos = (vec2(UV1) - vec2(0.5)) * halfSize * 2.0;
    cornerRadius = Position.z;
    edgeFeather = LineWidth;
    gradUv = vec2(UV1);
}
