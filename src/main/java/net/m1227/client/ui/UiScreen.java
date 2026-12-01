package net.m1227.client.ui;

import java.io.IOException;
import net.m1227.ui.Gfx;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * Base of every 1227 client screen: frame timing, the smooth font, the fade-in, input routing to
 * {@link Ui}, and Esc going back to the screen that opened it.
 */
public abstract class UiScreen extends GuiScreen {
    protected final Ui ui = new Ui();
    protected final GuiScreen parent;
    private long last;
    /** 0..1 fade-in progress. */
    protected float open;
    /**
     * 1.28: scale the screen is drawn at so its layout fits (1 = native). Small GUI spaces (1080p
     * with GUI scale Auto is 480x270, 720p is 427x240) used to cut buttons and cards off; there the
     * screen now works in a larger virtual space (width/height) drawn scaled down.
     */
    protected float fit = 1f;

    /** Smallest space, in GUI units, the layout needs. Override for screens that need more or less. */
    protected float minWidth() {
        return 480f;
    }

    protected float minHeight() {
        return 300f;
    }

    @Override
    public void setWorldAndResolution(net.minecraft.client.Minecraft mc, int w, int h) {
        fit = Math.min(1f, Math.min(w / minWidth(), h / minHeight()));
        // every input path (vanilla mouse handling, wheel, buttons) maps through width/height, so they become virtual too
        super.setWorldAndResolution(mc, Math.round(w / fit), Math.round(h / fit));
    }

    protected UiScreen(GuiScreen parent) {
        this.parent = parent;
    }

    /** Draws the screen content with the design-system kit (GUI units, smooth font on). */
    protected abstract void render(float pt);

    /** Esc / Back. Default: return to the parent screen (or the game). */
    protected void back() {
        mc.displayGuiScreen(parent);
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        last = 0L;
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float pt) {
        long now = System.nanoTime();
        float dt = last == 0L ? 0.016f : Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        open = Math.min(1f, open + dt / DS.OPEN_TIME);
        // the mouse position comes from the real GUI space; bring it into the virtual one
        int mx = (int) (mouseX / fit), my = (int) (mouseY / fit);
        ui.begin(mx, my, dt);
        boolean scaled = fit < 0.999f;
        if (scaled) {
            net.minecraft.client.renderer.GlStateManager.pushMatrix();
            net.minecraft.client.renderer.GlStateManager.scale(fit, fit, 1f);
            Gfx.setTransform(0f, 0f, fit);
        }
        try {
            Gfx.smoothFont(new ScaledResolution(mc).getScaleFactor() * fit);
            render(pt);
            ClientToasts.draw(width, height);
            ui.end(width, height);
        } finally {
            Gfx.vanillaFont();
            Gfx.scissorOff();
            if (scaled) {
                Gfx.clearTransform();
                net.minecraft.client.renderer.GlStateManager.popMatrix();
            }
        }
    }

    /** Fade-in curve for content (ease out). */
    protected float appear() {
        float t = open;
        return 1f - (1f - t) * (1f - t) * (1f - t);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        ui.mouseClicked(mx, my, button);
    }

    @Override
    protected void mouseClickMove(int mx, int my, int button, long time) {
        ui.mouseDragged(mx, my);
    }

    @Override
    protected void mouseReleased(int mx, int my, int state) {
        ui.mouseReleased();
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0) {
            int mx = Mouse.getEventX() * width / mc.displayWidth;
            int my = height - Mouse.getEventY() * height / mc.displayHeight - 1;
            ui.wheel(mx, my, d);
        }
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (ui.keyTyped(c, key)) return;
        if (key == Keyboard.KEY_ESCAPE) back();
    }
}
