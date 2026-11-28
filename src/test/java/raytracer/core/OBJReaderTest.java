package raytracer.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import raytracer.core.def.Accelerator;
import raytracer.core.def.StandardObj;
import raytracer.geom.BBox;
import raytracer.geom.GeomFactory;
import raytracer.math.Color;
import raytracer.math.Point;
import raytracer.math.Ray;
import raytracer.math.Vec3;
import raytracer.shade.SingleColor;

class OBJReaderTest {

    /** Three vertices spanning the triangle returned by {@link #unitTriangle()}. */
    private static final String TRIANGLE_VERTICES = "v 0 0 0\nv 1 0 0\nv 0 1 0\n";

    private final Shader shader = new SingleColor(Color.GRAY);

    /** Records everything the reader adds, so the tests can inspect it. */
    private static final class Recorder extends Accelerator {
        final List<Obj> objects = new ArrayList<>();

        @Override
        public void add(final Obj prim) {
            objects.add(prim);
        }

        @Override
        public BBox bbox() {
            return BBox.INF;
        }

        @Override
        public Hit hit(final Ray ray, final Obj obj, final float tmin, final float tmax) {
            return Hit.No.get();
        }
    }

    private Recorder read(final InputStream in, final float scale, final Vec3 translate) throws Exception {
        final Recorder recorder = new Recorder();
        OBJReader.read(in, recorder, shader, scale, translate);
        return recorder;
    }

    private Recorder read(final String objText, final float scale, final Vec3 translate) throws Exception {
        return read(new ByteArrayInputStream(objText.getBytes(StandardCharsets.UTF_8)), scale, translate);
    }

    private Recorder read(final String objText) throws Exception {
        return read(objText, 1, Vec3.ZERO);
    }

    private Obj triangle(final Point a, final Point b, final Point c) {
        return new StandardObj(GeomFactory.createTriangle(a, b, c), shader);
    }

    private Obj unitTriangle() {
        return triangle(new Point(0, 0, 0), new Point(1, 0, 0), new Point(0, 1, 0));
    }

    @Test
    void readsTheBundledSingleTriangleModel() throws Exception {
        final InputStream model = getClass().getResourceAsStream("/models/simple.obj");
        assertNotNull(model, "simple.obj should be on the classpath");

        final Recorder result = read(model, 1, Vec3.ZERO);

        assertEquals(List.of(triangle(new Point(-1, 0, -1), new Point(1, 0, -1), new Point(-1, 0, 1))), result.objects);
    }

    @Test
    void scalesVerticesBeforeTranslatingThem() throws Exception {
        final Recorder result = read("v 1 0 0\nv 0 1 0\nv 0 0 1\nf 1 2 3\n", 2, new Vec3(1, 1, 1));

        assertEquals(List.of(triangle(new Point(3, 1, 1), new Point(1, 3, 1), new Point(1, 1, 3))), result.objects);
    }

    @Test
    void ignoresCommentsBlankLinesAndUnsupportedStatements() throws Exception {
        final String obj = """
                # a comment

                o bunny
                v 0 0 0
                v 1 0 0
                v 0 1 0
                vn 0 0 1
                s off
                f 1 2 3
                """;

        assertEquals(List.of(unitTriangle()), read(obj).objects);
    }

    @Test
    void readsEveryFaceOfTheBunnyModel() throws Exception {
        final Recorder result = read(getClass().getResourceAsStream("/models/bunny.obj"), 1, Vec3.ZERO);

        assertEquals(4968, result.objects.size());
    }

    @Test
    void toleratesExtraWhitespaceTabsAndWindowsLineEndings() throws Exception {
        final Recorder result = read("v  0 0 0\r\nv\t1 0 0\r\n  v 0 1 0  \r\nf 1   2\t3\r\n");

        assertEquals(List.of(unitTriangle()), result.objects);
    }

