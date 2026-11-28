package raytracer.shade;

import raytracer.core.Hit;
import raytracer.core.Shader;
import raytracer.core.Trace;
import raytracer.math.Color;
import raytracer.math.Vec3;

/**
 * A reflective surface: blends the color of an inner shader with whatever is visible in the mirror
 * direction. The reflection is found by tracing a new ray from the hit point (recursive ray
 * tracing); {@link Trace#DEPTH} limits how often a ray can bounce, e.g. between two mirrors.
 */
public class Mirror implements Shader {

    /** Reflected rays start this far above the surface, so they cannot hit the surface itself. */
    private static final float BIAS = 1e-3f;

    private final Shader inner;
    private final float reflectivity;

    public Mirror(final Shader inner, final float reflectivity) {
        this.inner = inner;
        this.reflectivity = reflectivity;
    }

    @Override
    public Color shade(final Hit hit, final Trace trace) {
        final Vec3 viewDir = trace.getRay().dir().normalized();
        // Reflect on the side of the surface that faces the viewer
        final Vec3 normal = hit.getNormal().dot(viewDir) > 0 ? hit.getNormal().neg() : hit.getNormal();
        final Trace reflection = trace.spawn(hit.getPoint().add(normal.scale(BIAS)), viewDir.reflect(normal));

        return inner.shade(hit, trace).scale(1 - reflectivity).add(reflection.shade().scale(reflectivity));
    }
}
