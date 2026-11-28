package raytracer.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;

import raytracer.core.TiledRenderer;

class ScenesTest {

    private static BufferedImage render(final String scene, final boolean bvh) throws InterruptedException {
        return TiledRenderer.render(Scenes.create(scene, 16 / 9f, bvh), 96, 54, 1, 4, (tile, finished, total) -> { });
    }

    @ParameterizedTest
    @FieldSource("raytracer.app.Scenes#NAMES")
    void bvhRendersExactlyTheSameImageAsAPlainList(final String scene) throws Exception {
        final BufferedImage withBvh = render(scene, true);
        final BufferedImage withoutBvh = render(scene, false);

        for (int y = 0; y < withBvh.getHeight(); y++)
            for (int x = 0; x < withBvh.getWidth(); x++)
                assertEquals(withoutBvh.getRGB(x, y), withBvh.getRGB(x, y), "pixel " + x + ", " + y);
    }

    @ParameterizedTest
    @FieldSource("raytracer.app.Scenes#NAMES")
    void sceneShowsSomethingOtherThanItsBackground(final String scene) throws Exception {
        final BufferedImage image = render(scene, true);

        final Set<Integer> colors = new HashSet<>();
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++)
                colors.add(image.getRGB(x, y));
        assertTrue(colors.size() > 100, "expected a varied image, but found only " + colors.size() + " colors");
    }

    @Test
    void unknownSceneIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Scenes.create("moon", 1, true));
    }
}
