package raytracer.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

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

    private Obj triangle(final Point a, final Point b, final Point c) {
        return new StandardObj(GeomFactory.createTriangle(a, b, c), shader);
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

                v 0 0 0
                v 1 0 0
                v 0 1 0
                vn 0 0 1
                f 1 2 3
                """;

        assertEquals(1, read(obj, 1, Vec3.ZERO).objects.size());
    }

    @Test
    void readsEveryFaceOfTheBunnyModel() throws Exception {
        final Recorder result = read(getClass().getResourceAsStream("/models/bunny.obj"), 1, Vec3.ZERO);

        assertEquals(4968, result.objects.size());
    }
}
