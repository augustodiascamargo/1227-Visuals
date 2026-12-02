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
 * corner handle or scroll over one to resize, right-click to reset it.
 * <p>
 * 1.28.1: everything else lives in one small dock at the bottom (Elements, Layouts,
 * Style, Undo, help and Done); each opens a menu above it only when clicked, so the
 * screen stays clear for the HUD itself. The dock steps aside while an element is moved.
 */
public final class HudEditorScreen extends GuiScreen {
    private static final float SNAP = 4f;
    private final List<HudModule> huds = new ArrayList<HudModule>();
    /** Everything shown as an on/off chip: the movable elements plus HUD modules that draw elsewhere (island, crosshair...). */
    private final List<Module> chips = new ArrayList<Module>();
    private HudModule dragging, selected, resizing;
    /** Size of the corner handle that resizes an element. */
    private static final float GRIP = 5f;
    /** Dock scale (1 = full size; smaller on narrow or short screens). */
    private float tb = 1f;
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

    // ------------------------------------------------------------- dock and menus (1.28.1)

    /** A clickable area of the dock or of the open menu, in dock space. */
    private static final class Btn {
        final float x, y, w, h;
        final Runnable run;

        Btn(float x, float y, float w, float h, Runnable run) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.run = run;
        }

        boolean in(float mx, float my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private final List<Btn> btns = new ArrayList<Btn>();
    private static final String[] DOCK = {"Elements", "Layouts", "Style", "Undo", "?", "Done"};
    private static final int NONE = 0, ELEMENTS = 1, LAYOUTS = 2, STYLE = 3, HELP = 4;
    private static final String[] HELP_LINES = {"Drag: move  \u00b7  hold Alt: no snapping", "Corner grip or scroll: resize",
            "Right-click: reset  \u00b7  middle-click: lock", "Arrows: nudge (Shift x10)  \u00b7  C: centre", "H: hide  \u00b7  P: preview  \u00b7  Ctrl+Z: undo",
            "Esc or Done: save and close"};
    private static final float DH = 18f, ROW = 13f, CAP = 12f;
    /** Open menu (NONE when closed). */
    private int menu;
    /** Dock rectangle in dock space, so a click on its background does not reach the HUD behind. */
    private float dockX, dockY, dockW;

    private int enabledCount() {
        int on = 0;
        for (Module m : chips) if (m.isEnabled()) on++;
        return on;
    }

    private float btnW(int i) {
        if (i == 4) return 16f;
        float w = Gfx.textWidth(DOCK[i]) + 16f;
        if (i == 0) w += Gfx.textWidth(String.valueOf(enabledCount())) + 8f;
        return w;
    }

    private float dockWidth() {
        float w = 6f + 6f; // padding + divider before Undo
        for (int i = 0; i < DOCK.length; i++) w += btnW(i) + 2f;
        return w;
    }

    /** Height of the tallest menu, so the dock scale leaves room for it on short screens. */
    private float tallestMenu() {
        return CAP * 2 + ROW * (HudLayouts.PRESETS.length + 1 + 3 + 2) + 16f;
    }

    private float tbX(float mx) {
        return (mx - width / 2f) / tb + width / 2f;
    }

    private float tbY(float my) {
        return (my - height) / tb + height;
    }

    /** Left and right edges of the screen in dock space. */
    private float spaceL() {
        return width / 2f - width / 2f / tb + 6f;
    }

    private float spaceR() {
        return width / 2f + width / 2f / tb - 6f;
    }

    private void drawDock(int mx, int my) {
        btns.clear();
        if (dragging != null || resizing != null) {
            menu = NONE; // out of the way while an element moves
            return;
        }
        float dw = dockWidth();
        tb = Math.max(0.5f, Math.min(1f, Math.min((width - 12f) / dw, (height - 20f) / (DH + 14f + tallestMenu()))));
        net.minecraft.client.renderer.GlStateManager.pushMatrix();
        net.minecraft.client.renderer.GlStateManager.translate(width / 2f, height, 0f);
        net.minecraft.client.renderer.GlStateManager.scale(tb, tb, 1f);
        net.minecraft.client.renderer.GlStateManager.translate(-width / 2f, -height, 0f);
        float tmx = tbX(mx), tmy = tbY(my);
        dockX = (width - dw) / 2f;
        dockY = height - DH - 8f;
        dockW = dw;
        Gfx.roundedRect(dockX, dockY, dw, DH, DH / 2f, Gfx.alpha(0xFF0E0F14, 0.94f));
        Gfx.roundedOutline(dockX, dockY, dw, DH, DH / 2f, 0.6f, Gfx.alpha(0xFFFFFFFF, 0.09f));
        float cx = dockX + 3f, anchor = width / 2f;
        for (int i = 0; i < DOCK.length; i++) {
            if (i == 3) {
                Gfx.rect(cx + 2f, dockY + 5f, 0.7f, DH - 10f, Gfx.alpha(0xFFFFFFFF, 0.14f));
                cx += 6f;
            }
            final int idx = i;
            float w = btnW(i), by = dockY + 2f, bh = DH - 4f;
            boolean over = tmx >= cx && tmx <= cx + w && tmy >= by && tmy <= by + bh;
            boolean open = menu == i + 1;
            boolean off = i == 3 && undo.isEmpty();
            int bg = i == 5 ? Gfx.alpha(accent(), over ? 1f : 0.85f) : open ? Gfx.alpha(accent(), 0.85f) : over && !off ? 0x1AFFFFFF : 0;
            if (bg != 0) Gfx.roundedRect(cx, by, w, bh, bh / 2f, bg);
            int tc = off ? 0xFF5A5E6A : (i == 5 || open || over) ? 0xFFFFFFFF : 0xFFB4B8C4;
            if (i == 0) {
                Gfx.text(DOCK[i], cx + 8f, by + 3.5f, tc);
                String n = String.valueOf(enabledCount());
                float nx = cx + 8f + Gfx.textWidth(DOCK[i]) + 5f, nw = Gfx.textWidth(n) + 6f;
                Gfx.roundedRect(nx - 3f, by + 2.5f, nw, 9f, 4.5f, open ? 0x33FFFFFF : Gfx.alpha(accent(), 0.85f));
                Gfx.text(n, nx, by + 3.5f, 0xFFFFFFFF);
            } else {
                Gfx.text(DOCK[i], cx + (w - Gfx.textWidth(DOCK[i])) / 2f, by + 3.5f, tc);
            }
            if (open) anchor = cx + w / 2f;
            btns.add(new Btn(cx, by, w, bh, new Runnable() {
                @Override
                public void run() {
                    dockClick(idx);
                }
            }));
            cx += w + 2f;
        }
        if (menu != NONE) drawMenu(anchor, tmx, tmy);
        net.minecraft.client.renderer.GlStateManager.popMatrix();
    }

    private void dockClick(int i) {
        if (i <= 2 || i == 4) {
            int m = i == 4 ? HELP : i + 1;
            menu = menu == m ? NONE : m;
        } else if (i == 3) {
            undoLast();
        } else {
            mc.displayGuiScreen(null); // Done: saved in onGuiClosed
        }
    }

    // ---- menus: a panel above the dock, centred on its button and kept on screen

    private float panelX, panelY, panelW, panelH;

    private void panel(float anchor, float w, float h) {
        float x = Math.max(spaceL(), Math.min(spaceR() - w, anchor - w / 2f));
        panelX = x;
        panelW = w;
        panelH = h;
        panelY = dockY - 6f - h;
        Gfx.roundedRect(x, panelY, w, h, 8f, Gfx.alpha(0xFF0E0F14, 0.95f));
        Gfx.roundedOutline(x, panelY, w, h, 8f, 0.6f, Gfx.alpha(0xFFFFFFFF, 0.09f));
    }

    private void caption(String t, float y) {
        Gfx.textScaled(t, panelX + 9f, y + 3f, 0.72f, 0xFF7A7F8D);
    }

    /** A full-width menu row; returns the next y. */
    private float row(String label, float y, float tmx, float tmy, boolean on, final Runnable run) {
        float x = panelX + 4f, w = panelW - 8f;
        boolean over = tmx >= x && tmx <= x + w && tmy >= y && tmy <= y + ROW;
        if (over) Gfx.roundedRect(x, y, w, ROW, 5f, 0x1AFFFFFF);
        if (on) Gfx.circle(x + w - 7f, y + ROW / 2f, 2f, accent());
        Gfx.text(label, x + 6f, y + 2.5f, over ? 0xFFFFFFFF : 0xFFD6D8E0);
        btns.add(new Btn(x, y, w, ROW, run));
        return y + ROW;
    }

    private void drawMenu(float anchor, float tmx, float tmy) {
        if (menu == ELEMENTS) {
            float maxW = Math.min(380f, spaceR() - spaceL());
            // chips in rows, left-aligned in the panel
            float x0 = 8f, cx = x0, cy = 0f, rowsW = 0f;
            float[] px = new float[chips.size()], py = new float[chips.size()], pw = new float[chips.size()];
            for (int i = 0; i < chips.size(); i++) {
                float w = Gfx.textWidth(chips.get(i).name) + 14f;
                if (cx + w > maxW - 8f && cx > x0) {
                    cx = x0;
                    cy += 17f;
                }
                px[i] = cx;
                py[i] = cy;
                pw[i] = w;
                cx += w + 4f;
                rowsW = Math.max(rowsW, cx);
            }
            float w = Math.min(maxW, rowsW + 4f), h = cy + 14f + CAP + 12f;
            panel(anchor, w, h);
            caption("CLICK TO SHOW OR HIDE", panelY + 3f);
            float top = panelY + CAP + 5f;
            for (int i = 0; i < chips.size(); i++) {
                final Module m = chips.get(i);
                float x = panelX + px[i], y = top + py[i];
                boolean over = tmx >= x && tmx <= x + pw[i] && tmy >= y && tmy <= y + 14f;
                int bg = m.isEnabled() ? Gfx.alpha(accent(), over ? 0.95f : 0.8f) : over ? 0xFF2A2D38 : 0xFF1D2029;
                Gfx.roundedRect(x, y, pw[i], 14f, 7f, bg);
                Gfx.text(m.name, x + 7f, y + 3f, m.isEnabled() ? 0xFFFFFFFF : 0xFFA9ADBA);
                btns.add(new Btn(x, y, pw[i], 14f, new Runnable() {
                    @Override
                    public void run() {
                        pushUndo(false);
                        m.toggle();
                    }
                }));
            }
        } else if (menu == LAYOUTS) {
            panel(anchor, 156f, tallestMenu());
            float y = panelY + 3f;
            caption("READY LAYOUTS", y);
            y += CAP;
            for (final String name : HudLayouts.PRESETS) {
                y = row(name, y, tmx, tmy, false, new Runnable() {
                    @Override
                    public void run() {
                        pushUndo(false);
                        HudLayouts.applyPreset(name);
                        selected = null;
                        menu = NONE;
                    }
                });
            }
            y = row("Reset all positions", y, tmx, tmy, false, new Runnable() {
                @Override
                public void run() {
                    pushUndo(false);
                    for (HudModule h : huds) if (!h.locked.on()) h.resetPosition();
                    ConfigManager.markDirty();
                    selected = null;
                    menu = NONE;
                }
            });
            y += 2f;
            caption("YOUR LAYOUTS", y);
            y += CAP;
            for (int i = 1; i <= 3; i++) y = slotRow(i, y, tmx, tmy);
            y = row("Copy to clipboard", y, tmx, tmy, false, new Runnable() {
                @Override
                public void run() {
                    HudLayouts.copy();
                    menu = NONE;
                }
            });
            row("Paste from clipboard", y, tmx, tmy, false, new Runnable() {
                @Override
                public void run() {
                    pushUndo(false);
                    HudLayouts.paste();
                    menu = NONE;
                }
            });
        } else if (menu == STYLE) {
            panel(anchor, 120f, CAP + ROW * HudLayouts.STYLES.length + 10f);
            float y = panelY + 3f;
            caption("LOOK OF EVERY ELEMENT", y);
            y += CAP;
            for (final String st : HudLayouts.STYLES) {
                y = row(st, y, tmx, tmy, false, new Runnable() {
                    @Override
                    public void run() {
                        pushUndo(false);
                        HudLayouts.applyStyle(st);
                    }
                });
            }
        } else if (menu == HELP) {
            float w = 0f;
            for (String l : HELP_LINES) w = Math.max(w, Gfx.textWidth(l));
            panel(anchor, w + 20f, HELP_LINES.length * 11f + 12f);
            float y = panelY + 6f;
            for (String l : HELP_LINES) {
                Gfx.text(l, panelX + 10f, y + 1f, 0xFFC4C7D0);
                y += 11f;
            }
        }
    }

    /** "Slot n" with Save and Load buttons on the right. */
    private float slotRow(final int slot, float y, float tmx, float tmy) {
        float x = panelX + 4f, w = panelW - 8f;
        Gfx.text("Slot " + slot, x + 6f, y + 2.5f, 0xFFD6D8E0);
        boolean has = HudLayouts.hasSlotCached(slot);
        float bw = 30f, lx = x + w - bw, sx = lx - bw - 3f;
        boolean overS = tmx >= sx && tmx <= sx + bw && tmy >= y + 1 && tmy <= y + ROW - 1;
        boolean overL = has && tmx >= lx && tmx <= lx + bw && tmy >= y + 1 && tmy <= y + ROW - 1;
        Gfx.roundedRect(sx, y + 1f, bw, ROW - 2f, 5.5f, overS ? Gfx.alpha(accent(), 0.9f) : 0xFF22252F);
        Gfx.roundedRect(lx, y + 1f, bw, ROW - 2f, 5.5f, overL ? Gfx.alpha(accent(), 0.9f) : 0xFF22252F);
        Gfx.text("Save", sx + (bw - Gfx.textWidth("Save")) / 2f, y + 2.5f, 0xFFFFFFFF);
        Gfx.text("Load", lx + (bw - Gfx.textWidth("Load")) / 2f, y + 2.5f, has ? 0xFFFFFFFF : 0xFF5A5E6A);
        btns.add(new Btn(sx, y + 1f, bw, ROW - 2f, new Runnable() {
            @Override
            public void run() {
                HudLayouts.save(slot);
            }
        }));
        if (has) {
            btns.add(new Btn(lx, y + 1f, bw, ROW - 2f, new Runnable() {
                @Override
                public void run() {
                    pushUndo(false);
                    HudLayouts.load(slot);
                    menu = NONE;
                }
            }));
        }
        return y + ROW;
    }

    /** Dock and menu clicks; true if the click was used (or only closed the open menu). */
    private boolean clickDock(int mx, int my, int button) {
        float tmx = tbX(mx), tmy = tbY(my);
        for (int i = btns.size() - 1; i >= 0; i--) {
            Btn b = btns.get(i);
            if (b.in(tmx, tmy)) {
                if (button == 0) b.run.run();
                return true;
            }
        }
        boolean onDock = tmx >= dockX && tmx <= dockX + dockW && tmy >= dockY && tmy <= dockY + DH;
        boolean onPanel = menu != NONE && tmx >= panelX && tmx <= panelX + panelW && tmy >= panelY && tmy <= panelY + panelH;
        if (onDock || onPanel) return true;
        if (menu != NONE) {
            menu = NONE; // a click anywhere else only closes the menu
            return true;
        }
        return false;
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

        drawDock(mx, my);
        super.drawScreen(mx, my, pt);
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
        if (clickDock(mx, my, button)) return;
        // the grip of the selected (or hovered) element wins over whatever is under it
        HudModule g = onGrip(selected, mx, my) ? selected : onGrip(at(mx, my), mx, my) ? at(mx, my) : null;
        if (button == 0 && g != null) {
            pushUndo(false);
            selected = g;
            resizing = g;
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
        if (key == org.lwjgl.input.Keyboard.KEY_ESCAPE && menu != NONE) {
            menu = NONE; // Esc first closes an open dock menu
            return;
        }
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
}
