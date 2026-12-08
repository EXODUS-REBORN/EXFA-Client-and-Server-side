#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

uniform sampler2D Sampler0;

in vec4 vertexColor;
in vec2 localPos;
in vec2 halfSize;
in float cornerRadius;
in float edgeFeather;
in vec2 gradUv;

out vec4 fragColor;

float roundedDistance(vec2 point, vec2 box, float radius) {
    vec2 corner = abs(point) - box + vec2(radius);
    return length(max(corner, 0.0)) + min(max(corner.x, corner.y), 0.0) - radius;
}

void main() {
    float radius = abs(cornerRadius);
    float inset = max(edgeFeather, 1.0);
    vec2 box = max(halfSize - vec2(inset), vec2(0.0001));
    radius = min(radius, min(box.x, box.y));
    float dist = roundedDistance(localPos, box, radius);
    float coverage;
    if (edgeFeather > 0.5) {
        coverage = smoothstep(-1.0, 0.0, dist) * (1.0 - smoothstep(0.0, edgeFeather, dist));
    } else {
        float edge = max(fwidth(dist), 0.6);
        coverage = 1.0 - smoothstep(0.0, edge, dist);
    }
    vec4 sampleColor = texture(Sampler0, clamp(gradUv, vec2(0.0), vec2(1.0)));
    vec3 rgb = sampleColor.rgb;
    if (cornerRadius < 0.0 && edgeFeather <= 0.5) {
        float rim = 1.0 - smoothstep(0.75, 1.75, -dist);
        rgb = mix(rgb, min(rgb + vec3(0.141176), vec3(1.0)), rim);
    }
    float alpha = sampleColor.a * vertexColor.a * coverage;
    if (alpha <= 0.0) {
        discard;
    }
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
