package raytracer.geom;

import raytracer.core.Hit;
import raytracer.core.Obj;
import raytracer.core.def.LazyHitTest;
import raytracer.math.Constants;
import raytracer.math.Point;
import raytracer.math.Ray;
import raytracer.math.Vec2;
import raytracer.math.Vec3;

class Plane extends BBoxedPrimitive {
    private final Point a;
    private final Vec3 normal;
    private final float d;

    public Plane(final Vec3 normal, final Point a) {
        super();
        this.a = a;
        this.normal = normal.normalized();
        // Every point p of the plane satisfies p . normal = d (with the same, normalized normal)
        this.d = a.dot(this.normal);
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
                final float denom = ray.dir().dot(normal);
                if (Math.abs(denom) < Constants.EPS) {
                    return false; // the ray runs parallel to the plane
                }

                t = (d - ray.base().dot(normal)) / denom;
                return t >= Math.max(tmin, Constants.EPS) && t <= tmax;
            }

            @Override
            public Vec2 getUV() {
                return Util.computePlaneUV(normal, a, getPoint());
            }

            @Override
            public Vec3 getNormal() {
                requireHit();
                return normal;
            }
        };
    }

    @Override
    public int hashCode() {
        int result = a.hashCode();
        result = 31 * result + normal.hashCode();
        result = 31 * result + Float.floatToIntBits(d);
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;

        if (obj == null || getClass() != obj.getClass()) return false;

        Plane objPlane = (Plane) obj;
        return Float.compare(objPlane.d, d) == 0 && a.equals(objPlane.a) && normal.equals(objPlane.normal);
    }

}
