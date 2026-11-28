package raytracer.core;

import java.util.Random;
import java.util.concurrent.Callable;

import raytracer.math.Color;

/**
 * The renderer for this project which renders a scene into an image
 */
public class Renderer {

    private final Scene scene;
    private final Camera cam;
    private final int superSample;
    private final float dx, dy;

    /**
     * Creates a new renderer
     *
     * @param scene
     *            The scene to render
     * @param xRes
     *            The X target resolution to render the image with
     * @param yRes
     *            The Y target resolution to render the image with
     * @param superSample
     *            The number of samples per pixel along each axis, so every
     *            pixel averages superSample x superSample rays
     */
    public Renderer(final Scene scene, final int xRes, final int yRes, final int superSample) {
        this.scene = scene;
        this.cam = scene.getCamera();
        this.superSample = superSample;
        this.dx = 1.0f / xRes;
        this.dy = 1.0f / yRes;
    }

    /**
     * Represents a work instance containing data to compute a part of an image.
     * The idea of the work class is to split the actual rendering task into
     * work instances which can be handled in parallel.
     */
    public static class Work {

        public final int[] pixels;
        public final int x, y, w, h;

        public Work(final int x, final int y, final int w, final int h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.pixels = new int[w * h];
        }
    }

    /**
     * Returns a Callable<Work> object which describes the callable task for the
     * given parameters
     *
     * @param sx
     *            The x point to start
     * @param sy
     *            The y point to start
     * @param w
     *            The width to use
     * @param h
     *            The height to use
     * @return Callable<Work> object which describes the callable task
     */
    public Callable<Work> render(final int sx, final int sy, final int w, final int h) {
        return () -> {
            final Work work = new Work(sx, sy, w, h);
            // Seeded by the tile's position, so rendering a tile always gives the same pixels
            final Random random = new Random(((long) sx << 32) ^ sy);
            int ofs = 0;
            for (int y = sy; y < sy + h; y++) {
                for (int x = sx; x < sx + w; x++) {
                    // Split the pixel into superSample x superSample cells and send one ray through a
                    // random point of each cell (stratified sampling). This smooths edges like a regular
                    // grid of samples would, but without its moire patterns on fine details.
                    Color res = Color.BLACK;
                    int n = 0;
                    for (int j = 0; j < superSample; j++) {
                        for (int i = 0; i < superSample; i++) {
                            final float u = (x + (i + offset(random)) / superSample) * dx;
                            final float v = (y + (j + offset(random)) / superSample) * dy;
                            res = res.avg(Trace.primary(scene, cam.cast(u, v)).shade(), n++);
                        }
                    }
                    work.pixels[ofs++] = res.rgb();
                }
            }
            return work;
        };
    }

    /** Position of a sample inside its cell: the centre for a single sample, random otherwise */
    private float offset(final Random random) {
        return superSample == 1 ? 0.5f : random.nextFloat();
    }

}
