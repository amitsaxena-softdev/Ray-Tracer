package raytracer.app;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;

import raytracer.core.Camera;
import raytracer.core.OBJReader;
import raytracer.core.PerspectiveCamera;
import raytracer.core.Scene;
import raytracer.core.Shader;
import raytracer.core.def.Accelerator;
import raytracer.core.def.BVH;
import raytracer.core.def.PointLightSource;
import raytracer.core.def.SimpleAccelerator;
import raytracer.core.def.StandardObj;
import raytracer.core.def.StandardScene;
import raytracer.geom.GeomFactory;
import raytracer.geom.Primitive;
import raytracer.math.Color;
import raytracer.math.Point;
import raytracer.math.Vec3;
import raytracer.shade.ShaderFactory;
import raytracer.shade.SingleColor;

/**
 * The scenes the ray tracer can render.
 */
final class Scenes {

    /** Names accepted by {@link #create}; the first one is the default. */
    static final List<String> NAMES = List.of("showcase", "classic");

    private Scenes() {
    }

    /**
     * Builds the scene with the given name.
     *
     * @param aspect the image's width divided by its height, so the camera does not stretch the image
     * @param bvh    whether the bunny model goes into a BVH or into the plain list of objects
     */
    static Scene create(final String name, final float aspect, final boolean bvh) {
        return switch (name) {
            case "showcase" -> showcase(aspect, bvh);
            case "classic" -> classic(aspect, bvh);
            default -> throw new IllegalArgumentException("Unknown scene '" + name + "'");
        };
    }

    /** Reflections, shadows on a polished floor, a triangle mesh and anti-aliased edges. */
    private static Scene showcase(final float aspect, final boolean bvh) {
        final Color ambient = Color.WHITE.scale(0.1f);
        final SimpleAccelerator objects = new SimpleAccelerator();

        final Shader checkerboard = ShaderFactory.createCheckerBoard(
                new SingleColor(new Color(0.85f, 0.85f, 0.85f)), new SingleColor(new Color(0.25f, 0.25f, 0.3f)), 1);
        final Shader polishedFloor = ShaderFactory.createMirror(ShaderFactory.createPhong(checkerboard, ambient, 0.9f, 0, 1), 0.25f);
        add(objects, GeomFactory.createPlane(Vec3.Y, Point.ORIGIN), polishedFloor);

        final Shader chrome = ShaderFactory.createMirror(glossy(new Color(0.8f, 0.8f, 0.8f), ambient), 0.85f);
        add(objects, GeomFactory.createSphere(new Point(0.6f, 1.1f, 0.4f), 1.1f), chrome);
        add(objects, GeomFactory.createSphere(new Point(2.6f, 0.7f, -0.6f), 0.7f), glossy(new Color(0.85f, 0.1f, 0.1f), ambient));
        add(objects, GeomFactory.createSphere(new Point(-0.4f, 0.35f, -1.6f), 0.35f), glossy(new Color(0.1f, 0.3f, 0.9f), ambient));
        // At scale 16 the bunny's lowest point is at y = 0.533, so this puts it on the floor
        addBunny(objects, glossy(new Color(0.95f, 0.65f, 0.1f), ambient), 16, new Vec3(-2.3f, -0.533f, 0.3f), bvh);

        final Camera camera = new PerspectiveCamera(new Point(0, 2.2f, -7.5f), new Point(0, 0.9f, 0), Vec3.Y, 3, 2 * aspect, 2);
        return new StandardScene(camera, List.of(new PointLightSource(new Point(-6, 10, -8), Color.WHITE)), objects,
                new Color(0.45f, 0.6f, 0.85f));
    }

    /** The original scene of the university project: a bunny, two spheres and a triangle on a checkerboard. */
    private static Scene classic(final float aspect, final boolean bvh) {
        final Color ambient = Color.WHITE.scale(0.05f);
        final SimpleAccelerator objects = new SimpleAccelerator();

        add(objects, GeomFactory.createTriangle(new Point(-3, .5f, -1.5f), new Point(-1, 2.5f, -1.5f), new Point(1, .5f, -1.5f)),
                new SingleColor(Color.YELLOW));
        add(objects, GeomFactory.createPlane(Vec3.Y, Point.ORIGIN),
                ShaderFactory.createCheckerBoard(new SingleColor(Color.BLACK), new SingleColor(Color.WHITE), 2));
        add(objects, GeomFactory.createSphere(new Point(0, 1, 0), 1),
                ShaderFactory.createPhong(new SingleColor(Color.BLUE), ambient, 0.4f, 1, 15));
        add(objects, GeomFactory.createSphere(new Point(1, 1.3f, 0), 1),
                ShaderFactory.createPhong(new SingleColor(Color.RED), ambient, 0.4f, 1, 15));
        addBunny(objects, ShaderFactory.createPhong(new SingleColor(Color.GREEN), ambient, 1, 0.5f, 50), 25, new Vec3(-3, 0, 0), bvh);

        final Camera camera = new PerspectiveCamera(new Point(0, 4, -10), Point.ORIGIN, Vec3.Y, 3, 3 * aspect, 3);
        return new StandardScene(camera, List.of(new PointLightSource(new Point(-10, 10, -10), Color.WHITE)), objects);
    }

    /** A plastic-like material with a white highlight. */
    private static Shader glossy(final Color color, final Color ambient) {
        return ShaderFactory.createPhong(new SingleColor(color), ambient, 0.8f, 0.6f, 40);
    }

    private static void add(final Accelerator objects, final Primitive primitive, final Shader shader) {
        objects.add(new StandardObj(primitive, shader));
    }

    /** Adds the bunny model (4968 triangles), either inside its own BVH or triangle by triangle. */
    private static void addBunny(final Accelerator objects, final Shader shader, final float scale,
            final Vec3 position, final boolean bvh) {
        final Accelerator target = bvh ? new BVH() : objects;
        try (InputStream model = Scenes.class.getResourceAsStream("/models/bunny.obj")) {
            if (model == null)
                throw new IllegalStateException("The bunny model is missing from the classpath");
            OBJReader.read(model, target, shader, scale, position);
        } catch (final IOException e) {
            throw new UncheckedIOException("Could not read the bunny model", e);
        }
        if (target instanceof BVH tree) {
            tree.buildBVH();
            objects.add(tree);
        }
    }
}
