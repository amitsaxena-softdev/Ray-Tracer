package raytracer.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.image.BufferedImage;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MainTest {

    @Test
    void rendersASceneIntoAPngFile(@TempDir final Path folder) throws Exception {
        // The output folder does not exist yet: Main creates it
        final Path file = folder.resolve("renders/classic.png");

        Main.main(new String[] { "--scene", "classic", "--width", "80", "--height", "60", "--samples", "1",
                "--output", file.toString() });

        final BufferedImage image = ImageIO.read(file.toFile());
        assertEquals(80, image.getWidth());
        assertEquals(60, image.getHeight());
    }
}
