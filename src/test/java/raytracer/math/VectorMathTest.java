package raytracer.math;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static raytracer.TestSupport.EPS;
import static raytracer.TestSupport.assertXyz;

import org.junit.jupiter.api.Test;

class VectorMathTest {

    @Test
    void crossProductOfXAndYIsZ() {
        assertXyz(0, 0, 1, Vec3.X.cross(Vec3.Y));
    }

    @Test
    void crossProductIsAntiCommutative() {
        assertXyz(0, 0, -1, Vec3.Y.cross(Vec3.X));
    }

    @Test
    void dotProductSumsComponentProducts() {
        assertEquals(32f, new Vec3(1, 2, 3).dot(new Vec3(4, 5, 6)), EPS);
    }

    @Test
    void normalizedVectorKeepsDirectionWithUnitLength() {
        final Vec3 n = new Vec3(3, 4, 0).normalized();
        assertXyz(0.6f, 0.8f, 0, n);
        assertEquals(1f, n.norm(), EPS);
    }

    @Test
    void reflectionMirrorsTheComponentAlongTheNormal() {
        assertXyz(1, 1, 0, new Vec3(1, -1, 0).reflect(Vec3.Y));
    }

    @Test
    void pointMinusPointIsTheVectorBetweenThem() {
        assertXyz(2, 3, 4, new Point(3, 4, 5).sub(new Point(1, 1, 1)));
    }

    @Test
    void pointPlusVectorIsATranslatedPoint() {
        final Point moved = new Point(1, 2, 3).add(new Vec3(1, 1, 1));
        assertXyz(2, 3, 4, moved);
    }

    @Test
    void componentWiseMinAndMax() {
        final Point a = new Point(1, 5, 3);
        final Point b = new Point(4, 2, 6);
        assertXyz(1, 2, 3, a.min(b));
        assertXyz(4, 5, 6, a.max(b));
    }
}
