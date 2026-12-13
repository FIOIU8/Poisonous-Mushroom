#version 330

uniform sampler2D InSampler;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec4 scene = texture(InSampler, vec2(1.0 - texCoord.x, texCoord.y));
    fragColor = vec4(vec3(1.0) - scene.rgb, scene.a);
}
