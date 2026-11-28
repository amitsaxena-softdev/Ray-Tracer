package raytracer.geom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static raytracer.TestSupport.EPS;
import static raytracer.TestSupport.assertXyz;

import org.junit.jupiter.api.Test;

import raytracer.core.Hit;
import raytracer.core.def.StandardObj;
import raytracer.math.Color;
import raytracer.math.Point;
import raytracer.math.Ray;
import raytracer.math.Vec3;
import raytracer.shade.SingleColor;

class PlaneTest {

    private final Primitive ground = GeomFactory.createPlane(Vec3.Y, Point.ORIGIN);

    private Hit hit(final Primitive plane, final Ray ray) {
        return plane.hit(ray, new StandardObj(plane, new SingleColor(Color.GRAY)), 0, Float.POSITIVE_INFINITY);
    }

    @Test
    void rayHitsThePlaneAtTheExpectedDistance() {
        final Hit hit = hit(ground, new Ray(new Point(0, 5, 0), new Vec3(0, -1, 0)));

        assertTrue(hit.hits());
        assertEquals(5f, hit.getParameter(), EPS);
        assertXyz(0, 0, 0, hit.getPoint());
        assertXyz(0, 1, 0, hit.getNormal());
    }

    @Test
    void rayParallelToThePlaneMisses() {
        assertFalse(hit(ground, new Ray(new Point(0, 5, 0), Vec3.X)).hits());
    }

    @Test
    void planeBehindTheRayIsNotHit() {
        assertFalse(hit(ground, new Ray(new Point(0, 5, 0), Vec3.Y)).hits());
    }

    @Test
    void planeCanBeSpannedByThreePoints() {
        final Primitive plane = GeomFactory.createPlane(new Point(0, 2, 0), new Point(1, 2, 0), new Point(0, 2, 1));
        final Hit hit = hit(plane, new Ray(new Point(0, 5, 0), new Vec3(0, -1, 0)));

        assertTrue(hit.hits());
        assertEquals(3f, hit.getParameter(), EPS);
    }

    @Test
    void lengthOfTheNormalDoesNotMoveThePlane() {
        final Primitive plane = GeomFactory.createPlane(new Vec3(0, 2, 0), new Point(0, 1, 0));
        final Hit hit = hit(plane, new Ray(Point.ORIGIN, Vec3.Y));

        assertTrue(hit.hits());
        assertEquals(1f, hit.getParameter(), EPS);
    }

    @Test
    void rayWithNegativeZeroDirectionComponentsHitsThePlane() {
        // Vec3.Y.neg() is (-0.0, -1, -0.0), which used to miss every bounding box
        assertTrue(hit(ground, new Ray(new Point(0, 5, 0), Vec3.Y.neg())).hits());
    }
}
