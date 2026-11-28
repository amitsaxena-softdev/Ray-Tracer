package raytracer.core.def;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static raytracer.TestSupport.EPS;
import static raytracer.TestSupport.assertXyz;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import raytracer.TestSupport;
import raytracer.core.Hit;
import raytracer.core.OBJReader;
import raytracer.core.Obj;
import raytracer.core.Shader;
import raytracer.geom.BBox;
import raytracer.geom.GeomFactory;
import raytracer.math.Color;
import raytracer.math.Point;
import raytracer.math.Ray;
import raytracer.math.Vec3;
import raytracer.shade.SingleColor;

class BVHTest {

    private static final Shader GRAY = new SingleColor(Color.GRAY);

    private static Obj sphere(final float x, final float y, final float z, final float radius) {
        return new StandardObj(GeomFactory.createSphere(new Point(x, y, z), radius), GRAY);
    }

    private static Hit hit(final Accelerator accelerator, final Ray ray) {
        return accelerator.hit(ray, null, 0, Float.POSITIVE_INFINITY);
    }

    /** Loads the bunny model (4968 triangles) at the size and position used by the demo scene. */
    private static void loadBunny(final Accelerator target) throws Exception {
        try (InputStream in = BVHTest.class.getResourceAsStream("/models/bunny.obj")) {
            OBJReader.read(in, target, GRAY, 25, new Vec3(-3, 0, 0));
        }
    }

    /** Collects the sizes of all leaves; inner nodes hold child BVHs, leaves hold scene objects. */
    private static void collectLeafSizes(final BVH node, final List<Integer> sizes) {
        final List<Obj> children = node.getObjects();
        if (children.stream().allMatch(child -> child instanceof BVH)) {
            children.forEach(child -> collectLeafSizes((BVH) child, sizes));
        } else {
            sizes.add(children.size());
        }
    }

    @Test
    void findsTheSameNearestHitsAsBruteForce() throws Exception {
        final BVH bvh = new BVH();
        final SimpleAccelerator bruteForce = new SimpleAccelerator();
        loadBunny(bvh);
        loadBunny(bruteForce);
        bvh.buildBVH();

        // Random rays from a sphere around the model towards random points inside its bounding box
        final BBox box = bvh.bbox();
        final Vec3 extent = box.getMax().sub(box.getMin());
        final Point centre = box.getMin().add(extent.scale(0.5f));
        final Random random = new Random(42);
        int hits = 0;
        for (int i = 0; i < 2000; i++) {
            final Vec3 direction = new Vec3((float) random.nextGaussian(), (float) random.nextGaussian(),
                    (float) random.nextGaussian()).normalized();
            final Point from = centre.add(direction.scale(10));
            final Point to = box.getMin().add(new Vec3(random.nextFloat() * extent.x(),
                    random.nextFloat() * extent.y(), random.nextFloat() * extent.z()));
            final Ray ray = TestSupport.ray(from, to);

            final Hit expected = hit(bruteForce, ray);
            final Hit actual = hit(bvh, ray);
            assertNotNull(actual, "ray " + i);
            assertEquals(expected.hits(), actual.hits(), "hit or miss of ray " + i);
            if (expected.hits()) {
                hits++;
                assertEquals(expected.getParameter(), actual.getParameter(), EPS, "distance of ray " + i);
            }
        }
        assertTrue(hits > 400, "too few rays hit the model to make the comparison meaningful: " + hits);
    }

    @Test
    void buildsATreeOfSmallLeaves() throws Exception {
        final BVH bvh = new BVH();
        loadBunny(bvh);
        bvh.buildBVH();

        final List<Integer> leafSizes = new ArrayList<>();
        collectLeafSizes(bvh, leafSizes);

        assertEquals(2, bvh.getObjects().size(), "the root should hold its two child BVHs");
        assertEquals(4968, leafSizes.stream().mapToInt(Integer::intValue).sum(), "every triangle ends up in a leaf");
        assertTrue(leafSizes.stream().allMatch(size -> size <= BVHBase.THRESHOLD), "leaf sizes: " + leafSizes);
    }

    @Test
    void identicalObjectsDoNotCauseEndlessSplitting() {
        final BVH bvh = new BVH();
        for (int i = 0; i < 10; i++)
            bvh.add(sphere(0, 0, 0, 1));

        bvh.buildBVH();

        assertTrue(hit(bvh, new Ray(new Point(0, 0, -5), Vec3.Z)).hits());
    }

    @Test
    void returnsTheNearestHitRegardlessOfInsertionOrder() {
        final Obj near = sphere(0, 0, 5, 1);
        final Obj far = sphere(0, 0, 10, 1);
        for (final Obj[] order : new Obj[][] { { near, far }, { far, near } }) {
            final BVH bvh = new BVH();
            bvh.add(order[0]);
            bvh.add(order[1]);
            for (int i = 0; i < 6; i++)
                bvh.add(sphere(20 + 3 * i, 0, 0, 1)); // more objects, so the BVH actually splits
            bvh.buildBVH();

            final Hit hit = hit(bvh, new Ray(Point.ORIGIN, Vec3.Z));

            assertTrue(hit.hits());
            assertEquals(4f, hit.getParameter(), EPS);
            assertSame(near, hit.get());
        }
    }

    @Test
    void rayThroughTheBoxThatMissesEveryObjectIsAMiss() {
        final BVH bvh = new BVH();
        for (int i = 0; i < 8; i++)
            bvh.add(sphere(10 * i, 0, 0, 1));
        bvh.buildBVH();

        // Passes through the BVH's bounding box, between the first two spheres
        final Hit hit = hit(bvh, new Ray(new Point(5, 0, -5), Vec3.Z));

        assertNotNull(hit);
        assertFalse(hit.hits());
    }

    @Test
    void emptyBvhIsNeverHit() {
        final BVH bvh = new BVH();
        bvh.buildBVH();

        assertFalse(hit(bvh, new Ray(Point.ORIGIN, Vec3.Z)).hits());
    }

    @Test
    void boundingBoxEnclosesAllObjects() {
        final BVH bvh = new BVH();
        bvh.add(sphere(0, 0, 0, 1));
        bvh.add(sphere(5, 2, 0, 1));

        assertXyz(-1, -1, -1, bvh.bbox().getMin());
        assertXyz(6, 3, 1, bvh.bbox().getMax());
    }

    @Test
    void splitsAlongTheLongestAxis() {
        final BVH bvh = new BVH();

        assertEquals(0, bvh.calculateSplitDimension(new Vec3(3, 1, 2)));
        assertEquals(1, bvh.calculateSplitDimension(new Vec3(1, 5, 2)));
        assertEquals(2, bvh.calculateSplitDimension(new Vec3(0, 0, 7)));
    }

    @Test
    void maxOfMinPointsIsTakenPerComponent() {
        final BVH bvh = new BVH();
        bvh.add(sphere(1, 6, 2, 1)); // min corner (0, 5, 1)
        bvh.add(sphere(4, 3, 5, 1)); // min corner (3, 2, 4)

        assertXyz(3, 5, 4, bvh.calculateMaxOfMinPoints());
    }
}
