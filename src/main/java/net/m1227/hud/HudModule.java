package net.m1227.hud;

import net.m1227.core.Category;
import net.m1227.core.Module;
import net.m1227.core.Setting;
import net.m1227.module.ClientModule;
import net.m1227.ui.Gfx;
import net.m1227.ui.Glass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Base for movable HUD elements. Position is stored as a fraction of the
 * screen (so it survives resolution and GUI-scale changes) and edited in
 * the HUD editor (/1227 hud, or Client > Edit HUD layout).
 */
public abstract class HudModule extends Module {
    public final Setting.Num posX, posY, scale;
    /** Locked elements can't be dragged, resized or reset in the editor (middle-click toggles it there). */
    public final Setting.Bool locked;
    protected final Setting.Mode background;
    protected final Setting.Num bgOpacity;
    /** 1.27.4: per-element corner radius and border. */
    protected final Setting.Num radius;
    protected final Setting.Mode border;
    protected final Setting.Bool accentText;
    /**
     * 1.28: how x/y are read. 1 (current) = fraction of the free space (screen size minus the
     * element), so an element placed against an edge stays against it at any resolution, GUI scale
     * or content width (a list that grows, a longer server name). 0 = fraction of the screen
     * (configs and layouts from before 1.28); converted on the first draw.
     */
    public final Setting.Num anchor;
    private final double defX, defY;

    protected HudModule(String name, String description, double x, double y) {
        super(name, description, Category.HUD, false);
        defX = x;
        defY = y;
        posX = add(new Setting.Num("x", x, 0, 1, 0.0001, "")).showIf(() -> false);
        posY = add(new Setting.Num("y", y, 0, 1, 0.0001, "")).showIf(() -> false);
        scale = add(new Setting.Num("Scale", 1.0, 0.5, 2.5, 0.05, "x"));
        // 1.28: quiet dark plates by default (readable over snow and bright skies); glass stays one click away
        background = add(new Setting.Mode("Background", "Solid", "Liquid Glass", "Glass", "Solid", "Accent bar", "Outline", "Gradient", "Neon", "None"));
        bgOpacity = add(new Setting.Num("Background opacity", 0.72, 0.0, 1.0, 0.05, "")).showIf(() -> !background.is("None"));
        radius = add(new Setting.Num("Corner radius", 4.0, 0.0, 8.0, 0.5, "px")).showIf(() -> !background.is("None"));
        border = add(new Setting.Mode("Border", "Style default", "Style default", "None", "Subtle", "Accent", "Neon glow"))
                .showIf(() -> !background.is("None"));
        accentText = add(new Setting.Bool("Accent colored values", true));
        locked = add(new Setting.Bool("Lock position", false));
        anchor = add(new Setting.Num("anchor", 1, 0, 1, 1, "")).showIf(() -> false);
    }

    /** Unscaled size in GUI pixels. */
    public abstract float width();

    public abstract float height();

    /** Draws at (x, y) in the already-scaled space. editing = drawn inside the HUD editor (show sample data). */
    protected abstract void draw(float x, float y, boolean editing);

    /** Hidden when there is nothing to show (e.g. Target HUD without a target), except in the editor. */
    protected boolean hasContent() {
        return true;
    }

    public void resetPosition() {
        posX.set(defX);
        posY.set(defY);
        anchor.set(1.0);
        scale.set(1.0);
    }

    private boolean legacy() {
        return anchor.f() < 0.5f;
    }

    /** Left edge on screen: always inside the screen, whatever the resolution or the element's width. */
    public float screenX(ScaledResolution sr) {
        return place(posX.f(), sr.getScaledWidth(), width() * scale.f());
    }

    public float screenY(ScaledResolution sr) {
        return place(posY.f(), sr.getScaledHeight(), height() * scale.f());
    }

    private float place(float f, float screen, float size) {
        float free = Math.max(0f, screen - size);
        float v = legacy() ? f * screen : f * free;
        return Math.max(0f, Math.min(free, v));
    }

    /** Moves the element so its top-left corner is at (x, y) on a screen of sw x sh (GUI pixels). */
    public void moveTo(float x, float y, float sw, float sh) {
        float fx = sw - width() * scale.f(), fy = sh - height() * scale.f();
        posX.set(fx > 0.5f ? clamp01(x / fx) : 0.0);
        posY.set(fy > 0.5f ? clamp01(y / fy) : 0.0);
        anchor.set(1.0);
    }

    private static double clamp01(float v) {
        return Float.isNaN(v) ? 0.0 : Math.max(0.0, Math.min(1.0, v));
    }

