#version 330

layout(std140) uniform HallucinationConfig {
    vec4 Effect; // strength, warp, chaos, time
};
uniform sampler2D InSampler;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    float strength = Effect.x;
    float warp = smoothstep(0.0, 1.0, Effect.y);
    float chaos = smoothstep(0.0, 1.0, Effect.z);
    float time = Effect.w;
    vec2 centered = texCoord - vec2(0.5);
    float radius = length(centered);
    vec2 wave = vec2(
        sin(texCoord.y * 45.0 + time) * 0.0045 + sin(texCoord.y * 13.0 - time * 0.63) * 0.003,
        sin(texCoord.x * 18.0 + time * 0.42) * 0.0025);
    vec2 radial = centered / max(radius, 0.0001)
        * sin(radius * 38.0 - time * 1.7) * 0.012 * smoothstep(0.0, 0.72, radius);
    // Keep the bands in place so they tear gently instead of flashing across the scene.
    float band = floor(texCoord.y * 34.0);
    float tear = sin(band * 17.13 + time * 0.85) * 0.009;
    vec2 distortion = strength * (warp * wave + chaos * (radial + vec2(tear, sin(radius * 24.0 + time) * 0.004)));
    vec2 uv = vec2(1.0 - texCoord.x, texCoord.y) + distortion;
    vec3 live = texture(InSampler, texCoord + distortion * 0.35).rgb;
    vec3 reflected = texture(InSampler, uv).rgb;
    vec2 fringe = strength * vec2(warp * 0.0035 + chaos * (0.0055 + abs(tear)), chaos * 0.002);
    vec3 split = vec3(texture(InSampler, uv + fringe).b, reflected.g, texture(InSampler, uv - fringe).r);
    reflected = mix(reflected, split, warp);
    reflected.g *= 1.0 - 0.22 * chaos * smoothstep(0.28, 0.72, radius);

    float mirror = smoothstep(0.12, 0.88, strength);
    float negative = smoothstep(0.0, 1.0, strength);
    vec3 original = mix(live, vec3(0.82, 0.54, 0.78) * (0.25 + live * 0.72), negative);
    vec3 altered = mix(reflected, 1.0 - reflected, negative);
    fragColor = vec4(mix(original, altered, mirror), 1.0);
}
