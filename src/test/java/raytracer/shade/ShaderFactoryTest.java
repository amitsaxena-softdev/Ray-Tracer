package raytracer.shade;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import raytracer.core.Shader;
import raytracer.math.Color;

class ShaderFactoryTest {

    private final Shader red = new SingleColor(Color.RED);
    private final Shader blue = new SingleColor(Color.BLUE);

    @Test
    void phongRejectsMissingInnerShaderOrAmbientColor() {
        assertThrows(IllegalArgumentException.class, () -> ShaderFactory.createPhong(null, Color.WHITE, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> ShaderFactory.createPhong(red, null, 1, 1, 1));
    }

    @ParameterizedTest
    @ValueSource(floats = { -1f, Float.NaN, Float.POSITIVE_INFINITY })
    void phongRejectsInvalidCoefficients(final float invalid) {
        assertThrows(IllegalArgumentException.class, () -> ShaderFactory.createPhong(red, Color.WHITE, invalid, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> ShaderFactory.createPhong(red, Color.WHITE, 1, invalid, 1));
        assertThrows(IllegalArgumentException.class, () -> ShaderFactory.createPhong(red, Color.WHITE, 1, 1, invalid));
    }

    @Test
    void checkerBoardRejectsMissingShaders() {
        assertThrows(IllegalArgumentException.class, () -> ShaderFactory.createCheckerBoard(null, blue, 1));
        assertThrows(IllegalArgumentException.class, () -> ShaderFactory.createCheckerBoard(red, null, 1));
    }

    @ParameterizedTest
    @ValueSource(floats = { -1f, Float.NaN, Float.POSITIVE_INFINITY })
    void checkerBoardRejectsInvalidTileSizes(final float invalid) {
        assertThrows(IllegalArgumentException.class, () -> ShaderFactory.createCheckerBoard(red, blue, invalid));
    }

    @Test
    void checkerBoardRejectsZeroTileSize() {
        assertThrows(UnsupportedOperationException.class, () -> ShaderFactory.createCheckerBoard(red, blue, 0));
    }
}
