package raytracer.shade;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static raytracer.TestSupport.assertColor;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import raytracer.TestSupport;
import raytracer.core.Obj;
import raytracer.core.Scene;
import raytracer.core.Shader;
import raytracer.core.Trace;
import raytracer.core.def.StandardObj;
import raytracer.geom.GeomFactory;
import raytracer.math.Color;
import raytracer.math.Point;
import raytracer.math.Vec3;

class MirrorTest {

    /** The eye sits between a mirror at z = 0 and a wall at z = -20 behind it. */
    private static final Point EYE = new Point(0, 0, -10);

    private static Obj mirrorAtZero(final Shader shader) {
        return new StandardObj(GeomFactory.createPlane(new Vec3(0, 0, -1), Point.ORIGIN), shader);
    }

    private static Obj wallBehindTheEye(final Shader shader) {
        return new StandardObj(GeomFactory.createPlane(new Vec3(0, 0, 1), new Point(0, 0, -20)), shader);
    }

    private static Color seenInTheMirror(final float reflectivity) {
        final Obj mirror = mirrorAtZero(ShaderFactory.createMirror(new SingleColor(Color.BLUE), reflectivity));
        final Scene scene = TestSupport.scene(List.of(), mirror, wallBehindTheEye(new SingleColor(Color.RED)));
        return TestSupport.colorSeen(scene, EYE, Point.ORIGIN);
    }

    @Test
    void perfectMirrorShowsWhatIsInFrontOfIt() {
        assertColor(Color.RED, seenInTheMirror(1), 1e-3f);
    }

    @Test
    void reflectivityBlendsTheSurfaceColorWithTheReflection() {
        assertColor(new Color(0.25f, 0, 0.75f), seenInTheMirror(0.25f), 1e-3f);
    }

    @Test
    void zeroReflectivityShowsOnlyTheSurface() {
        assertColor(Color.BLUE, seenInTheMirror(0), 1e-3f);
    }

    @Test
    void raysBouncingBetweenTwoMirrorsStopAfterTheMaximumDepth() {
        // Two half-mirrors facing each other: every bounce adds half as much white as the one before,
        // until the ray reaches Trace.DEPTH and contributes black. Without that limit it would never end.
        final Shader halfMirror = ShaderFactory.createMirror(new SingleColor(Color.WHITE), 0.5f);
        final Scene scene = TestSupport.scene(List.of(), mirrorAtZero(halfMirror), wallBehindTheEye(halfMirror));

        final float expected = 1 - (float) Math.pow(0.5, Trace.DEPTH + 1);
        assertColor(new Color(expected, expected, expected), TestSupport.colorSeen(scene, EYE, Point.ORIGIN), 1e-3f);
    }

    @Test
    void factoryRejectsAMissingInnerShader() {
        assertThrows(IllegalArgumentException.class, () -> ShaderFactory.createMirror(null, 0.5f));
    }

    @ParameterizedTest
    @ValueSource(floats = { -0.1f, 1.1f, Float.NaN })
    void factoryRejectsReflectivityOutsideZeroToOne(final float invalid) {
        assertThrows(IllegalArgumentException.class,
                () -> ShaderFactory.createMirror(new SingleColor(Color.WHITE), invalid));
    }
}
