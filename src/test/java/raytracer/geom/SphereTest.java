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

class SphereTest {

    private final Primitive sphere = GeomFactory.createSphere(new Point(0, 0, 5), 1);
    private final StandardObj obj = new StandardObj(sphere, new SingleColor(Color.GRAY));

    private Hit hit(final Ray ray, final float tmax) {
        return sphere.hit(ray, obj, 0, tmax);
    }

    @Test
    void rayHitsTheNearSideOfTheSphere() {
        final Hit hit = hit(new Ray(Point.ORIGIN, Vec3.Z), Float.POSITIVE_INFINITY);

        assertTrue(hit.hits());
        assertEquals(4f, hit.getParameter(), EPS);
        assertXyz(0, 0, 4, hit.getPoint());
        assertXyz(0, 0, -1, hit.getNormal());
    }

    @Test
    void rayPassingBesideTheSphereMisses() {
        assertFalse(hit(new Ray(new Point(0, 2, 0), Vec3.Z), Float.POSITIVE_INFINITY).hits());
    }

    @Test
    void sphereBehindTheRayIsNotHit() {
        assertFalse(hit(new Ray(Point.ORIGIN, new Vec3(0, 0, -1)), Float.POSITIVE_INFINITY).hits());
    }

    @Test
    void hitsFurtherAwayThanTmaxAreIgnored() {
        assertFalse(hit(new Ray(Point.ORIGIN, Vec3.Z), 3).hits());
    }

    @Test
    void rayStartingInsideTheSphereHitsItsFarSide() {
        final Hit hit = hit(new Ray(new Point(0, 0, 5), Vec3.Z), Float.POSITIVE_INFINITY);

        assertTrue(hit.hits());
        assertEquals(1f, hit.getParameter(), EPS);
        assertXyz(0, 0, 1, hit.getNormal());
    }

    @Test
    void nearIntersectionBeforeTminIsSkippedForTheFarOne() {
        final Hit hit = sphere.hit(new Ray(Point.ORIGIN, Vec3.Z), obj, 4.5f, Float.POSITIVE_INFINITY);

        assertTrue(hit.hits());
        assertEquals(6f, hit.getParameter(), EPS);
    }

    @Test
    void boundingBoxEnclosesTheSphere() {
        assertXyz(-1, -1, 4, sphere.bbox().getMin());
        assertXyz(1, 1, 6, sphere.bbox().getMax());
    }
}
