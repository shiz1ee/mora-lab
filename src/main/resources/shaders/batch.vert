#version 330 core

layout (location = 0) in vec2 aPosition;
layout (location = 1) in vec4 aColor;

uniform vec2 uViewportSize;
uniform float uPointSize;

out vec4 fColor;

void main() {
    vec2 position = aPosition / uViewportSize;

    position = position * 2.0 - 1.0;
    position.y = -position.y;

    gl_Position = vec4(position, 0.0, 1.0);
    gl_PointSize = uPointSize;

    fColor = aColor;
}