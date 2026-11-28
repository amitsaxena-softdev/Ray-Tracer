package raytracer.core;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import raytracer.core.def.Accelerator;
import raytracer.core.def.StandardObj;
import raytracer.geom.GeomFactory;
import raytracer.math.Point;
import raytracer.math.Vec3;

/**
 * Represents a model file reader for the Wavefront OBJ format.
 * <p>
 * Reads vertex positions ({@code v}) and faces ({@code f}). Faces may reference texture
 * coordinates and normals ({@code 1/2/3}, {@code 1//3}, {@code 1/2}), may use negative indices
 * that count back from the last vertex, and may have more than three vertices, in which case they
 * are split into triangles. All other statements (normals, texture coordinates, groups,
 * materials, ...) are ignored.
 */
public final class OBJReader {

    private OBJReader() {
    }

    /**
     * Reads an OBJ file and uses the given shader for all triangles. While
     * loading the triangles they are inserted into the given acceleration
     * structure accelerator.
     *
     * @param filename
     *            The file to read the data from
     * @param accelerator
     *            The target acceleration structure
     * @param shader
     *            The shader which is used by all triangles
     * @param scale
     *            The scale factor which is responsible for scaling the model
     * @param translate
     *            A vector representing the translation coordinate with which
     *            all coordinates have to be translated
     * @throws IllegalArgumentException
     *             If the filename is null or the empty string, the accelerator
     *             is null, the shader is null, the translate vector is null,
     *             the translate vector is not finite or scale does not
     *             represent a legal (finite) floating point number, or if the
     *             file contains malformed data
     * @throws IOException
     *             If the file cannot be found or read
     */
    public static void read(final String filename, final Accelerator accelerator, final Shader shader,
            final float scale, final Vec3 translate) throws IOException {
        if (filename == null || filename.isEmpty())
            throw new IllegalArgumentException("The filename must not be null or empty");
        checkArguments(accelerator, shader, scale, translate);

        try (InputStream in = new BufferedInputStream(new FileInputStream(filename))) {
            read(in, accelerator, shader, scale, translate);
        }
    }

    /**
     * Reads an OBJ file and uses the given shader for all triangles. While
     * loading the triangles they are inserted into the given acceleration
     * structure accelerator. The stream is not closed.
     *
     * @param in
     *            The InputStream of the data to be read.
     * @param accelerator
     *            The target acceleration structure
     * @param shader
     *            The shader which is used by all triangles
     * @param scale
     *            The scale factor which is responsible for scaling the model
     * @param translate
     *            A vector representing the translation coordinate with which
     *            all coordinates have to be translated
     * @throws IllegalArgumentException
     *             If the InputStream is null, the accelerator
     *             is null, the shader is null, the translate vector is null,
     *             the translate vector is not finite or scale does not
     *             represent a legal (finite) floating point number, or if the
     *             data is malformed
     * @throws IOException
     *             If the data cannot be read
     */
    public static void read(final InputStream in, final Accelerator accelerator, final Shader shader,
            final float scale, final Vec3 translate) throws IOException {
        if (in == null)
            throw new IllegalArgumentException("The input stream must not be null");
        checkArguments(accelerator, shader, scale, translate);

        final BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        final List<Point> vertices = new ArrayList<>();
        int lineNumber = 0;
        String line;
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            final String[] tokens = line.trim().split("\\s+");
            switch (tokens[0]) {
                case "v" -> vertices.add(parseVertex(tokens, scale, translate, lineNumber));
                case "f" -> addFace(tokens, vertices, accelerator, shader, lineNumber);
                default -> {
                    // comments, blank lines and statements we do not need
                }
            }
        }
    }

    private static void checkArguments(final Accelerator accelerator, final Shader shader, final float scale,
            final Vec3 translate) {
        if (accelerator == null)
            throw new IllegalArgumentException("The accelerator must not be null");
        if (shader == null)
            throw new IllegalArgumentException("The shader must not be null");
        if (!Float.isFinite(scale))
            throw new IllegalArgumentException("The scale must be a finite number, but was " + scale);
        if (translate == null || !translate.isFinite())
            throw new IllegalArgumentException("The translation must be a finite vector, but was " + translate);
    }

    /** Parses "v x y z" (an optional fourth coordinate w is ignored). */
    private static Point parseVertex(final String[] tokens, final float scale, final Vec3 translate,
            final int lineNumber) {
        if (tokens.length < 4)
            throw malformed(lineNumber, "a vertex needs x, y and z coordinates");
        return new Point(
                parseFloat(tokens[1], lineNumber) * scale + translate.x(),
                parseFloat(tokens[2], lineNumber) * scale + translate.y(),
                parseFloat(tokens[3], lineNumber) * scale + translate.z());
    }

    /** Parses "f v1 v2 v3 ..." and adds the face as a fan of triangles sharing the first vertex. */
    private static void addFace(final String[] tokens, final List<Point> vertices, final Accelerator accelerator,
            final Shader shader, final int lineNumber) {
        if (tokens.length < 4)
            throw malformed(lineNumber, "a face needs at least three vertices");

        final Point first = vertex(tokens[1], vertices, lineNumber);
        Point previous = vertex(tokens[2], vertices, lineNumber);
        for (int i = 3; i < tokens.length; i++) {
            final Point current = vertex(tokens[i], vertices, lineNumber);
            accelerator.add(new StandardObj(GeomFactory.createTriangle(first, previous, current), shader));
            previous = current;
        }
    }

    /** Resolves a face's vertex reference such as "7", "7/2", "7//3", "7/2/3" or "-1". */
    private static Point vertex(final String reference, final List<Point> vertices, final int lineNumber) {
        final int index = parseInt(reference.split("/", 2)[0], lineNumber);
        // OBJ counts from 1; negative indices count back from the most recently read vertex
        final int position = index > 0 ? index - 1 : vertices.size() + index;
        if (index == 0 || position < 0 || position >= vertices.size())
            throw malformed(lineNumber, "vertex " + index + " does not exist, only " + vertices.size()
                    + " vertices were read so far");
        return vertices.get(position);
    }

    private static float parseFloat(final String token, final int lineNumber) {
        try {
            return Float.parseFloat(token);
        } catch (final NumberFormatException e) {
            throw malformed(lineNumber, "'" + token + "' is not a number");
        }
    }

    private static int parseInt(final String token, final int lineNumber) {
        try {
            return Integer.parseInt(token);
        } catch (final NumberFormatException e) {
            throw malformed(lineNumber, "'" + token + "' is not a vertex index");
        }
    }

    private static IllegalArgumentException malformed(final int lineNumber, final String problem) {
        return new IllegalArgumentException("Malformed OBJ data on line " + lineNumber + ": " + problem);
    }
}
