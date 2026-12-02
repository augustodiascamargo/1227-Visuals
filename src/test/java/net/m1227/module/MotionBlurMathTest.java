package net.m1227.module;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The reprojection the directional motion blur shader uses (MotionBlurModule.rotationBetween). */
public class MotionBlurMathTest {
    /** Screen x/y (in tangent units) where the centre ray of the current view lands in the old view. */
    private static float[] centre(float[] m) {
        // ray (0, 0, -1) -> m * ray = -(third column)
        float x = -m[2], y = -m[5], z = -m[8];
        return new float[]{x / -z, y / -z};
    }

    @Test
    public void noTurnIsIdentity() {
        float[] m = new float[9];
        MotionBlurModule.rotationBetween(37f, -12f, 37f, -12f, m);
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) assertEquals(r == c ? 1f : 0f, m[r * 3 + c], 1e-5f);
    }

    @Test
    public void yawTurnMovesHorizontallyOnly() {
        float[] m = new float[9];
        MotionBlurModule.rotationBetween(90f, 0f, 80f, 0f, m);
        float[] c = centre(m);
        assertEquals((float) Math.tan(Math.toRadians(10)), Math.abs(c[0]), 1e-4f);
        assertEquals(0f, c[1], 1e-5f);
    }

    @Test
    public void pitchTurnMovesVerticallyOnly() {
        float[] m = new float[9];
        MotionBlurModule.rotationBetween(0f, 20f, 0f, 10f, m);
        float[] c = centre(m);
        assertEquals(0f, c[0], 1e-5f);
        assertTrue(Math.abs(c[1]) > 0.17f && Math.abs(c[1]) < 0.18f); // tan(10 deg) = 0.176
    }

    @Test
    public void resultIsARotation() {
        float[] m = new float[9];
        MotionBlurModule.rotationBetween(123f, 45f, 100f, 30f, m);
        // rows are unit length and orthogonal
        for (int a = 0; a < 3; a++) {
            for (int b = 0; b < 3; b++) {
                float d = m[a * 3] * m[b * 3] + m[a * 3 + 1] * m[b * 3 + 1] + m[a * 3 + 2] * m[b * 3 + 2];
                assertEquals(a == b ? 1f : 0f, d, 1e-5f);
            }
        }
    }
}
