package raytracer.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    /** A wall in the plane z = 0 that is red left of the y axis and blue right of it. */
    private Scene redLeftBlueRight() {
        final Shader halves = (hit, trace) -> hit.getPoint().x() < 0 ? Color.RED : Color.BLUE;
        final SimpleAccelerator accelerator = new SimpleAccelerator();
        accelerator.add(new StandardObj(GeomFactory.createPlane(new Vec3(0, 0, -1), Point.ORIGIN), halves));
        return new StandardScene(camera, List.of(), accelerator);
    }

    @Test
    void samplesStayInsideTheirPixel() throws Exception {
        // Two pixels: the left one sees only the red half, the right one only the blue half
        final Renderer.Work work = new Renderer(redLeftBlueRight(), 2, 1, 4).render(0, 0, 2, 1).call();

        assertEquals(0xFF0000, work.pixels[0]);
        assertEquals(0x0000FF, work.pixels[1]);
    }

    @Test
    void pixelOnAnEdgeBlendsBothSides() throws Exception {
        // The middle one of three pixels sees half of each side
        final Renderer.Work work = new Renderer(redLeftBlueRight(), 3, 1, 4).render(0, 0, 3, 1).call();
        final Color middle = new Color((work.pixels[1] >> 16 & 0xFF) / 255f, 0, (work.pixels[1] & 0xFF) / 255f);

        assertTrue(middle.x() > 0.3f && middle.z() > 0.3f, "expected a mix of red and blue, got " + middle);
    }

    @Test
    void renderingIsReproducible() throws Exception {
        final Renderer renderer = new Renderer(redLeftBlueRight(), 16, 12, 3);

        assertArrayEquals(renderer.render(0, 0, 16, 12).call().pixels, renderer.render(0, 0, 16, 12).call().pixels);
    }
}
