package net.m1227.hud;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.m1227.core.Category;
import net.m1227.core.ConfigManager;
import net.m1227.core.Module;
import net.m1227.core.ModuleManager;
import net.m1227.module.ClientModule;
import net.m1227.ui.Gfx;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Mouse;

/**
 * HUD layout editor. Drag elements to move them (they snap to screen
 * edges, the centre lines and other elements; hold Alt to place freely), drag the
 * corner handle or scroll over one to resize, right-click to reset it. The chips at
 * the top turn elements on and off. The toolbars at the bottom shrink to fit small
 * screens and large GUI scales.
 */
public final class HudEditorScreen extends GuiScreen {
    private static final float SNAP = 4f;
    private final List<HudModule> huds = new ArrayList<HudModule>();
    /** Everything shown as an on/off chip: the movable elements plus HUD modules that draw elsewhere (island, crosshair...). */
    private final List<Module> chips = new ArrayList<Module>();
    private HudModule dragging, selected, resizing;
    /** Size of the corner handle that resizes an element. */
    private static final float GRIP = 5f;
    /** Toolbar scale (1 = full size; smaller on narrow screens) and how far the help text pushes the bars up. */
    private float tb = 1f, barShift;
    private float offX, offY;
    private float guideX = -1, guideY = -1;
    private long opened;

    public HudEditorScreen() {
        for (Module m : ModuleManager.inCategory(Category.HUD)) {
            if (m instanceof HudModule) huds.add((HudModule) m);
            if (m.toggleable()) chips.add(m);
        }
    }

