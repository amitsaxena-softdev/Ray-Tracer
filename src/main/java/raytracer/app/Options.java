package raytracer.app;

import java.nio.file.Path;

/**
 * The command line options of the ray tracer.
 *
 * @param scene   name of the scene to render, see {@link Scenes#NAMES}
 * @param width   image width in pixels
 * @param height  image height in pixels
 * @param samples anti-aliasing: every pixel averages samples x samples rays
 * @param threads number of render threads
 * @param output  PNG file to write, or null to show the image in a window
 * @param bvh     whether the bunny model goes into a BVH or a plain list
 * @param help    whether to print the usage instead of rendering
 */
record Options(String scene, int width, int height, int samples, int threads, Path output, boolean bvh,
        boolean help) {

    static final String USAGE = """
            Usage: ray-tracer [options]

              --scene NAME     scene to render: showcase (default) or classic
              --width PIXELS   image width (default 960)
              --height PIXELS  image height (default 540)
              --samples N      anti-aliasing with N x N rays per pixel (default 3)
              --threads N      number of render threads (default: all CPU cores)
              --output FILE    save the image as a PNG file instead of showing a window
              --no-bvh         use a plain list instead of a BVH for the bunny, to compare the speed
              --help           show this help
            """;

    /**
     * Parses command line arguments such as {@code --width 1280 --height 720 --output render.png}.
     *
     * @throws IllegalArgumentException
     *             If an option is unknown, misses its value or has an invalid value
     */
    static Options parse(final String... args) {
        String scene = Scenes.NAMES.get(0);
        int width = 960;
        int height = 540;
        int samples = 3;
        int threads = Runtime.getRuntime().availableProcessors();
        Path output = null;
        boolean bvh = true;
        boolean help = false;

        for (int i = 0; i < args.length; i++) {
            final String option = args[i];
            switch (option) {
                case "--scene" -> scene = sceneName(valueOf(args, ++i, option));
                case "--width" -> width = positiveNumber(valueOf(args, ++i, option), option);
                case "--height" -> height = positiveNumber(valueOf(args, ++i, option), option);
                case "--samples" -> samples = positiveNumber(valueOf(args, ++i, option), option);
                case "--threads" -> threads = positiveNumber(valueOf(args, ++i, option), option);
                case "--output" -> output = Path.of(valueOf(args, ++i, option));
                case "--no-bvh" -> bvh = false;
                case "--help", "-h" -> help = true;
                default -> throw new IllegalArgumentException("Unknown option: " + option);
            }
        }
        return new Options(scene, width, height, samples, threads, output, bvh, help);
    }

    private static String valueOf(final String[] args, final int index, final String option) {
        if (index >= args.length)
            throw new IllegalArgumentException(option + " needs a value");
        return args[index];
    }

    private static int positiveNumber(final String value, final String option) {
        try {
            final int number = Integer.parseInt(value);
            if (number > 0)
                return number;
        } catch (final NumberFormatException e) {
            // reported below, like any other invalid value
        }
        throw new IllegalArgumentException(option + " needs a positive whole number, but got '" + value + "'");
    }

    private static String sceneName(final String name) {
        if (!Scenes.NAMES.contains(name))
            throw new IllegalArgumentException("Unknown scene '" + name + "', choose one of " + String.join(", ", Scenes.NAMES));
        return name;
    }
}
