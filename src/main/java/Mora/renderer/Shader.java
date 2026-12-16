package Mora.renderer;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.lwjgl.opengl.GL20.*;

public class Shader implements AutoCloseable {
    private int programID;

    private final String filepath;
    private final String vertexSource;
    private final String fragmentSource;

    public Shader(String filepath) {
        this.filepath = filepath;

        StringBuilder vertex = new StringBuilder();
        StringBuilder fragment = new StringBuilder();
        StringBuilder current = null;

        try (InputStream stream =
                Shader.class.getResourceAsStream(filepath)) {
            if (stream == null) {
                throw new IOException("Shader not found: " + filepath );
            }

            String source = new String(
                    stream.readAllBytes(),
                    StandardCharsets.UTF_8
            );

            for (String line : source.split("\\R")) {
                String trimmed = line.trim();

                if (trimmed.equals("#type vertex")) {
                    current = vertex;
                } else if (trimmed.equals("#type fragment")) {
                    current = fragment;
                } else if (current != null) {
                    current.append(line).append('\n');
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to load shader: " + filepath, e
            );
        }

        if (vertex.toString(). isBlank()
            || fragment.toString().isBlank()) {
            throw new IllegalStateException(
                    "Missing shader sources: " + filepath
            );
        }

        vertexSource = vertex.toString();
        fragmentSource = fragment.toString();
    }

    private int compileShader(int type, String source) {
        int shader = glCreateShader(type);

        glShaderSource(shader, source);
        glCompileShader(shader);

        if (glGetShaderi(shader, GL_COMPILE_STATUS) == 0) {
            String log = glGetShaderInfoLog(shader);

            glDeleteShader(shader);

            throw new IllegalStateException(
                    "Shader compilation failed: "
                            + filepath + "\n" + log
            );
        }

        return shader;
    }

    public void compile() {
        if (programID != 0) {
            throw new IllegalStateException(
                    "Shader is already compiled"
            );
        }

        int vertex = 0;
        int fragment = 0;
        int program = 0;

        try {
            vertex = compileShader(
                    GL_VERTEX_SHADER, vertexSource
            );

            fragment = compileShader(
                    GL_FRAGMENT_SHADER, fragmentSource
            );

            program = glCreateProgram();

            glAttachShader(program, vertex);
            glAttachShader(program, fragment);
            glLinkProgram(program);

            if (glGetProgrami(program, GL_LINK_STATUS) == 0) {
                throw new IllegalStateException(
                        "Shader linking failed: "
                                + filepath + "\n"
                                + glGetProgramInfoLog(program)
                );
            }

            programID = program;
        } finally {
            if (vertex != 0) {
                glDeleteShader(vertex);
            }
            if (fragment != 0) {
                glDeleteShader(fragment);
            }
            if (programID == 0 && program != 0) {
                glDeleteProgram(program);
            }
        }
    }
    public void use() {
        glUseProgram(programID);
    }

    public void detach() {
        glUseProgram(0);
    }

    public int getProgramId() {
        return programID;
    }

    @Override
    public void close() {
        if (programID != 0) {
            glDeleteProgram(programID);
            programID = 0;
        }
    }

}