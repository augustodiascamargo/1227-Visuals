package net.m1227.hud;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.m1227.core.Category;
import net.m1227.core.Module;
import net.m1227.core.ModuleManager;
import net.m1227.core.Setting;
import net.m1227.module.ClientModule;
import net.m1227.ui.Gfx;
import net.minecraft.client.Minecraft;

/**
 * Module List (1.28): the modules that are on right now, one small pill each, stacked against the
 * screen edge the element sits on and sorted longest first so the stack forms a clean staircase.
 * Rows slide in and fade when a module is turned on and slide back out when it is turned off.
 * <p>
 * Nothing is allocated per frame: the list is rebuilt at most every 250 ms (or when a module is
 * toggled) and the widths are measured then.
 */
public final class ModuleListHud extends HudModule {
    private final Setting.Mode side, sort, bar, color;
    private final Setting.Bool showHud, showClient, showUtility;
    private final Setting.Num rowGap;

    /** Modules being shown (on, or sliding out). */
    private final List<Module> rows = new ArrayList<Module>();
    /** Per module: {visibility 0..1, measured text width}. */
    private final Map<Module, float[]> anim = new IdentityHashMap<Module, float[]>();
    private final List<Module> scratch = new ArrayList<Module>();
    private long refreshedAt, lastFrame;
    private int lastEnabledHash;
    private float w = 80, h = 12;

    private static final float ROW_H = 11f, PAD = 4f;

    public ModuleListHud() {
        super("Module List", "The modules that are on, stacked against the screen edge.", 1.0, 0.0);
        side = add(new Setting.Mode("Align", "Auto", "Auto", "Right", "Left"));
        sort = add(new Setting.Mode("Sort", "Length", "Length", "A-Z"));
        bar = add(new Setting.Mode("Accent bar", "Outer edge", "Outer edge", "Inner edge", "None"));
        color = add(new Setting.Mode("Text color", "White", "White", "Accent", "Gradient"));
        showHud = add(new Setting.Bool("Include HUD elements", false));
        showClient = add(new Setting.Bool("Include client settings", false));
        showUtility = add(new Setting.Bool("Include utilities (zoom, sprint, sounds...)", false));
        rowGap = add(new Setting.Num("Row gap", 1.0, 0.0, 4.0, 0.5, "px"));
    }

    private boolean listed(Module m) {
        if (m == this || !m.toggleable() || !m.isEnabled()) return false;
        if (m.category == Category.SETTINGS && !showClient.on()) return false;
        if (m.category != Category.SETTINGS && m.utility() && !showUtility.on()) return false;
        if (m instanceof HudModule && !showHud.on()) return false;
        return m.category != Category.HUD || showHud.on();
    }

    /** Cheap fingerprint of which modules are on, so a toggle shows up on the next frame. */
    private int enabledHash() {
        int hsh = 1;
        List<Module> all = ModuleManager.all();
        for (int i = 0; i < all.size(); i++) {
            Module m = all.get(i);
            if (m.isEnabled()) hsh = hsh * 31 + i;
        }
        return hsh;
    }

    private void refresh(boolean editing) {
        long now = System.currentTimeMillis();
        int eh = enabledHash();
        if (eh == lastEnabledHash && now - refreshedAt < 250L) return;
        lastEnabledHash = eh;
        refreshedAt = now;
        scratch.clear();
        for (Module m : ModuleManager.all()) if (listed(m)) scratch.add(m);
        if (scratch.isEmpty() && editing) {
            // sample rows so the element can be placed before anything is on
            for (Module m : ModuleManager.all()) {
                if (m.toggleable() && !(m instanceof HudModule) && m.category != Category.SETTINGS) scratch.add(m);
                if (scratch.size() >= 6) break;
            }
        }
        for (Module m : scratch) {
            float[] a = anim.get(m);
            if (a == null) anim.put(m, a = new float[]{0f, 0f});
            if (!rows.contains(m)) rows.add(m);
        }
        // modules turned off stay in rows until they have slid out (see draw); widths are measured
        // in draw, with the font the rows are actually drawn in
        needMeasure = true;
    }

    private boolean needMeasure = true;
    private float measuredWith = -1f;

