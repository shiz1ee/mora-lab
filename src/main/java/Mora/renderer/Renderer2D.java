package Mora.renderer;

import org.lwjgl.BufferUtils;

import java.nio.FloatBuffer;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;
import static org.lwjgl.opengl.GL32.GL_PROGRAM_POINT_SIZE;

public class Renderer2D implements AutoCloseable {

    private static final int FLOATS_PER_VERTEX = 6;
    private static final int STRIDE =
            FLOATS_PER_VERTEX * Float.BYTES;

    private final FloatBuffer vertices;
    private final int maxVertices;

    private final Shader shader;

    private int vaoID;
    private int vboID;

    private int vertexCount;
    private int primitive;

    private float viewportWidth;
    private float viewportHeight;
    private float pointSize;

    private final int viewportLocation;
    private final int pointSizeLocation;
    private final int roundPointsLocation;

    public Renderer2D(int maxVertices) {
        this.maxVertices = maxVertices;

        vertices = BufferUtils.createFloatBuffer(
                maxVertices * FLOATS_PER_VERTEX
        );

        shader = new Shader(
                "/shaders/batch.vert",
                "/shaders/batch.frag"
        );
        shader.compile();

        viewportLocation = glGetUniformLocation(
                shader.getProgramId(), "uViewportSize"
        );

        pointSizeLocation = glGetUniformLocation(
                shader.getProgramId(), "uPointSize"
        );

        roundPointsLocation = glGetUniformLocation(
                shader.getProgramId(), "uRoundPoints"
        );

        vaoID = glGenVertexArrays();
        vboID = glGenBuffers();

        glBindVertexArray(vaoID);
        glBindBuffer(GL_ARRAY_BUFFER, vboID);

        glBufferData(
                GL_ARRAY_BUFFER,
                (long) maxVertices * STRIDE,
                GL_DYNAMIC_DRAW
        );

        glVertexAttribPointer(
                0, 2, GL_FLOAT, false, STRIDE, 0L
        );

        glEnableVertexAttribArray(0);

        glVertexAttribPointer(
                1, 4, GL_FLOAT, false, STRIDE,
                2L * Float.BYTES
        );

        glEnableVertexAttribArray(1);

        glBindVertexArray(0);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
    }

    private void begin(
            int primitive,
            float width,
            float height,
            float pointSize
    ) {
        this.primitive = primitive;
        this.viewportWidth = Math.max(width, 1);
        this.viewportHeight = Math.max(height, 1);
        this.pointSize = pointSize;

        vertices.clear();
        vertexCount = 0;
    }

    public void beginPoints(
            float width,
            float height,
            float pointSize
    ) {
        begin(GL_POINTS, width, height, pointSize);
    }

    public void beginTriangles(
            float width,
            float height
    ) {
        begin(GL_TRIANGLES, width, height, 1.0f);
    }

    private void putVertex(
            float x, float y,
            float r, float g, float b, float a
    ) {
        if (vertexCount >= maxVertices) {
            throw new IllegalStateException(
                    "Renderer vertex capacity exceeded"
            );
        }

        vertices.put(x).put(y);
        vertices.put(r).put(g).put(b).put(a);

        vertexCount++;
    }

    public void drawPoint(
            float x, float y,
            float r, float g, float b, float a
    ) {
        if (primitive != GL_POINTS) {
            throw new IllegalStateException(
                    "Point batch required"
            );
        }

        putVertex(x, y, r, g, b, a);
    }

    public void drawRect(
            float x, float y,
            float width, float height,
            float r, float g, float b , float a
    ) {
        if (primitive != GL_TRIANGLES) {
            throw new IllegalStateException(
                    "Triangle batch required"
            );
        }

        putVertex(x, y, r, g, b, a);
        putVertex(x + width, y, r, g, b, a);
        putVertex(x + width, y + height, r, g, b, a);

        putVertex(x, y, r, g, b, a);
        putVertex(x + width, y + height, r, g, b, a);
        putVertex(x, y + height, r, g, b, a);
    }

    public void end() {
        if (vertexCount == 0) {
            return;
        }

        vertices.flip();

        shader.use();

        glUniform2f(
                viewportLocation,
                viewportWidth,
                viewportHeight
        );

        glUniform1f(pointSizeLocation, pointSize);

        glUniform1i(
                roundPointsLocation,
                primitive == GL_POINTS ? 1 : 0
        );

        glBindVertexArray(vaoID);
        glBindBuffer(GL_ARRAY_BUFFER, vboID);

        glBufferSubData(
                GL_ARRAY_BUFFER, 0L, vertices
        );

        if (primitive == GL_POINTS) {
            glEnable(GL_PROGRAM_POINT_SIZE);
        }

        glDrawArrays(primitive, 0, vertexCount);

        if (primitive == GL_POINTS) {
            glDisable(GL_PROGRAM_POINT_SIZE);
        }

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindVertexArray(0);

        shader.detach();
    }

    @Override
    public void close() {
        glDeleteBuffers(vboID);
        glDeleteVertexArrays(vaoID);

        shader.close();

        vboID = 0;
        vaoID = 0;
    }

}
