package raytracer.app;

import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import raytracer.core.Scene;
import raytracer.core.TiledRenderer;

/**
 * Command line entry point: renders a scene into a window or a PNG file.
 *
 * <pre>
 * ./gradlew run                                   opens a window
 * ./gradlew run --args="--output render.png"      saves a PNG file
 * java -jar build/libs/ray-tracer.jar --help      lists all options
 * </pre>
 */
public final class Main {

    private Main() {
    }

    public static void main(final String[] args) throws InterruptedException {
        final Options options;
        try {
            options = Options.parse(args);
        } catch (final IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage() + System.lineSeparator());
            System.err.print(Options.USAGE);
            System.exit(2);
            return;
        }
        if (options.help()) {
            System.out.print(Options.USAGE);
            return;
        }
        if (options.output() == null && GraphicsEnvironment.isHeadless()) {
            System.err.println("Error: no display available. Use --output FILE to save the image as PNG instead.");
            System.exit(2);
        }

        System.out.printf("Rendering the %s scene: %d x %d pixels, %d rays per pixel, %d threads, %s%n",
                options.scene(), options.width(), options.height(), options.samples() * options.samples(),
                options.threads(), options.bvh() ? "BVH" : "no BVH");

        final RenderWindow window = options.output() == null
                ? RenderWindow.open("Ray Tracer", options.width(), options.height())
                : null;

        final long start = System.nanoTime();
        final Scene scene = Scenes.create(options.scene(), (float) options.width() / options.height(), options.bvh());
        final long sceneReady = System.nanoTime();
        final BufferedImage image = TiledRenderer.render(scene, options.width(), options.height(), options.samples(),
                options.threads(), (tile, finished, total) -> {
                    printProgress(finished, total);
                    if (window != null)
                        window.show(tile, finished, total);
                });
        final long done = System.nanoTime();

        final String summary = String.format("rendered in %.2f s", (done - sceneReady) / 1e9);
        System.out.printf("Scene built in %.2f s, %s%n", (sceneReady - start) / 1e9, summary);
        if (window != null)
            window.finish(summary);
        else
            save(image, options.output());
    }

    /** Prints the progress on a single, updating line. */
    private static void printProgress(final int finished, final int total) {
        final int percent = 100 * finished / total;
        if (finished == 1 || percent != 100 * (finished - 1) / total)
            System.out.printf("\rRendering... %3d%%", percent);
        if (finished == total)
            System.out.println();
    }

    private static void save(final BufferedImage image, final Path file) {
        try {
            final Path folder = file.toAbsolutePath().getParent();
            if (folder != null)
                Files.createDirectories(folder);
            ImageIO.write(image, "png", file.toFile());
            System.out.println("Saved " + file.toAbsolutePath());
        } catch (final IOException e) {
            System.err.println("Error: could not save " + file + ": " + e.getMessage());
            System.exit(1);
        }
    }
}