    private void measureText() {
        for (Module m : rows) anim.get(m)[1] = Gfx.textWidth(m.name);
        if (sort.is("A-Z")) Collections.sort(rows, BY_NAME);
        else Collections.sort(rows, byWidth);
        measure();
        needMeasure = false;
        measuredWith = Gfx.smoothScale();
    }

    private static final Comparator<Module> BY_NAME = new Comparator<Module>() {
        @Override
        public int compare(Module a, Module b) {
            return a.name.compareToIgnoreCase(b.name);
        }
    };

    private final Comparator<Module> byWidth = new Comparator<Module>() {
        @Override
        public int compare(Module a, Module b) {
            return Float.compare(width(b), width(a));
        }

        private float width(Module m) {
            float[] v = anim.get(m);
            return v == null ? 0f : v[1];
        }
    };

    private void measure() {
        float mw = 40f;
        for (Module m : rows) {
            float[] a = anim.get(m);
            if (a != null) mw = Math.max(mw, a[1] + PAD * 2 + 3f);
        }
        w = mw;
        h = Math.max(1, rows.size()) * (ROW_H + rowGap.f()) - rowGap.f();
    }

    @Override
    public float width() {
        return w;
    }

    @Override
    public float height() {
        return h;
    }

    @Override
    protected boolean hasContent() {
        refresh(false);
        return !rows.isEmpty();
    }

    private boolean rightAligned() {
        if (side.is("Right")) return true;
        if (side.is("Left")) return false;
        return posX.f() >= 0.5f; // Auto: follow the half of the screen the element sits in
    }

    @Override
    protected void draw(float x, float y, boolean editing) {
        refresh(editing);
        Gfx.weight(net.m1227.ui.TtfFont.MEDIUM);
        if (needMeasure || measuredWith != Gfx.smoothScale()) measureText();
        long now = System.nanoTime();
        float dt = lastFrame == 0L ? 0.016f : Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        float ease = 1f - (float) Math.exp(-14f * dt * ClientModule.animSpeed());
        boolean right = rightAligned();
        int ac = accent(), alt = 0xFF000000 | ClientModule.accentAlt();
        boolean bg = !background.is("None");
        float r = Math.min(radius.f(), ROW_H / 2f), gap = rowGap.f();
        float yy = y;
        boolean removed = false;
        for (int i = 0; i < rows.size(); i++) {
            Module m = rows.get(i);
            float[] a = anim.get(m);
            boolean want = listed(m) || (editing && scratch.contains(m));
            a[0] += ((want ? 1f : 0f) - a[0]) * ease;
            if (!want && a[0] < 0.02f) {
                rows.remove(i--);
                a[0] = 0f;
                removed = true;
                continue;
            }
            float v = a[0];
            float rw = a[1] + PAD * 2 + 3f;
            // slide in from the edge the list is glued to
            float slide = (1f - v) * (rw + 6f);
            float rx = right ? x + w - rw + slide : x - slide;
            float rh = ROW_H * Math.min(1f, 0.35f + v);
            float rowA = v * v;
            float t = rows.size() <= 1 ? 0f : i / (float) (rows.size() - 1);
            int rowAccent = color.is("Gradient") ? Gfx.mix(ac, alt, t) : ac;
            if (bg) {
                Gfx.roundedRect(rx, yy, rw, rh, r, Gfx.alpha(0xFF0B0C11, bgOpacity.f() * rowA));
                Gfx.roundedOutline(rx, yy, rw, rh, r, 0.5f, Gfx.alpha(0xFFFFFFFF, 0.07f * rowA)); // readable over dark scenes too
            }
            if (!bar.is("None")) {
                boolean outer = bar.is("Outer edge");
                float bx = (right == outer) ? rx + rw - 1.6f : rx;
                Gfx.roundedRect(bx, yy + 2f, 1.6f, Math.max(0f, rh - 4f), 0.8f, Gfx.alpha(rowAccent, rowA));
            }
            int tc = color.is("White") ? 0xFFFFFFFF : rowAccent;
            boolean barLeft = bar.is("Outer edge") ? !right : bar.is("Inner edge") && right;
            float tx = rx + PAD + (barLeft ? 2.5f : 0f) + (bar.is("None") ? 1.5f : 0f);
            if (v > 0.15f) Gfx.text(m.name, tx, yy + (rh - 8f) / 2f + 0.5f, Gfx.alpha(tc, rowA));
            yy += rh + gap * v;
        }
        if (removed) measure();
    }
}
