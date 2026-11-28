package raytracer.core;

import java.awt.image.BufferedImage;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Renders a whole image in parallel: the image is cut into square tiles, a thread pool renders the
 * tiles independently, and every finished tile is reported, e.g. to show progress.
 */
public final class TiledRenderer {

    /** Edge length of a tile in pixels; tiles at the right and bottom border may be smaller */
    public static final int TILE_SIZE = 32;

    /** Gets notified about every finished tile, on the thread that called {@link TiledRenderer#render} */
    @FunctionalInterface
    public interface TileListener {
        void tileFinished(Renderer.Work tile, int finished, int total);
    }

    private TiledRenderer() {
    }

    /**
     * Renders the scene into a new image
     *
     * @param scene
     *            The scene to render
     * @param width
     *            The image width in pixels
     * @param height
     *            The image height in pixels
     * @param superSample
     *            The number of samples per pixel along each axis
     * @param threads
     *            The number of threads to render with
     * @param listener
     *            Notified about every finished tile
     * @return The rendered image
     * @throws IllegalStateException
     *             If rendering a tile fails
     * @throws InterruptedException
     *             If the calling thread is interrupted while waiting for tiles
     */
    public static BufferedImage render(final Scene scene, final int width, final int height, final int superSample,
            final int threads, final TileListener listener) throws InterruptedException {
        final Renderer renderer = new Renderer(scene, width, height, superSample);
        final BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        final ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            final CompletionService<Renderer.Work> tiles = new ExecutorCompletionService<>(pool);
            int total = 0;
            for (int y = 0; y < height; y += TILE_SIZE) {
                for (int x = 0; x < width; x += TILE_SIZE) {
                    tiles.submit(renderer.render(x, y, Math.min(TILE_SIZE, width - x), Math.min(TILE_SIZE, height - y)));
                    total++;
                }
            }

            // Tiles arrive in the order they finish, not in the order they were submitted
            for (int finished = 1; finished <= total; finished++) {
                final Renderer.Work tile = tiles.take().get();
                image.setRGB(tile.x, tile.y, tile.w, tile.h, tile.pixels, 0, tile.w);
                listener.tileFinished(tile, finished, total);
            }
            return image;
        } catch (final ExecutionException e) {
            throw new IllegalStateException("Rendering a tile failed: " + e.getCause(), e.getCause());
        } finally {
            // Without this the pool's threads would keep the JVM alive after rendering
            pool.shutdownNow();
        }
    }
}
