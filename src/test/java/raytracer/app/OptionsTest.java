package raytracer.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OptionsTest {

    @Test
    void defaultsShowTheShowcaseSceneInAWindow() {
        final Options options = Options.parse();

        assertEquals("showcase", options.scene());
        assertEquals(960, options.width());
        assertEquals(540, options.height());
        assertEquals(3, options.samples());
        assertEquals(Runtime.getRuntime().availableProcessors(), options.threads());
        assertNull(options.output());
        assertTrue(options.bvh());
        assertFalse(options.help());
    }

    @Test
    void parsesEveryOption() {
        final Options options = Options.parse("--scene", "classic", "--width", "640", "--height", "480",
                "--samples", "2", "--threads", "3", "--output", "renders/out.png", "--no-bvh");

        assertEquals(new Options("classic", 640, 480, 2, 3, Path.of("renders/out.png"), false, false), options);
    }

    @ParameterizedTest
    @ValueSource(strings = { "--help", "-h" })
    void recognisesHelp(final String flag) {
        assertTrue(Options.parse(flag).help());
    }

    @ParameterizedTest
    @ValueSource(strings = { "0", "-5", "1.5", "lots" })
    void numbersMustBePositiveWholeNumbers(final String value) {
        final IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> Options.parse("--width", value));
        assertTrue(error.getMessage().contains("--width"), error.getMessage());
    }

    @Test
    void optionWithoutItsValueIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Options.parse("--output"));
    }

    @Test
    void unknownOptionsAreRejected() {
        final IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> Options.parse("--colour", "red"));
        assertEquals("Unknown option: --colour", error.getMessage());
    }

    @Test
    void unknownScenesAreRejected() {
        final IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> Options.parse("--scene", "moon"));
        assertTrue(error.getMessage().contains("showcase, classic"), error.getMessage());
    }
}
