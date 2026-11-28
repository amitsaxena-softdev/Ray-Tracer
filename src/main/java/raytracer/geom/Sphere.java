package raytracer.geom;

import raytracer.core.Hit;
import raytracer.core.Obj;
import raytracer.core.def.LazyHitTest;
import raytracer.math.Constants;
import raytracer.math.Point;
import raytracer.math.Ray;
import raytracer.math.Vec2;
import raytracer.math.Vec3;

public class Sphere extends BBoxedPrimitive {
    private final Point center;
    private final float radius;

    public Sphere(final Point center, final float radius) {
        super(BBox.create(
                new Point(center.x() + radius, center.y() + radius, center.z() + radius),
                new Point(center.x() - radius, center.y() - radius, center.z() - radius)));
        this.center = center;
        this.radius = radius;
    }

    @Override
    public Hit hitTest(final Ray ray, final Obj obj, final float tmin, final float tmax) {
        return new LazyHitTest(obj) {
            private Point point = null;
            private float t;

            @Override
            public float getParameter() {
                requireHit();
                return t;
            }

            @Override
            public Point getPoint() {
                requireHit();
                if (point == null) {
                    point = ray.eval(t);
                }
                return point;
            }

            @Override
            protected boolean calculateHit() {
                // Points on the ray are base + t * dir; solving |point - center|^2 = radius^2 for t
                // gives the quadratic equation a * t^2 + b * t + c = 0
                final Vec3 oc = ray.base().sub(center);
                final float a = ray.dir().dot(ray.dir());
                final float b = 2 * oc.dot(ray.dir());
                final float c = oc.dot(oc) - radius * radius;
                final float discriminant = b * b - 4 * a * c;
                if (discriminant < 0) {
                    return false; // the ray's line passes the sphere
                }

                final float root = (float) Math.sqrt(discriminant);
                final float near = (-b - root) / (2 * a);
                final float far = (-b + root) / (2 * a);

                // Take the nearest intersection inside the search interval. The far one counts when
                // the ray starts inside the sphere or the near one lies before tmin.
                final float lower = Math.max(tmin, Constants.EPS);
                t = near >= lower ? near : far;
                return t >= lower && t <= tmax;
            }

            @Override
            public Vec2 getUV() {
                Vec3 intersectionPoint = getPoint().sub(center).normalized();
                float u = 0.5f + (float) (Math.atan2(intersectionPoint.z(), intersectionPoint.x()) / (2 * Math.PI));
                float v = 0.5f - (float) (Math.asin(intersectionPoint.y()) / Math.PI);
                return new Vec2(u, v);
            }

            @Override
            public Vec3 getNormal() {
                return getPoint().sub(center).normalized();
            }
        };
    }

    @Override
    public int hashCode() {
        int result = center != null ? center.hashCode() : 0;
        result = 31 * result + Float.floatToIntBits(radius);
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        Sphere other = (Sphere) obj;
        return Float.compare(other.radius, radius) == 0
                && (center != null ? center.equals(other.center) : other.center == null);
    }

}
