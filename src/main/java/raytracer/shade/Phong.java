package raytracer.shade;

import raytracer.core.Hit;
import raytracer.core.LightSource;
import raytracer.core.Scene;
import raytracer.core.Shader;
import raytracer.core.Trace;
import raytracer.math.Color;
import raytracer.math.Point;
import raytracer.math.Ray;
import raytracer.math.Vec3;

/**
 * Phong reflection model: ambient + diffuse + specular light, with hard shadows from point lights.
 */
public class Phong implements Shader {

    /**
     * Shadow rays start this far above the surface. Without the offset, rounding errors in the hit
     * point make surfaces shadow themselves ("shadow acne").
     */
    private static final float SHADOW_BIAS = 1e-3f;

    private final Shader inner;
    private final Color ambient;
    private final float diffuse;
    private final float specular;
    private final float shininess;

    public Phong(final Shader inner, final Color ambient, final float diffuse, final float specular,
            final float shininess) {
        this.inner = inner;
        this.ambient = ambient;
        this.diffuse = diffuse;
        this.specular = specular;
        this.shininess = shininess;
    }

    @Override
    public Color shade(final Hit hit, final Trace trace) {
        final Color surface = inner.shade(hit, trace);
        final Scene scene = trace.getScene();
        final Point point = hit.getPoint();
        final Vec3 viewDir = trace.getRay().dir().normalized();

        // Use the side of the surface that faces the viewer, so both sides of a surface can be lit
        final Vec3 normal = hit.getNormal().dot(viewDir) > 0 ? hit.getNormal().neg() : hit.getNormal();
        final Vec3 reflected = viewDir.reflect(normal);

        Color color = ambient.mul(surface);
        for (final LightSource light : scene.getLightSources()) {
            final Vec3 toLight = light.getLocation().sub(point);
            final float distance = toLight.norm();
            final Vec3 l = toLight.scale(1 / distance);

            final float cosine = normal.dot(l);
            if (cosine <= 0 || isShadowed(scene, point.add(normal.scale(SHADOW_BIAS)), l, distance))
                continue; // the light is behind the surface or blocked by another object

            final float highlight = (float) Math.pow(Math.max(0, reflected.dot(l)), shininess);
            color = color
                    .add(light.getColor().mul(surface).scale(diffuse * cosine))
                    .add(light.getColor().scale(specular * highlight));
        }
        return color;
    }

    /** Traces a single shadow ray: the light is blocked if something lies between it and the point. */
    private static boolean isShadowed(final Scene scene, final Point from, final Vec3 toLight, final float distance) {
        final Hit blocker = scene.hit(new Ray(from, toLight));
        return blocker.hits() && blocker.getParameter() < distance;
    }
}
