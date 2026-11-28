package raytracer.geom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static raytracer.TestSupport.assertXyz;

import org.junit.jupiter.api.Test;

import raytracer.math.Point;
import raytracer.math.Ray;
import raytracer.math.Vec3;

class BBoxTest {

    private final BBox unitCube = BBox.create(new Point(1, 1, 1), new Point(-1, -1, -1));

    @Test
    void createOrdersTheCorners() {
        assertXyz(-1, -1, -1, unitCube.getMin());
        assertXyz(1, 1, 1, unitCube.getMax());
    }

    @Test
    void rayThroughTheBoxHits() {
        assertTrue(unitCube.hit(new Ray(new Point(0, 0, -5), Vec3.Z), 0, Float.POSITIVE_INFINITY).hits());
    }

    @Test
    void rayPassingTheBoxMisses() {
        assertFalse(unitCube.hit(new Ray(new Point(0, 5, -5), Vec3.Z), 0, Float.POSITIVE_INFINITY).hits());
    }

    @Test
    void boxOutsideTheRayIntervalIsNotHit() {
        // The box starts 4 units along the ray, but only [0, 3] is searched
        assertFalse(unitCube.hit(new Ray(new Point(0, 0, -5), Vec3.Z), 0, 3).hits());
    }

    @Test
    void rayWithNegativeZeroDirectionComponentsStillHits() {
        // Vec3.Z.neg() is (-0.0, -0.0, -1). Since 1 / -0.0 is -infinity, -0.0 must count as negative
        assertTrue(unitCube.hit(new Ray(new Point(0, 0, 5), Vec3.Z.neg()), 0, Float.POSITIVE_INFINITY).hits());
    }

    @Test
    void surroundEnclosesBothBoxes() {
        final BBox other = BBox.create(new Point(2, 2, 2), new Point(3, 3, 3));
        final BBox both = BBox.surround(unitCube, other);

        assertXyz(-1, -1, -1, both.getMin());
        assertXyz(3, 3, 3, both.getMax());
    }

    @Test
    void emptyBoxIsTheNeutralElementOfSurround() {
        assertEquals(unitCube, BBox.surround(BBox.EMPTY, unitCube));
    }
}
