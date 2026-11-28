package raytracer.core.def;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static raytracer.TestSupport.EPS;

import org.junit.jupiter.api.Test;

import raytracer.core.Hit;
import raytracer.core.Obj;
import raytracer.geom.GeomFactory;
import raytracer.math.Color;
import raytracer.math.Point;
import raytracer.math.Ray;
import raytracer.math.Vec3;
import raytracer.shade.SingleColor;

class SimpleAcceleratorTest {

    private final Obj near = new StandardObj(GeomFactory.createSphere(new Point(0, 0, 5), 1), new SingleColor(Color.RED));
    private final Obj far = new StandardObj(GeomFactory.createSphere(new Point(0, 0, 10), 1), new SingleColor(Color.BLUE));
    private final Ray alongZ = new Ray(Point.ORIGIN, Vec3.Z);

    @Test
    void returnsTheNearestHitRegardlessOfInsertionOrder() {
        for (final Obj[] order : new Obj[][] { { near, far }, { far, near } }) {
            final SimpleAccelerator accelerator = new SimpleAccelerator();
            accelerator.add(order[0]);
            accelerator.add(order[1]);

            final Hit hit = accelerator.hit(alongZ, null, 0, Float.POSITIVE_INFINITY);

            assertTrue(hit.hits());
            assertEquals(4f, hit.getParameter(), EPS);
            assertEquals(near, hit.get());
        }
    }

    @Test
    void reportsAMissWhenNothingIsHit() {
        final SimpleAccelerator accelerator = new SimpleAccelerator();
        accelerator.add(near);

        assertFalse(accelerator.hit(new Ray(Point.ORIGIN, Vec3.Y), null, 0, Float.POSITIVE_INFINITY).hits());
    }
}