    public void render(ScaledResolution sr, boolean editing) {
        if (!editing && !hasContent()) return;
        float s = scale.f();
        float x = screenX(sr), y = screenY(sr);
        GlStateManager.pushMatrix();
        GlStateManager.scale(s, s, 1f);
        // smooth text rasterised for the element's real on-screen size; the caller's font state is restored after
        float prevFont = Gfx.smoothScale();
        String prevWeight = Gfx.currentWeight();
        if (net.m1227.module.InterfaceModule.smoothHud()) Gfx.smoothFont(sf() * s);
        else Gfx.vanillaFont();
        Gfx.weight(net.m1227.ui.TtfFont.REGULAR);
        try {
            draw(x / s, y / s, editing);
        } finally {
            Gfx.smoothFont(prevFont);
            Gfx.weight(prevWeight);
            GlStateManager.popMatrix();
        }
        // a position from before 1.28: keep the element where it is, stored the new way (its size is known now)
        if (legacy()) moveTo(x, y, sr.getScaledWidth(), sr.getScaledHeight());
        GlStateManager.color(1f, 1f, 1f, 1f);
        org.lwjgl.opengl.GL11.glColor4f(1f, 1f, 1f, 1f); // raw glColor calls bypass GlStateManager's cache
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.showDebugInfo || mc.currentScreen instanceof HudEditorScreen) return;
        // 1.28.1: full 1227 screens (pause, settings, death...) have their own layout; the HUD under
        // them only collided with their titles and cards
        if (mc.currentScreen instanceof net.m1227.client.ui.UiScreen && !(mc.currentScreen instanceof net.m1227.client.menu.PauseScreen)) return;
        if (net.m1227.module.CinematicModule.hidesHud(this)) return;
        scaleFactor = e.resolution.getScaleFactor();
        long t0 = System.nanoTime();
        render(e.resolution, false);
        // 1.21: measured cost of this element (shown in the Performance Dashboard)
        costMs += ((System.nanoTime() - t0) / 1e6f - costMs) * 0.05f;
    }

    /** Smoothed time this element takes to draw, in ms per frame. */
    public float costMs;
    /** GUI scale of the frame being drawn (read once per frame instead of per panel). */
    private static int scaleFactor;

    private static int sf() {
        if (scaleFactor <= 0) scaleFactor = Gfx.guiScale();
        return scaleFactor;
    }

    // ------------------------------------------------------------ helpers

    protected void panel(float x, float y, float w, float h) {
        String b = background.get();
        if (b.equals("None")) return;
        float r = Math.min(radius.f(), Math.min(w, h) / 2f);
        boolean ownBorder = !border.is("Style default");
        if (b.equals("Liquid Glass")) {
            // clear, slightly magnifying glass with a bright rim (same look as the Liquid Glass menu)
            int sf = sf();
            Glass.panel(x, y, w, h, Math.max(r, 0.5f) * 1.25f, scale.f(), net.m1227.ui.Theme.hudTint(), bgOpacity.f() * 0.38f,
                    net.m1227.ui.Theme.hudBlurPx() * scale.f() * sf * 0.4f, 0.03f);
        } else if (b.equals("Glass")) {
            int sf = sf();
            Glass.panel(x, y, w, h, Math.max(r, 0.5f), scale.f(), net.m1227.ui.Theme.hudTint(), bgOpacity.f() * 0.75f,
                    net.m1227.ui.Theme.hudBlurPx() * scale.f() * sf * 0.5f);
            if (!ownBorder) Gfx.roundedOutline(x, y, w, h, r, 0.6f, Gfx.alpha(0xFFFFFFFF, 0.12f * net.m1227.ui.Theme.border()));
        } else if (b.equals("Accent bar")) {
            Gfx.roundedRect(x, y, w, h, r, Gfx.alpha(0xFF0B0C11, bgOpacity.f()));
            Gfx.roundedRect(x, y + 2f, 1.6f, h - 4f, 0.8f, accent());
        } else if (b.equals("Outline")) {
            Gfx.roundedRect(x, y, w, h, r, Gfx.alpha(0xFF0B0C11, bgOpacity.f() * 0.45f));
            if (!ownBorder) Gfx.roundedOutline(x, y, w, h, r, 0.8f, Gfx.alpha(accent(), 0.85f));
        } else if (b.equals("Gradient")) {
            int alt = 0xFF000000 | ClientModule.accentAlt();
            Gfx.roundedRect(x, y, w, h, r, Gfx.alpha(0xFF0B0C11, bgOpacity.f()));
            Gfx.gradientH(x + Math.max(2f, r * 0.5f), y + 0.5f, w - Math.max(4f, r), 1f, accent(), alt);
            if (!ownBorder) Gfx.roundedOutline(x, y, w, h, r, 0.5f, Gfx.alpha(0xFFFFFFFF, 0.08f));
        } else if (b.equals("Neon")) {
            // deep dark plate, tinted by the accent, with a soft glowing rim
            Gfx.roundedRect(x, y, w, h, r, Gfx.alpha(Gfx.mix(0xFF07060C, accent(), 0.08f), bgOpacity.f()));
            if (!ownBorder) neonRim(x, y, w, h, r);
        } else {
            Gfx.roundedRect(x, y, w, h, r, Gfx.alpha(0xFF0B0C11, bgOpacity.f()));
            // 1.28.1: a faint rim keeps dark plates readable over dark scenes (night, caves, the End)
            if (!ownBorder) Gfx.roundedOutline(x, y, w, h, r, 0.5f, Gfx.alpha(0xFFFFFFFF, 0.07f * net.m1227.ui.Theme.border()));
        }
        if (ownBorder) {
            String m = border.get();
            if (m.equals("Subtle")) Gfx.roundedOutline(x, y, w, h, r, 0.6f, Gfx.alpha(0xFFFFFFFF, 0.14f));
            else if (m.equals("Accent")) Gfx.roundedOutline(x, y, w, h, r, 0.8f, Gfx.alpha(accent(), 0.9f));
            else if (m.equals("Neon glow")) neonRim(x, y, w, h, r);
        }
    }

    /** Accent outline with a soft glow outside it (four widening, fading outlines). */
    private void neonRim(float x, float y, float w, float h, float r) {
        int c = accent();
        for (int i = 3; i >= 1; i--) {
            float g = i * 0.9f;
            Gfx.roundedOutline(x - g, y - g, w + 2 * g, h + 2 * g, r + g, 0.9f, Gfx.alpha(c, 0.10f / i * 1.6f));
        }
        Gfx.roundedOutline(x, y, w, h, r, 0.8f, Gfx.alpha(c, 0.95f));
    }

    protected int accent() {
        return 0xFF000000 | ClientModule.accent();
    }

    protected int value() {
        return accentText.on() ? accent() : 0xFFFFFFFF;
    }

    protected static final int LABEL = 0xFFA9ADBA;
}
