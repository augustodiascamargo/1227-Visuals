package net.m1227.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Gfx.guiScale must give the same factor as Minecraft's ScaledResolution (scissor and glass rely on it). */
public class GuiScaleTest {
    @Test
    public void autoScaleMatchesMinecraft() {
        assertEquals(4, Gfx.scaleFor(1920, 1080, 0, false));
        assertEquals(3, Gfx.scaleFor(1280, 720, 0, false));
        assertEquals(3, Gfx.scaleFor(1366, 768, 0, false));
        assertEquals(2, Gfx.scaleFor(854, 480, 0, false));
        assertEquals(1, Gfx.scaleFor(640, 400, 0, false));
        assertEquals(6, Gfx.scaleFor(2560, 1440, 0, false));
    }

    @Test
    public void fixedScaleIsCappedBySize() {
        assertEquals(2, Gfx.scaleFor(1920, 1080, 2, false));
        assertEquals(2, Gfx.scaleFor(854, 480, 3, false)); // too small for 3
    }

    @Test
    public void unicodeFontUsesEvenFactors() {
        assertEquals(2, Gfx.scaleFor(1280, 720, 0, true));
        assertEquals(4, Gfx.scaleFor(1920, 1080, 0, true));
    }
}
