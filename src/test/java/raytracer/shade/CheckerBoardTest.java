package raytracer.shade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import raytracer.TestSupport;
import raytracer.core.Scene;
import raytracer.core.def.StandardObj;
import raytracer.geom.GeomFactory;
import raytracer.math.Color;
import raytracer.math.Point;
import raytracer.math.Vec3;

class CheckerBoardTest {

    /** Color of the floor point (x, 0, z), seen from straight above. */
    private static Color floorColor(final float tileSize, final float x, final float z) {
        final StandardObj floor = new StandardObj(GeomFactory.createPlane(Vec3.Y, Point.ORIGIN),
                ShaderFactory.createCheckerBoard(new SingleColor(Color.BLACK), new SingleColor(Color.WHITE), tileSize));
        final Scene scene = TestSupport.scene(List.of(), floor);
        return TestSupport.colorSeen(scene, new Point(x, 5, z), new Point(x, 0, z));
    }

    @Test
    void neighbouringTilesHaveDifferentColors() {
        final Color tile = floorColor(1, 0.5f, 0.5f);
        assertNotEquals(tile, floorColor(1, 1.5f, 0.5f));
        assertNotEquals(tile, floorColor(1, 0.5f, 1.5f));
    }

    @Test
    void diagonalTilesHaveTheSameColor() {
        assertEquals(floorColor(1, 0.5f, 0.5f), floorColor(1, 1.5f, 1.5f));
    }

    @Test
    void patternContinuesAcrossTheOrigin() {
        final Color tile = floorColor(1, 0.5f, 0.5f);
        assertNotEquals(tile, floorColor(1, -0.5f, 0.5f));
        assertEquals(tile, floorColor(1, -0.5f, -0.5f));
    }

    @Test
    void tileSizeScalesThePattern() {
        assertEquals(floorColor(2, 0.5f, 0.5f), floorColor(2, 1.5f, 0.5f));
        assertNotEquals(floorColor(2, 0.5f, 0.5f), floorColor(2, 2.5f, 0.5f));
    }
}