    @ParameterizedTest
    @ValueSource(strings = { "f 1/1 2/2 3/3", "f 1//1 2//2 3//3", "f 1/1/1 2/2/2 3/3/3" })
    void readsFacesThatAlsoReferenceTextureCoordinatesAndNormals(final String face) throws Exception {
        final String textureCoordinatesAndNormals = "vt 0 0\nvt 1 0\nvt 0 1\nvn 0 0 1\nvn 0 0 1\nvn 0 0 1\n";

        final Recorder result = read(TRIANGLE_VERTICES + textureCoordinatesAndNormals + face + "\n");

        assertEquals(List.of(unitTriangle()), result.objects);
    }

    @Test
    void splitsPolygonsIntoTriangles() throws Exception {
        final Recorder result = read("v 0 0 0\nv 1 0 0\nv 1 1 0\nv 0 1 0\nf 1 2 3 4\n");

        final Point a = new Point(0, 0, 0), b = new Point(1, 0, 0), c = new Point(1, 1, 0), d = new Point(0, 1, 0);
        assertEquals(List.of(triangle(a, b, c), triangle(a, c, d)), result.objects);
    }

    @Test
    void resolvesNegativeIndicesRelativeToTheLastVertex() throws Exception {
        assertEquals(List.of(unitTriangle()), read(TRIANGLE_VERTICES + "f -3 -2 -1\n").objects);
    }

    @Test
    void reportsTheLineOfMalformedData() {
        final IllegalArgumentException missingCoordinate = assertThrows(IllegalArgumentException.class,
                () -> read("v 0 0 0\nv 1 0\n"));
        assertTrue(missingCoordinate.getMessage().contains("line 2"), missingCoordinate.getMessage());

        final IllegalArgumentException unknownVertex = assertThrows(IllegalArgumentException.class,
                () -> read(TRIANGLE_VERTICES + "f 1 2 7\n"));
        assertTrue(unknownVertex.getMessage().contains("line 4"), unknownVertex.getMessage());
    }

    @Test
    void rejectsInvalidArguments() {
        final InputStream in = new ByteArrayInputStream(new byte[0]);
        final Recorder target = new Recorder();

        assertThrows(IllegalArgumentException.class, () -> OBJReader.read((InputStream) null, target, shader, 1, Vec3.ZERO));
        assertThrows(IllegalArgumentException.class, () -> OBJReader.read(in, null, shader, 1, Vec3.ZERO));
        assertThrows(IllegalArgumentException.class, () -> OBJReader.read(in, target, null, 1, Vec3.ZERO));
        assertThrows(IllegalArgumentException.class, () -> OBJReader.read(in, target, shader, Float.NaN, Vec3.ZERO));
        assertThrows(IllegalArgumentException.class, () -> OBJReader.read(in, target, shader, Float.POSITIVE_INFINITY, Vec3.ZERO));
        assertThrows(IllegalArgumentException.class, () -> OBJReader.read(in, target, shader, 1, null));
        assertThrows(IllegalArgumentException.class, () -> OBJReader.read(in, target, shader, 1, Vec3.INF));
    }

    @Test
    void readsAFileFromDisk(@TempDir final Path dir) throws Exception {
        final Path file = dir.resolve("triangle.obj");
        Files.writeString(file, TRIANGLE_VERTICES + "f 1 2 3\n");
        final Recorder target = new Recorder();

        OBJReader.read(file.toString(), target, shader, 1, Vec3.ZERO);

        assertEquals(List.of(unitTriangle()), target.objects);
    }

    @Test
    void rejectsMissingOrEmptyFileNames() {
        final Recorder target = new Recorder();

        assertThrows(IllegalArgumentException.class, () -> OBJReader.read((String) null, target, shader, 1, Vec3.ZERO));
        // A new (non-interned) empty string, which a reference comparison with "" would miss
        assertThrows(IllegalArgumentException.class, () -> OBJReader.read(new String(""), target, shader, 1, Vec3.ZERO));
        assertThrows(FileNotFoundException.class, () -> OBJReader.read("does-not-exist.obj", target, shader, 1, Vec3.ZERO));
    }
}
