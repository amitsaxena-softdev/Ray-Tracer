package raytracer.core;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static raytracer.TestSupport.assertXyz;

import org.junit.jupiter.api.Test;

import raytracer.math.Point;
import raytracer.math.Ray;
import raytracer.math.Vec3;

class PerspectiveCameraTest {

    private final Camera camera = new PerspectiveCamera(new Point(0, 0, -10), Point.ORIGIN, Vec3.Y, 1, 4, 3);

    @Test
    void rayThroughTheImageCentreLooksAtTheTarget() {
        final Ray ray = camera.cast(0.5f, 0.5f);
        assertXyz(0, 0, -10, ray.base());
        assertXyz(0, 0, 1, ray.dir());
    }

    @Test
    void imageCoordinatesStartAtTheTopLeft() {
        final Vec3 topLeft = camera.cast(0, 0).dir();
        final Vec3 bottomRight = camera.cast(1, 1).dir();
        assertTrue(topLeft.x() < 0 && topLeft.y() > 0, "top-left ray should point up and left: " + topLeft);
        assertTrue(bottomRight.x() > 0 && bottomRight.y() < 0, "bottom-right ray should point down and right: " + bottomRight);
    }
}
