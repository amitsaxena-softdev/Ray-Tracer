package raytracer.shade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static raytracer.TestSupport.assertColor;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import raytracer.TestSupport;
import raytracer.core.LightSource;
import raytracer.core.Obj;
import raytracer.core.Scene;
import raytracer.core.Shader;
import raytracer.core.def.PointLightSource;
import raytracer.core.def.StandardObj;
import raytracer.geom.GeomFactory;
import raytracer.math.Color;
import raytracer.math.Point;
import raytracer.math.Vec3;

class PhongTest {

    private static final Point EYE = new Point(0, 0, -10);
    private static final Color AMBIENT = new Color(0.1f, 0.1f, 0.1f);

    /** A large triangle in the plane z = 0 whose front side faces the eye. */
    private static Obj wall(final Shader shader) {
        return new StandardObj(GeomFactory.createTriangle(
                new Point(-100, -100, 0), new Point(300, -100, 0), new Point(-100, 300, 0)), shader);
    }

    private static Scene scene(final Point light, final Obj... objects) {
        final List<LightSource> lights = List.of(new PointLightSource(light, Color.WHITE));
        return TestSupport.scene(lights, objects);
    }

    @Test
    void surfaceFacingTheLightShowsItsFullDiffuseColor() {
        final Scene scene = scene(EYE, wall(ShaderFactory.createPhong(new SingleColor(Color.MAGENTA), Color.BLACK, 1, 0, 1)));

        assertColor(Color.MAGENTA, TestSupport.colorSeen(scene, EYE, Point.ORIGIN), 1e-3f);
    }

    @Test
    void diffuseLightFallsOffWithTheCosineOfTheAngle() {
        // At (10, 0, 0) the light at (0, 0, -10) arrives at 45 degrees: cos(45) = 0.707
        final Scene scene = scene(EYE, wall(ShaderFactory.createPhong(new SingleColor(Color.MAGENTA), Color.BLACK, 1, 0, 1)));

        assertColor(new Color(0.7071f, 0, 0.7071f), TestSupport.colorSeen(scene, EYE, new Point(10, 0, 0)), 1e-3f);
    }

    @Test
    void specularHighlightAppearsOnlyNearTheMirrorDirection() {
        final Scene scene = scene(EYE, wall(ShaderFactory.createPhong(new SingleColor(Color.YELLOW), Color.BLACK, 0, 1, 50)));

        assertColor(Color.WHITE, TestSupport.colorSeen(scene, EYE, Point.ORIGIN), 1e-3f);
        assertColor(Color.BLACK, TestSupport.colorSeen(scene, EYE, new Point(10, 0, 0)), 1e-3f);
    }

    @Test
    void pointInShadowReceivesOnlyAmbientLight() {
        // The sphere sits between (3, 0, 0) and the light, but not between the eye and (3, 0, 0)
        final Obj occluder = new StandardObj(GeomFactory.createSphere(new Point(3, 0, -5), 1), new SingleColor(Color.RED));
        final Scene scene = scene(new Point(3, 0, -10),
                wall(ShaderFactory.createPhong(new SingleColor(Color.WHITE), AMBIENT, 1, 1, 10)), occluder);

        assertColor(AMBIENT, TestSupport.colorSeen(scene, EYE, new Point(3, 0, 0)), 1e-3f);
    }

    @Test
    void lightBehindTheSurfaceContributesNothing() {
        final Scene scene = scene(new Point(0, 0, 10),
                wall(ShaderFactory.createPhong(new SingleColor(Color.WHITE), AMBIENT, 1, 1, 10)));

        assertColor(AMBIENT, TestSupport.colorSeen(scene, EYE, Point.ORIGIN), 1e-3f);
    }

    @Test
    void objectBehindTheLightCastsNoShadow() {
        // The sphere is on the line from the wall to the light, but further away than the light
        final Obj sphere = new StandardObj(GeomFactory.createSphere(new Point(0, 0, -8), 1), new SingleColor(Color.RED));
        final Scene scene = scene(new Point(0, 0, -5),
                wall(ShaderFactory.createPhong(new SingleColor(Color.WHITE), Color.BLACK, 1, 0, 1)), sphere);

        assertColor(Color.WHITE, TestSupport.colorSeen(scene, new Point(0, 3, -10), Point.ORIGIN), 1e-3f);
    }

    @Test
    void ambientLightIsTintedByTheSurfaceColor() {
        final Scene scene = scene(new Point(0, 0, 10),
                wall(ShaderFactory.createPhong(new SingleColor(Color.RED), AMBIENT, 1, 1, 10)));

        assertColor(new Color(0.1f, 0, 0), TestSupport.colorSeen(scene, EYE, Point.ORIGIN), 1e-3f);
    }

    @Test
    void backOfASurfaceIsLitByALightOnThatSide() {
        // Eye and light are both behind the wall, so we see (and light) its back side
        final Point behind = new Point(0, 0, 10);
        final Scene scene = scene(behind, wall(ShaderFactory.createPhong(new SingleColor(Color.MAGENTA), Color.BLACK, 1, 0, 1)));

        assertColor(Color.MAGENTA, TestSupport.colorSeen(scene, behind, Point.ORIGIN), 1e-3f);
    }

    @Test
    void phongShadedFloorDoesNotShadowItself() {
        // Rounding errors put hit points slightly below the surface; shadow rays from there
        // must not hit the floor itself ("shadow acne"). Every sampled floor point is directly lit.
        final Obj floor = new StandardObj(GeomFactory.createPlane(Vec3.Y, Point.ORIGIN),
                ShaderFactory.createPhong(new SingleColor(Color.WHITE), Color.BLACK, 1, 0, 1));
        final Scene scene = scene(new Point(0, 10, 0), floor);

        final List<Point> shadowed = new ArrayList<>();
        for (float x = -4; x <= 4; x += 0.37f) {
            for (float z = -4; z <= 4; z += 0.41f) {
                final Point target = new Point(x, 0, z);
                if (TestSupport.colorSeen(scene, new Point(0, 5, -10), target).x() < 0.5f)
                    shadowed.add(target);
            }
        }
        assertEquals(List.of(), shadowed, "floor points that wrongly shadow themselves");
    }
}
