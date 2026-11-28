package raytracer;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import raytracer.core.LightSource;
import raytracer.core.Obj;
import raytracer.core.PerspectiveCamera;
import raytracer.core.Scene;
import raytracer.core.Trace;
import raytracer.core.def.SimpleAccelerator;
import raytracer.core.def.StandardScene;
import raytracer.math.Color;
import raytracer.math.Point;
import raytracer.math.Ray;
import raytracer.math.Vec3;
import raytracer.math.Vec4;

/**
 * Small helpers shared by the tests.
 */
public final class TestSupport {

    /** Tolerance for comparing floating point results. */
    public static final float EPS = 1e-4f;

    private TestSupport() {
    }

    /** Asserts that the first three components of a vector, point or color match. */
    public static void assertXyz(final float x, final float y, final float z, final Vec4<?, ?> actual) {
        assertAll(
                () -> assertEquals(x, actual.x(), EPS, "x of " + actual),
                () -> assertEquals(y, actual.y(), EPS, "y of " + actual),
                () -> assertEquals(z, actual.z(), EPS, "z of " + actual));
    }

    /** Asserts that two colors match channel by channel within the given tolerance. */
    public static void assertColor(final Color expected, final Color actual, final float tolerance) {
        assertAll(
                () -> assertEquals(expected.x(), actual.x(), tolerance, "red of " + actual),
                () -> assertEquals(expected.y(), actual.y(), tolerance, "green of " + actual),
                () -> assertEquals(expected.z(), actual.z(), tolerance, "blue of " + actual));
    }

    /** Creates a ray starting at {@code from} that points towards {@code towards}. */
    public static Ray ray(final Point from, final Point towards) {
        return new Ray(from, towards.sub(from).normalized());
    }

    /** Creates a scene containing the given objects and lights, looked at from (0, 0, -10). */
    public static Scene scene(final List<LightSource> lights, final Obj... objects) {
        final SimpleAccelerator accelerator = new SimpleAccelerator();
        for (final Obj object : objects)
            accelerator.add(object);
        final PerspectiveCamera camera = new PerspectiveCamera(new Point(0, 0, -10), Point.ORIGIN, Vec3.Y, 1, 4, 3);
        return new StandardScene(camera, lights, accelerator);
    }

    /** Traces a primary ray from {@code eye} towards {@code target} and returns the resulting color. */
    public static Color colorSeen(final Scene scene, final Point eye, final Point target) {
        return Trace.primary(scene, ray(eye, target)).shade();
    }
}