    @Override
    public void initGui() {
        opened = System.currentTimeMillis();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private int accent() {
        return 0xFF000000 | ClientModule.accent();
    }

    // ------------------------------------------------------------- undo and preview (1.27.3)

    /** Layouts before each change (newest last), for Ctrl+Z. */
    private final java.util.ArrayDeque<com.google.gson.JsonObject> undo = new java.util.ArrayDeque<com.google.gson.JsonObject>();
    private long lastUndoPush;
    /** Preview: the HUD as it looks in game, without grid, frames and bars (P toggles). */
    private boolean preview;
    private com.google.gson.JsonObject dragStart;

    /** Remembers the layout before a change; repeated small changes (scroll, nudges) share one step. */
    private void pushUndo(boolean merge) {
        long now = System.currentTimeMillis();
        if (merge && now - lastUndoPush < 700 && !undo.isEmpty()) {
            lastUndoPush = now;
            return;
        }
        lastUndoPush = merge ? now : 0L;
        undo.addLast(HudLayouts.capture());
        while (undo.size() > 30) undo.removeFirst();
    }

    private void undoLast() {
        if (undo.isEmpty()) return;
        HudLayouts.apply(undo.removeLast());
        lastUndoPush = 0L;
        selected = null;
    }

    private ScaledResolution sr() {
        return new ScaledResolution(mc);
    }

    private HudModule at(int mx, int my) {
        ScaledResolution sr = sr();
        for (int i = huds.size() - 1; i >= 0; i--) {
            HudModule h = huds.get(i);
            if (!h.isEnabled()) continue;
            float x = h.screenX(sr), y = h.screenY(sr), w = h.width() * h.scale.f(), hh = h.height() * h.scale.f();
            if (mx >= x && mx <= x + w && my >= y && my <= y + hh) return h;
        }
        return null;
    }

    // ------------------------------------------------------------- chips

    /** The element drawer is closed by default so it never covers elements placed at the top. */
    private boolean chipsOpen;

    private String drawerLabel() {
        int on = 0;
        for (Module m : chips) if (m.isEnabled()) on++;
        return "Elements  \u00b7  " + on + " on";
    }

    private float[] drawerPill() {
        float w = Gfx.textWidth(drawerLabel()) + 26;
        return new float[]{(width - w) / 2f, 4, w};
    }

    private float chipsY() {
        return 6;
    }

    /** Chip rectangles {x, y, w} laid out in centred rows. */
    private float[][] chipRects() {
        float[][] r = new float[chips.size()][];
        float maxW = width - 40, rowY = 24;
        int i = 0;
        while (i < chips.size()) {
            int j = i;
            float total = 0;
            while (j < chips.size()) {
                float w = Gfx.textWidth(chips.get(j).name) + 16;
                if (total + w > maxW && j > i) break;
                total += w + 4;
                j++;
            }
            float cx = (width - total + 4) / 2f;
            for (int k = i; k < j; k++) {
                float w = Gfx.textWidth(chips.get(k).name) + 16;
                r[k] = new float[]{cx, rowY, w};
                cx += w + 4;
            }
            rowY += 18;
            i = j;
        }
        return r;
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        // 1.28: the editor's own UI uses the smooth 1227 typeface (each element sets its own font)
        Gfx.smoothFont(sr().getScaleFactor());
        try {
            drawEditor(mx, my, pt);
        } finally {
            Gfx.vanillaFont();
        }
    }

    private void drawEditor(int mx, int my, float pt) {
        ScaledResolution sr = sr();
        float in = Math.min(1f, (System.currentTimeMillis() - opened) / 200f);
        if (preview) {
            for (HudModule h : huds) if (h.isEnabled()) h.render(sr, true);
            String t = "Preview  \u00b7  P to edit again";
            float tw = Gfx.textWidth(t);
            Gfx.roundedRect((width - tw) / 2f - 8, 6, tw + 16, 14, 7, Gfx.alpha(0xFF0B0C11, 0.7f));
            Gfx.text(t, (width - tw) / 2f, 9.5f, 0xFFA9ADBA);
            super.drawScreen(mx, my, pt);
            return;
        }
        Gfx.rect(0, 0, width, height, Gfx.alpha(0xFF05060A, 0.35f * in));
        // dot grid + centre lines
        int dot = Gfx.alpha(0xFFFFFFFF, 0.06f * in);
        for (int gx = 10; gx < width; gx += 10) {
            for (int gy = 10; gy < height; gy += 10) Gfx.rect(gx, gy, 1, 1, dot);
        }
        Gfx.rect(width / 2f - 0.5f, 0, 1, height, Gfx.alpha(0xFFFFFFFF, 0.08f * in));
        Gfx.rect(0, height / 2f - 0.5f, width, 1, Gfx.alpha(0xFFFFFFFF, 0.08f * in));

        HudModule hover = dragging != null ? dragging : at(mx, my);
        for (HudModule h : huds) {
            if (!h.isEnabled()) continue;
            h.render(sr, true);
            float x = h.screenX(sr), y = h.screenY(sr), w = h.width() * h.scale.f(), hh = h.height() * h.scale.f();
            int c = h == hover || h == selected ? accent() : Gfx.alpha(0xFFFFFFFF, 0.25f);
            Gfx.rect(x - 1, y - 1, w + 2, 1, c);
            Gfx.rect(x - 1, y + hh, w + 2, 1, c);
            Gfx.rect(x - 1, y, 1, hh, c);
            Gfx.rect(x + w, y, 1, hh, c);
            if ((h == hover || h == selected) && !h.locked.on()) {
                // resize grip in the bottom-right corner
                Gfx.roundedRect(x + w - GRIP + 1, y + hh - GRIP + 1, GRIP, GRIP, 1.5f, accent());
                Gfx.rect(x + w - GRIP + 2.5f, y + hh - 1.5f, GRIP - 3, 0.6f, 0xFFFFFFFF);
            }
            if (h == hover) {
                String lbl = h.name + "  " + Math.round(h.scale.f() * 100) + "%" + (h.locked.on() ? "  \u00b7  locked" : "");
                float ly = y > 14 ? y - 11 : y + hh + 3;
                Gfx.roundedRect(x - 1, ly - 1, Gfx.textWidth(lbl) + 6, 10, 3, Gfx.alpha(0xFF0B0C11, 0.85f));
                Gfx.text(lbl, x + 2, ly, 0xFFFFFFFF);
            }
        }
        if (dragging != null || resizing != null) {
            if (guideX >= 0) Gfx.rect(guideX - 0.5f, 0, 1, height, Gfx.alpha(accent(), 0.8f));
            if (guideY >= 0) Gfx.rect(0, guideY - 0.5f, width, 1, Gfx.alpha(accent(), 0.8f));
        }

        // element drawer: one pill at the top; open, it lists every element as an on/off chip
        {
            float[] p = drawerPill();
            boolean over = mx >= p[0] && mx <= p[0] + p[2] && my >= p[1] && my <= p[1] + 14;
            Gfx.roundedRect(p[0], p[1], p[2], 14, 7, Gfx.alpha(chipsOpen || over ? accent() : 0xFF15171F, 0.9f));
            Gfx.text(drawerLabel(), p[0] + 8, p[1] + 3.5f, 0xFFFFFFFF);
            Gfx.chevron(p[0] + p[2] - 8, p[1] + 7, chipsOpen ? 180 : 0, 0xFFFFFFFF);
        }
        if (chipsOpen) {
            float[][] cr = chipRects();
            float bottom = 0;
            for (float[] r : cr) bottom = Math.max(bottom, r[1] + 14);
            Gfx.roundedRect(14, 20, width - 28, bottom - 16, 8, Gfx.alpha(0xFF0B0C11, 0.88f));
            for (int i = 0; i < chips.size(); i++) {
                Module h = chips.get(i);
                float[] r = cr[i];
                boolean over = mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + 14;
                int bg = h.isEnabled() ? Gfx.alpha(accent(), over ? 0.95f : 0.8f) : Gfx.alpha(0xFF1D2029, over ? 0.95f : 0.85f);
                Gfx.roundedRect(r[0], r[1], r[2], 14, 7, bg);
                Gfx.text(h.name, r[0] + 8, r[1] + 3.5f, h.isEnabled() ? 0xFFFFFFFF : 0xFFA9ADBA);
            }
        }
        // bottom toolbars: scaled down around the bottom centre when the screen is too narrow for them
        layoutToolbar();
        net.minecraft.client.renderer.GlStateManager.pushMatrix();
        net.minecraft.client.renderer.GlStateManager.translate(width / 2f, height, 0f);
        net.minecraft.client.renderer.GlStateManager.scale(tb, tb, 1f);
        net.minecraft.client.renderer.GlStateManager.translate(-width / 2f, -height, 0f);
        int tmx = (int) tbX(mx), tmy = (int) tbY(my);
        drawLayoutBar(tmx, tmy);
        drawPresetBar(tmx, tmy);
        drawStyleBar(tmx, tmy);
        java.util.List<String> lines = helpLines();
        for (int i = 0; i < lines.size(); i++) {
            String l = lines.get(i);
            float hw = Gfx.textWidth(l), ly = height - 20 - (lines.size() - 1 - i) * 12;
            Gfx.roundedRect((width - hw) / 2f - 8, ly, hw + 16, 13, 6.5f, Gfx.alpha(0xFF0B0C11, 0.85f));
            Gfx.text(l, (width - hw) / 2f, ly + 3f, 0xFFA9ADBA);
        }
        net.minecraft.client.renderer.GlStateManager.popMatrix();
        super.drawScreen(mx, my, pt);
    }

    private static final String HELP = "Drag to move  ·  Alt: no snap  ·  Corner or scroll: resize  ·  Arrows nudge (Shift x10)  ·  C centre  ·  H hide"
            + "  ·  Right-click reset  ·  Middle-click lock  ·  Ctrl+Z undo  ·  P preview  ·  Esc save";

    /** Help text wrapped to the toolbar width (one line on wide screens). */
    private java.util.List<String> helpLines() {
        return Gfx.wrap(HELP, width / tb - 24);
    }

    /** Works out the toolbar scale and how many help lines push the bars up. */
    private void layoutToolbar() {
        float need = 0f;
        for (int i = 0; i < LAYOUT_BTNS.length; i++) need += 48f;
        need += 16f;
        float p = Gfx.textWidth("Ready layouts") + 8f;
        for (int i = 0; i < HudLayouts.PRESETS.length + 2; i++) p += presetW(i) + 4f;
        float st = Gfx.textWidth("Style (all)") + 8f;
        for (String t : HudLayouts.STYLES) st += Gfx.textWidth(t) + 18f;
        // the labels sit left of centred bars, so they need twice their width of room
        need = Math.max(need, Math.max(p + Gfx.textWidth("Ready layouts"), st + Gfx.textWidth("Style (all)")));
        tb = Math.max(0.5f, Math.min(1f, (width - 12f) / need));
        barShift = (helpLines().size() - 1) * 12f;
    }

    private float tbX(float mx) {
        return (mx - width / 2f) / tb + width / 2f;
    }

    private float tbY(float my) {
        return (my - height) / tb + height;
    }

    /** Bottom-right resize grip of an element, in screen coordinates. */
    private boolean onGrip(HudModule h, int mx, int my) {
        if (h == null || h.locked.on() || !h.isEnabled()) return false;
        ScaledResolution sr = sr();
        float x = h.screenX(sr) + h.width() * h.scale.f(), y = h.screenY(sr) + h.height() * h.scale.f();
        return mx >= x - GRIP - 1 && mx <= x + 2 && my >= y - GRIP - 1 && my <= y + 2;
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        // hit areas are measured with the same font they are drawn with
        Gfx.smoothFont(sr().getScaleFactor());
        try {
            click(mx, my, button);
        } finally {
            Gfx.vanillaFont();
        }
    }

    private void click(int mx, int my, int button) throws IOException {
        if (preview) return;
        layoutToolbar();
        int tmx = (int) tbX(mx), tmy = (int) tbY(my);
        if (button == 0 && clickPresetBar(tmx, tmy)) return;
        if (button == 0 && clickStyleBar(tmx, tmy)) return;
        if (button == 0 && clickLayoutBar(tmx, tmy)) return;
        // the grip of the selected (or hovered) element wins over whatever is under it
        HudModule g = onGrip(selected, mx, my) ? selected : onGrip(at(mx, my), mx, my) ? at(mx, my) : null;
        if (button == 0 && g != null) {
            pushUndo(false);
            selected = g;
            resizing = g;
            return;
        }
        float[] p = drawerPill();
        if (mx >= p[0] && mx <= p[0] + p[2] && my >= p[1] && my <= p[1] + 14) {
            chipsOpen = !chipsOpen;
            return;
        }
        if (chipsOpen) {
            float[][] cr = chipRects();
            for (int i = 0; i < chips.size(); i++) {
                float[] r = cr[i];
                if (mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + 14) {
                    pushUndo(false);
                    chips.get(i).toggle();
                    return;
                }
            }
            // a click anywhere else closes the drawer (and does nothing else)
            chipsOpen = false;
            return;
        }
        HudModule h = at(mx, my);
        if (h == null) return;
        if (button == 2 || (button == 1 && !h.locked.on())) pushUndo(false);
        // a drag only becomes an undo step once the element actually moves
        if (button == 0 && !h.locked.on()) dragStart = HudLayouts.capture();
        if (button == 2) {
            h.locked.set(!h.locked.on());
            ConfigManager.markDirty();
            return;
        }
        if (h.locked.on()) return;
        if (button == 1) {
            h.resetPosition();
            ConfigManager.markDirty();
            return;
        }
        if (button == 0) {
            ScaledResolution sr = sr();
            selected = h;
            dragging = h;
            offX = mx - h.screenX(sr);
            offY = my - h.screenY(sr);
            huds.remove(h);
            huds.add(h); // draw on top
        }
    }

    @Override
    protected void mouseClickMove(int mx, int my, int button, long time) {
        if (resizing != null) {
            ScaledResolution sr = sr();
            float x = resizing.screenX(sr), y = resizing.screenY(sr);
            float base = Math.max(1f, resizing.width());
            resizing.scale.setClamped((mx - x) / base);
            // keep the top-left corner where it was while the size changes
            resizing.moveTo(x, y, width, height);
            guideX = x + resizing.width() * resizing.scale.f();
            guideY = -1;
            return;
        }
        if (dragging == null) return;
        if (dragStart != null) {
            undo.addLast(dragStart);
            while (undo.size() > 30) undo.removeFirst();
            dragStart = null;
            lastUndoPush = 0L;
        }
        float w = dragging.width() * dragging.scale.f(), h = dragging.height() * dragging.scale.f();
        float x = mx - offX, y = my - offY;
        guideX = guideY = -1;
        // snap candidates: edges, centre, other elements (Alt places freely)
        if (!org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_LMENU)
                && !org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_RMENU)) {
            float[] xs = snapX(x, w);
            x = xs[0];
            guideX = xs[1];
            float[] ys = snapY(y, h);
            y = ys[0];
            guideY = ys[1];
        }
        x = Math.max(0, Math.min(width - w, x));
        y = Math.max(0, Math.min(height - h, y));
        dragging.moveTo(x, y, width, height);
    }

    private float[] snapX(float x, float w) {
        List<Float> lines = new ArrayList<Float>();
        lines.add(2f);
        lines.add(width - 2f);
        lines.add(width / 2f);
        ScaledResolution sr = sr();
        for (HudModule o : huds) {
            if (o == dragging || !o.isEnabled()) continue;
            float ox = o.screenX(sr);
            lines.add(ox);
            lines.add(ox + o.width() * o.scale.f());
        }
        for (float l : lines) {
            if (Math.abs(x - l) < SNAP) return new float[]{l, l};
            if (Math.abs(x + w - l) < SNAP) return new float[]{l - w, l};
            if (Math.abs(x + w / 2f - l) < SNAP && l == width / 2f) return new float[]{l - w / 2f, l};
        }
        return new float[]{x, -1};
    }

    private float[] snapY(float y, float h) {
        List<Float> lines = new ArrayList<Float>();
        lines.add(2f);
        lines.add(height - 2f);
        lines.add(height / 2f);
        ScaledResolution sr = sr();
        for (HudModule o : huds) {
            if (o == dragging || !o.isEnabled()) continue;
            float oy = o.screenY(sr);
            lines.add(oy);
            lines.add(oy + o.height() * o.scale.f());
        }
        for (float l : lines) {
            if (Math.abs(y - l) < SNAP) return new float[]{l, l};
            if (Math.abs(y + h - l) < SNAP) return new float[]{l - h, l};
            if (Math.abs(y + h / 2f - l) < SNAP && l == height / 2f) return new float[]{l - h / 2f, l};
        }
        return new float[]{y, -1};
    }

    @Override
    protected void mouseReleased(int mx, int my, int state) {
        if (dragging != null || resizing != null) ConfigManager.markDirty();
        dragging = null;
        resizing = null;
        guideX = guideY = -1;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d == 0) return;
        int mx = Mouse.getEventX() * width / mc.displayWidth;
        int my = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        HudModule h = at(mx, my);
        if (h == null) return;
        if (h.locked.on() || preview) return;
        pushUndo(true);
        ScaledResolution sr = sr();
        float x = h.screenX(sr), y = h.screenY(sr);
        h.scale.setClamped(h.scale.f() + (d > 0 ? 0.05 : -0.05));
        h.moveTo(x, y, width, height); // grows from its top-left corner instead of jumping
        ConfigManager.markDirty();
    }

    /**
     * Keyboard: arrows move the last clicked element 1 px (Shift: 10 px), C centres it
     * horizontally, H hides it (turns it off).
     */
    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == org.lwjgl.input.Keyboard.KEY_P) {
            preview = !preview;
            return;
        }
        if (key == org.lwjgl.input.Keyboard.KEY_Z && GuiScreen.isCtrlKeyDown()) {
            undoLast();
            return;
        }
        HudModule h = selected;
        if (h != null && h.isEnabled() && !h.locked.on()) {
            ScaledResolution sr = sr();
            float step = org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_LSHIFT) ? 10f : 1f;
            float x = h.screenX(sr), y = h.screenY(sr);
            float w = h.width() * h.scale.f(), hh = h.height() * h.scale.f();
            boolean moved = true;
            if (key == org.lwjgl.input.Keyboard.KEY_LEFT) x -= step;
            else if (key == org.lwjgl.input.Keyboard.KEY_RIGHT) x += step;
            else if (key == org.lwjgl.input.Keyboard.KEY_UP) y -= step;
            else if (key == org.lwjgl.input.Keyboard.KEY_DOWN) y += step;
            else if (key == org.lwjgl.input.Keyboard.KEY_C) x = (width - w) / 2f;
            else if (key == org.lwjgl.input.Keyboard.KEY_H && h.toggleable()) {
                pushUndo(false);
                h.setEnabled(false);
                selected = null;
                moved = false;
            } else moved = false;
            if (moved) {
                pushUndo(true);
                x = Math.max(0, Math.min(width - w, x));
                y = Math.max(0, Math.min(height - hh, y));
                h.moveTo(x, y, width, height);
                ConfigManager.markDirty();
                return;
            }
        }
        super.keyTyped(c, key);
    }

    @Override
    public void onGuiClosed() {
        ConfigManager.markDirty();
    }

    // ------------------------------------------------------------- layout slots

    private static final String[] LAYOUT_BTNS = {"Save 1", "Save 2", "Save 3", "Load 1", "Load 2", "Load 3", "Copy", "Paste"};

    private float[] layoutRect(int i) {
        float bw = 44f, gap = 4f, total = LAYOUT_BTNS.length * (bw + gap) - gap + 16f;
        float x0 = (width - total) / 2f;
        float extra = i >= 3 ? 8f : 0f;
        extra += i >= 6 ? 8f : 0f;
        return new float[]{x0 + i * (bw + gap) + extra, height - 40 - barShift, bw};
    }

    private void drawLayoutBar(int mx, int my) {
        for (int i = 0; i < LAYOUT_BTNS.length; i++) {
            float[] r = layoutRect(i);
            boolean over = mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + 14;
            boolean load = i >= 3 && i < 6;
            boolean empty = load && !net.m1227.hud.HudLayouts.hasSlotCached(i - 2);
            Gfx.roundedRect(r[0], r[1], r[2], 14, 7, Gfx.alpha(over && !empty ? accent() : 0xFF15171F, over ? 0.9f : 0.85f));
            String t = LAYOUT_BTNS[i];
            Gfx.text(t, r[0] + (r[2] - Gfx.textWidth(t)) / 2f, r[1] + 3.5f, empty ? 0xFF5A5E6A : (over ? 0xFFFFFFFF : 0xFFA9ADBA));
        }
    }

    private boolean clickLayoutBar(int mx, int my) {
        for (int i = 0; i < LAYOUT_BTNS.length; i++) {
            float[] r = layoutRect(i);
            if (mx < r[0] || mx > r[0] + r[2] || my < r[1] || my > r[1] + 14) continue;
            if (i >= 3 && i != 6) pushUndo(false); // loading or pasting replaces the layout
            if (i < 3) net.m1227.hud.HudLayouts.save(i + 1);
            else if (i < 6) net.m1227.hud.HudLayouts.load(i - 2);
            else if (i == 6) net.m1227.hud.HudLayouts.copy();
            else net.m1227.hud.HudLayouts.paste();
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------- ready layouts

    /** Ready layouts, then "Reset all" (every element back to its default place and size), then "Undo". */
    private static String presetName(int i) {
        if (i < HudLayouts.PRESETS.length) return HudLayouts.PRESETS[i];
        return i == HudLayouts.PRESETS.length ? "Reset all" : "Undo";
    }

    private float[] presetRect(int i) {
        int n = HudLayouts.PRESETS.length + 2; // + Reset all, Undo
        float gap = 4f, total = 0f;
        for (int k = 0; k < n; k++) total += presetW(k) + gap;
        total -= gap;
        float x = (width - total) / 2f;
        for (int k = 0; k < i; k++) x += presetW(k) + gap;
        return new float[]{x, height - 58 - barShift, presetW(i)};
    }

    private float presetW(int i) {
        return Gfx.textWidth(presetName(i)) + 14;
    }

    private void drawPresetBar(int mx, int my) {
        int n = HudLayouts.PRESETS.length + 2;
        float[] first = presetRect(0);
        Gfx.text("Ready layouts", first[0] - Gfx.textWidth("Ready layouts") - 8, first[1] + 3.5f, 0xFF7A7F8D);
        for (int i = 0; i < n; i++) {
            float[] r = presetRect(i);
            boolean isUndo = i == n - 1;
            boolean off = isUndo && undo.isEmpty();
            boolean over = !off && mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + 14;
            Gfx.roundedRect(r[0], r[1], r[2], 14, 7, Gfx.alpha(over ? accent() : 0xFF15171F, over ? 0.9f : 0.85f));
            String t = presetName(i);
            Gfx.text(t, r[0] + 7, r[1] + 3.5f, off ? 0xFF5A5E6A : (over ? 0xFFFFFFFF : 0xFFA9ADBA));
        }
    }

    private boolean clickPresetBar(int mx, int my) {
        int n = HudLayouts.PRESETS.length + 2;
        for (int i = 0; i < n; i++) {
            float[] r = presetRect(i);
            if (mx < r[0] || mx > r[0] + r[2] || my < r[1] || my > r[1] + 14) continue;
            if (i == n - 1) {
                undoLast();
            } else if (i == n - 2) {
                pushUndo(false);
                for (HudModule h : huds) if (!h.locked.on()) h.resetPosition();
                ConfigManager.markDirty();
                selected = null;
            } else {
                pushUndo(false); // a ready layout can always be undone
                HudLayouts.applyPreset(HudLayouts.PRESETS[i]);
                selected = null;
            }
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------- styles

    private float[] styleRect(int i) {
        float gap = 4f, total = 0f;
        for (String t : HudLayouts.STYLES) total += Gfx.textWidth(t) + 14 + gap;
        total -= gap;
        float x = (width - total) / 2f;
        for (int k = 0; k < i; k++) x += Gfx.textWidth(HudLayouts.STYLES[k]) + 14 + gap;
        return new float[]{x, height - 76 - barShift, Gfx.textWidth(HudLayouts.STYLES[i]) + 14};
    }

    private void drawStyleBar(int mx, int my) {
        float[] first = styleRect(0);
        Gfx.text("Style (all)", first[0] - Gfx.textWidth("Style (all)") - 8, first[1] + 3.5f, 0xFF7A7F8D);
        for (int i = 0; i < HudLayouts.STYLES.length; i++) {
            float[] r = styleRect(i);
            boolean over = mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + 14;
            Gfx.roundedRect(r[0], r[1], r[2], 14, 7, Gfx.alpha(over ? accent() : 0xFF15171F, over ? 0.9f : 0.85f));
            Gfx.text(HudLayouts.STYLES[i], r[0] + 7, r[1] + 3.5f, over ? 0xFFFFFFFF : 0xFFA9ADBA);
        }
    }

    private boolean clickStyleBar(int mx, int my) {
        for (int i = 0; i < HudLayouts.STYLES.length; i++) {
            float[] r = styleRect(i);
            if (mx < r[0] || mx > r[0] + r[2] || my < r[1] || my > r[1] + 14) continue;
            pushUndo(false);
            HudLayouts.applyStyle(HudLayouts.STYLES[i]);
            return true;
        }
        return false;
    }
}
