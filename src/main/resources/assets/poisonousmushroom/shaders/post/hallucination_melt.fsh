#version 330

layout(std140) uniform HallucinationConfig {
    vec4 Effect; // progress, opacity, noise seed, holding
};
uniform sampler2D InSampler;
uniform sampler2D FrozenSampler;
uniform sampler2D DepthSampler;
in vec2 texCoord;
out vec4 fragColor;

float hash(float v) {
    return fract(sin(v * 91.779 + Effect.z) * 43758.5453);
}

void main() {
    vec4 live = texture(InSampler, texCoord);
    if (Effect.w > 0.5) {
        fragColor = mix(live, texture(FrozenSampler, texCoord), Effect.y);
        return;
    }

    float progress = Effect.x;
    // The world projection uses a 0.05-block near plane. The far-plane term has
    // little effect in the first few blocks, where we distinguish near objects from scenery.
    float depth = texture(DepthSampler, texCoord).r;
    float distanceFromCamera = 0.05 / max(1.0 - depth, 0.00001);
    float background = smoothstep(3.0, 9.0, distanceFromCamera);
    float column = texCoord.x * 39.0;
    float cell = floor(column);
    float trail = mix(hash(cell), hash(cell + 1.0), smoothstep(0.0, 1.0, fract(column)));
    float start = 0.045 + (1.0 - texCoord.y) * 0.43 + trail * 0.24;
    float edge = smoothstep(start, start + 0.24, progress);
    float drip = 4.0 * edge * (1.0 - edge);
    vec2 smear = vec2(sin(column * 0.72 + Effect.z) * 0.007, (0.03 + trail * 0.10) * drip);
    vec3 oldScene = texture(FrozenSampler, texCoord + smear * vec2(drip, 1.0)).rgb;
    float stale = background * (1.0 - edge) * Effect.y;
    fragColor = vec4(mix(live.rgb, oldScene, stale), live.a);
}
