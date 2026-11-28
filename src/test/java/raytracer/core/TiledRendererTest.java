package raytracer.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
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

class TiledRendererTest {

    /** A narrow camera at (0, 0, -10) that sees the square [-2, 2] x [-1.5, 1.5] around the origin. */
    private final Camera camera = new PerspectiveCamera(new Point(0, 0, -10), Point.ORIGIN, Vec3.Y, 10, 4, 3);

    private Scene sceneWith(final Obj... objects) {
        final SimpleAccelerator accelerator = new SimpleAccelerator();
        for (final Obj object : objects)
            accelerator.add(object);
        return new StandardScene(camera, List.of(), accelerator);
    }

    private Obj sphere(final float x, final float radius, final Shader shader) {
        return new StandardObj(GeomFactory.createSphere(new Point(x, 0, 0), radius), shader);
    }

    @Test
    void rendersImagesWhoseSizeIsNotAMultipleOfTheTileSize() throws Exception {
        // 70 x 45 pixels, so the tiles in the last column and row are cut off
        final Scene scene = sceneWith(sphere(0, 5, new SingleColor(Color.RED)));

        final BufferedImage image = TiledRenderer.render(scene, 70, 45, 1, 4, (tile, finished, total) -> { });

        assertEquals(70, image.getWidth());
        assertEquals(45, image.getHeight());
        for (int y = 0; y < 45; y++)
            for (int x = 0; x < 70; x++)
                assertEquals(0xFF0000, image.getRGB(x, y) & 0xFFFFFF, "pixel " + x + ", " + y);
    }

    @Test
    void reportsEveryTileExactlyOnce() throws Exception {
        final List<Integer> finishedCounts = new ArrayList<>();
        final int[] coveredPixels = { 0 };

        TiledRenderer.render(sceneWith(), 70, 45, 1, 4, (tile, finished, total) -> {
            assertEquals(6, total); // 3 x 2 tiles of at most 32 x 32 pixels
            finishedCounts.add(finished);
            coveredPixels[0] += tile.w * tile.h;
        });

        assertEquals(List.of(1, 2, 3, 4, 5, 6), finishedCounts);
        assertEquals(70 * 45, coveredPixels[0]);
    }

    @Test
    void imageDoesNotDependOnTheNumberOfThreads() throws Exception {
        // Edges with anti-aliasing, so the random sample positions matter
        final Scene scene = sceneWith(sphere(-1, 0.8f, new SingleColor(Color.RED)), sphere(1, 0.5f, new SingleColor(Color.BLUE)));

        final BufferedImage singleThreaded = TiledRenderer.render(scene, 80, 60, 3, 1, (tile, finished, total) -> { });
        final BufferedImage multiThreaded = TiledRenderer.render(scene, 80, 60, 3, 8, (tile, finished, total) -> { });

        for (int y = 0; y < 60; y++)
            for (int x = 0; x < 80; x++)
                assertEquals(singleThreaded.getRGB(x, y), multiThreaded.getRGB(x, y), "pixel " + x + ", " + y);
    }

    @Test
    void failingTileFailsTheWholeRender() {
        final Shader broken = (hit, trace) -> {
            throw new IllegalArgumentException("broken shader");
        };
        final Scene scene = sceneWith(sphere(0, 5, broken));

        final IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> TiledRenderer.render(scene, 64, 64, 1, 2, (tile, finished, total) -> { }));
        assertEquals("broken shader", failure.getCause().getMessage());
    }
}
