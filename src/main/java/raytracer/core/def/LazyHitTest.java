package raytracer.core.def;

import raytracer.core.Hit;
import raytracer.core.Obj;

/**
 * Provides the capability to compute the actual hit lazily
 */
public abstract class LazyHitTest implements Hit {

    private boolean hits = false;
    private boolean calculated = false;
    private final Obj obj;

    protected LazyHitTest(final Obj obj) {
        this.obj = obj;
    }

    /**
     * Computes whether the object is hit
     *
     * @return True if the object is hit, false otherwise
     */
    protected abstract boolean calculateHit();

    /**
     * Returns true if the object is hit, false otherwise
     *
     * @return True if the object is hit, false otherwise
     */
    @Override
    public final boolean hits() {
        if (!calculated) {
            calculated = true;
            hits       = calculateHit();
        }
        return hits;
    }

    /**
     * Makes sure the hit has been computed and actually hits the object. Every accessor for hit
     * details calls this first, so the details can be read without calling {@link #hits()} first,
     * and reading the details of a miss fails loudly instead of returning stale values.
     *
     * @throws UnsupportedOperationException
     *             If the ray does not hit the object
     */
    protected final void requireHit() {
        if (!hits())
            throw new UnsupportedOperationException("The ray misses the object, so there are no hit details");
    }

    /**
     * Returns the hit object
     */
    @Override
    public final Obj get() {
        return obj;
    }

}
