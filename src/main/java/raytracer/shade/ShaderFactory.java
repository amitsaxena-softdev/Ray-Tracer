package raytracer.shade;

import raytracer.core.Shader;
import raytracer.math.Color;
import raytracer.math.Constants;

public final class ShaderFactory {
    private ShaderFactory() {
    }

    /**
     * Generates a checkerboard structured shader. Two shaders are "placed"
     * alternately on the whole structure.
     *
     * @param a
     *              The first shader structure (x + y even)
     * @param b
     *              The second shader structure (x + y odd)
     * @param scale
     *              The size of the tiles
     * @throws IllegalArgumentException
     *                                       If the scale value is not a valid
     *                                       number (must be non-negative,
     *                                       representing a number, not infinity).
     *                                       In addition to that the
     *                                       two shaders must be instance values
     *                                       (not null).
     * @throws UnsupportedOperationException
     *                                       If the scale factor is a non-negative
     *                                       number equal to zero (with respect to
     *                                       epsilon)
     */
    public static Shader createCheckerBoard(final Shader a, final Shader b, final float scale) {
        if (a == null || b == null || scale < 0.0f || Float.isInfinite(scale) || Float.isNaN(scale)) throw new IllegalArgumentException();
        if (Constants.isZero(scale)) throw new UnsupportedOperationException();
        return new CheckerBoard(a, b, scale);
    }

    /**
     * Generates a Phong (http://en.wikipedia.org/wiki/Phong_shading) shader.
     *
     * @param inner
     *                  The base shader of this Phong shader
     * @param ambient
     *                  Color of the ambient light emitted to the scene
     * @param diffuse
     *                  The ratio of reflection of the diffuse term of incoming
     *                  light
     * @param specular
     *                  The ratio of reflection of the specular term of incoming
     *                  light
     * @param shininess
     *                  A shininess constant defining this material. The larger the
     *                  value the more "mirror-like" is the structure
     * @throws IllegalArgumentException
     *                                  If the diffuse, specular or shininess parts
     *                                  are not valid
     *                                  numbers (must non-negative, representing a
     *                                  number, not
     *                                  infinity). In addition to that the shader
     *                                  and the ambient
     *                                  color must be instance values (not null).
     */
    public static Shader createPhong(final Shader inner, final Color ambient, final float diffuse, final float specular,
            final float shininess) {
        if (inner == null || ambient == null || diffuse < 0.0f || specular < 0.0f || shininess < 0.0f || Float.isInfinite(diffuse) || Float.isInfinite(specular) || Float.isInfinite(shininess) || Float.isNaN(shininess) || Float.isNaN(diffuse) || Float.isNaN(specular)) throw new IllegalArgumentException();

        return new Phong(inner, ambient, diffuse, specular, shininess);
    }

    /**
     * Generates a mirror shader, which blends an inner shader with the reflection
     * of the scene.
     *
     * @param inner
     *                     The shader that provides the surface's own color
     * @param reflectivity
     *                     How much of the reflection is visible: 0 shows only the
     *                     inner shader, 1 is a perfect mirror
     * @throws IllegalArgumentException
     *                                  If the inner shader is null or the
     *                                  reflectivity is not between 0 and 1
     */
    public static Shader createMirror(final Shader inner, final float reflectivity) {
        if (inner == null || !(reflectivity >= 0 && reflectivity <= 1))
            throw new IllegalArgumentException("Mirror needs an inner shader and a reflectivity between 0 and 1");

        return new Mirror(inner, reflectivity);
    }
}
