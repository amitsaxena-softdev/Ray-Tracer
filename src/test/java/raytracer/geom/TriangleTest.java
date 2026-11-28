package raytracer.geom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

class TriangleTest {

    /** A triangle in the plane z = 5 that contains the z axis. */
    private final Primitive triangle = GeomFactory.createTriangle(
            new Point(-1, -1, 5), new Point(1, -1, 5), new Point(0, 1, 5));

    private Hit hit(final Ray ray) {
        return triangle.hit(ray, new StandardObj(triangle, new SingleColor(Color.GRAY)), 0, Float.POSITIVE_INFINITY);
    }

    @Test
    void rayThroughTheInteriorHits() {
        final Hit hit = hit(new Ray(Point.ORIGIN, Vec3.Z));

        assertTrue(hit.hits());
        assertEquals(5f, hit.getParameter(), EPS);
        assertEquals(5f, hit.getPoint().z(), 1e-3f);
        assertXyz(0, 0, -1, hit.getNormal());
    }

    @Test
    void uvAreTheBarycentricCoordinatesOfTheHitPoint() {
        // (0, 0, 5) = a + 0.25 * (b - a) + 0.5 * (c - a)
        final Hit hit = hit(new Ray(Point.ORIGIN, Vec3.Z));

        assertTrue(hit.hits());
        assertEquals(0.25f, hit.getUV().x(), EPS);
        assertEquals(0.5f, hit.getUV().y(), EPS);
    }

    @Test
    void rayOutsideTheTriangleMisses() {
        assertFalse(hit(new Ray(new Point(2, 2, 0), Vec3.Z)).hits());
    }

    @Test
    void rayParallelToTheTriangleMisses() {
        assertFalse(hit(new Ray(new Point(-5, 0, 5), Vec3.X)).hits());
    }

    @Test
    void triangleBehindTheRayIsNotHit() {
        assertFalse(hit(new Ray(Point.ORIGIN, new Vec3(0, 0, -1))).hits());
    }

    @Test
    void hitsFurtherAwayThanTmaxAreIgnored() {
        // The tilted triangle's bounding box overlaps the search interval [0, 2], but the ray hits it at 5
        final Primitive tilted = GeomFactory.createTriangle(new Point(-1, -1, 1), new Point(1, -1, 1), new Point(0, 1, 9));
        final Hit hit = tilted.hit(new Ray(Point.ORIGIN, Vec3.Z), new StandardObj(tilted, new SingleColor(Color.GRAY)), 0, 2);

        assertFalse(hit.hits());
    }

    @Test
    void hitPointLiesExactlyOnTheTriangle() {
        final Hit hit = hit(new Ray(Point.ORIGIN, Vec3.Z));

        assertTrue(hit.hits());
        assertEquals(5f, hit.getPoint().z(), 1e-6f);
    }

    @Test
    void hitDetailsCanBeReadWithoutCallingHitsFirst() {
        // Hits are computed lazily: reading a detail must trigger the computation instead of returning 0
        assertEquals(5f, hit(new Ray(Point.ORIGIN, Vec3.Z)).getParameter(), EPS);
    }

    @Test
    void readingTheDetailsOfAMissIsRejected() {
        // Inside the triangle's bounding box, but outside the triangle itself
        final Hit miss = hit(new Ray(new Point(0.9f, 0.9f, 0), Vec3.Z));

        assertFalse(miss.hits());
        assertThrows(UnsupportedOperationException.class, miss::getParameter);
        assertThrows(UnsupportedOperationException.class, miss::getPoint);
    }
}
