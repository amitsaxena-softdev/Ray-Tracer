package raytracer.math;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static raytracer.TestSupport.assertXyz;

import org.junit.jupiter.api.Test;

class ColorTest {

    @Test
    void channelsAreClampedToTheUnitRange() {
        assertXyz(1, 0, 0.5f, new Color(2, -1, 0.5f));
    }

    @Test
    void rgbPacksTheChannelsInto24Bits() {
        assertEquals(0xFF0000, Color.RED.rgb());
        assertEquals(0x00FF00, Color.GREEN.rgb());
        assertEquals(0x0000FF, Color.BLUE.rgb());
        assertEquals(0x007FFF, new Color(0, 0.5f, 1).rgb());
    }

    @Test
    void runningAverageOfWhiteAndBlackIsGray() {
        // This is how the renderer averages its super-samples: avg(sample, numberOfSamplesSoFar)
        final Color first = Color.BLACK.avg(Color.WHITE, 0);
        final Color both = first.avg(Color.BLACK, 1);
        assertXyz(1, 1, 1, first);
        assertXyz(0.5f, 0.5f, 0.5f, both);
    }
}
