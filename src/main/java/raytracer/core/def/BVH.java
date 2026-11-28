package raytracer.core.def;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import raytracer.core.Hit;
import raytracer.core.Obj;
import raytracer.geom.BBox;
import raytracer.math.Point;
import raytracer.math.Ray;
import raytracer.math.Vec3;

/**
 * Represents a bounding volume hierarchy (BVH) acceleration structure.
 * <p>
 * Every node knows the bounding box around all objects below it. {@link #buildBVH()} recursively
 * splits nodes with more than {@link #THRESHOLD} objects into two child BVHs, so an inner node
 * holds exactly two children and a leaf holds the scene objects themselves. A ray that misses a
 * node's box skips everything below that node, which makes finding the nearest hit roughly
 * logarithmic in the number of objects instead of linear.
 */
public class BVH extends BVHBase {

    private final List<Obj> objects = new ArrayList<>();
    private BBox bbox = BBox.EMPTY;

    @Override
    public BBox bbox() {
        return bbox;
    }

    /**
     * Adds an object to the acceleration structure
     *
     * @param prim
     *             The object to add
     */
    @Override
    public void add(final Obj prim) {
        objects.add(prim);
        bbox = BBox.surround(bbox, prim.bbox());
    }

    /**
     * Builds the actual bounding volume hierarchy
     */
    @Override
    public void buildBVH() {
        if (objects.size() <= THRESHOLD)
            return; // small enough to stay a leaf

        // Split the longest axis halfway between the box's minimum and the largest object minimum
        final int splitDim = calculateSplitDimension(bbox.getMax().sub(bbox.getMin()));
        final float splitPos = (bbox.getMin().get(splitDim) + calculateMaxOfMinPoints().get(splitDim)) / 2;

        final BVH a = new BVH();
        final BVH b = new BVH();
        distributeObjects(a, b, splitDim, splitPos);
        if (a.objects.isEmpty() || b.objects.isEmpty())
            return; // the objects cannot be separated (e.g. duplicates), so splitting would never end

        a.buildBVH();
        b.buildBVH();
        objects.clear();
        objects.add(a);
        objects.add(b);
    }

    @Override
    public Point calculateMaxOfMinPoints() {
        Point maxOfMins = BBox.EMPTY.getMax(); // (-inf, -inf, -inf): the neutral element of max
        for (final Obj object : objects)
            maxOfMins = maxOfMins.max(object.bbox().getMin());
        return maxOfMins;
    }

    @Override
    public int calculateSplitDimension(final Vec3 extent) {
        int splitDim = 0;
        for (int i = 1; i < 3; i++) {
            if (extent.get(i) > extent.get(splitDim))
                splitDim = i;
        }
        return splitDim;
    }

    @Override
    public void distributeObjects(final BVHBase a, final BVHBase b, final int splitDim, final float splitPos) {
        for (final Obj object : objects) {
            if (object.bbox().getMin().get(splitDim) <= splitPos)
                a.add(object);
            else
                b.add(object);
        }
    }

    /**
     * Returns the nearest hit of the ray with any object in this BVH
     *
     * @param ray
     *             The ray to compute the intersection with
     * @param obj
     *             Unused; every object reports its own hits
     * @param tmin
     *             The minimum distance
     * @param tmax
     *             The maximum distance
     * @return The nearest hit, or {@link Hit.No} if nothing is hit
     */
    @Override
    public Hit hit(final Ray ray, final Obj obj, final float tmin, final float tmax) {
        if (!bbox.hit(ray, tmin, tmax).hits())
            return Hit.No.get(); // missing the box means missing every object inside it

        Hit nearest = Hit.No.get();
        float closest = tmax;
        for (final Obj object : objects) {
            // Only search in front of the closest hit so far: boxes behind it are skipped entirely
            final Hit hit = object.hit(ray, object, tmin, closest);
            if (hit.hits() && hit.getParameter() < closest) {
                nearest = hit;
                closest = hit.getParameter();
            }
        }
        return nearest;
    }

    /**
     * Returns the children of an inner node (two BVHs) or the objects of a leaf
     */
    @Override
    public List<Obj> getObjects() {
        return Collections.unmodifiableList(objects);
    }
}
