package raytracer.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import raytracer.core.def.SimpleAccelerator;
import raytracer.core.def.StandardObj;
import raytracer.core.def.StandardScene;
import raytracer.geom.GeomFactory;
import raytracer.math.Color;
import raytracer.math.Point;
import raytracer.math.Vec3;
import raytracer.shade.SingleColor;

class RendererTest {

    /** A narrow camera at (0, 0, -10) that sees the square [-2, 2] x [-1.5, 1.5] around the origin. */
    private final Camera camera = new PerspectiveCamera(new Point(0, 0, -10), Point.ORIGIN, Vec3.Y, 10, 4, 3);

    @Test
    void everyPixelShowsTheObjectThatFillsTheView() throws Exception {
        final SimpleAccelerator accelerator = new SimpleAccelerator();
        accelerator.add(new StandardObj(GeomFactory.createSphere(Point.ORIGIN, 5), new SingleColor(Color.RED)));
        final Renderer renderer = new Renderer(new StandardScene(camera, List.of(), accelerator), 8, 6, 2);

        final Renderer.Work work = renderer.render(0, 0, 8, 6).call();

        assertEquals(8 * 6, work.pixels.length);
        for (final int pixel : work.pixels)
            assertEquals(0xFF0000, pixel);
    }

    @Test
    void pixelsThatHitNothingShowTheBackground() throws Exception {
        final Scene empty = new StandardScene(camera, List.of(), new SimpleAccelerator());
        final Renderer renderer = new Renderer(empty, 8, 6, 1);

        final Renderer.Work work = renderer.render(4, 2, 4, 4).call();

        assertEquals(4, work.x);
        assertEquals(2, work.y);
        for (final int pixel : work.pixels)
            assertEquals(empty.getBackground().rgb(), pixel);
    }
}
