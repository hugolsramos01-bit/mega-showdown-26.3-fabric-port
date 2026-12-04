#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(location = 0) in vec2 vUv;
layout(location = 1) in vec3 vNormal;
layout(location = 2) in float vDepth;

layout(location = 0) out vec4 fragColor;

void main() {
    vec4 baseTex = texture(Sampler0, vUv);
    vec4 TeraTint = vec4(1.00, 0.40, 0.70, 1.0);

    if (baseTex.a < 0.5) discard;

    vec3 n = normalize(vNormal);

    vec2 refractDir = normalize(n.xy + 0.0001);
    float depthScale = clamp(vDepth * 0.15, 0.6, 1.6);

    vec3 layer1 = texture(Sampler0, vUv + refractDir * 0.020 * depthScale).rgb;
    vec3 layer2 = texture(Sampler0, vUv + refractDir * 0.045 * depthScale).rgb;
    vec3 layer3 = texture(Sampler0, vUv - refractDir * 0.030 * depthScale).rgb;

    vec3 lightDir = normalize(vec3(0.4, 0.85, 0.45));
    float facet = pow(abs(dot(n, lightDir)), 3.5);

    float edge = pow(1.0 - abs(dot(n, vec3(0, 0, 1))), 2.2);

    vec3 crystal =
        baseTex.rgb * 0.40 +
        layer1 * 0.30 +
        layer2 * 0.20 +
        layer3 * 0.10;

    crystal *= (0.8 + facet * 1.0);
    crystal += edge * TeraTint.rgb * 0.35;
    crystal *= mix(vec3(1.0), TeraTint.rgb, 0.9);

    fragColor = vec4(crystal, 1.0);
}
