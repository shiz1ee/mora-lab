#version 330 core

in vec4 fColor;

uniform int uRoundPoints;

out vec4 color;

void main() {
    if (uRoundPoints == 1) {
        vec2 center = gl_PointCoord - vec2(0.5);

        if (length(center) > 0.5) {
            discard;
        }
    }

    color = fColor;
}