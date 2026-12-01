package net.m1227.hud;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import net.m1227.Mod1227;
import net.m1227.core.Category;
import net.m1227.core.ConfigManager;
import net.m1227.core.Module;
import net.m1227.core.ModuleManager;
import net.m1227.core.Notifier;

/**
 * Saved HUD layouts: position, scale and on/off of every HUD element. Three slots are kept in
 * config/1227-hud-layouts.json, and a layout can be copied to / pasted from the clipboard to
 * share it.
 */
public final class HudLayouts {
    private HudLayouts() {}

    private static File file() {
        return new File(ConfigManager.dir(), "1227-hud-layouts.json");
    }

    public static JsonObject capture() {
        JsonObject o = new JsonObject();
        for (Module m : ModuleManager.inCategory(Category.HUD)) {
            if (!(m instanceof HudModule)) continue;
            HudModule h = (HudModule) m;
            JsonObject e = new JsonObject();
            e.addProperty("x", h.posX.get());
            e.addProperty("y", h.posY.get());
            e.addProperty("scale", h.scale.get());
            e.addProperty("on", h.isEnabled());
            // 1.27.4: the look travels with the layout (and with undo in the editor)
            e.addProperty("bg", h.background.get());
            e.addProperty("bgA", h.bgOpacity.get());
            e.addProperty("r", h.radius.get());
            e.addProperty("border", h.border.get());
            o.add(h.name, e);
        }
        o.addProperty("_anchor", 1); // 1.28: x/y are fractions of the free space
        return o;
    }

    public static boolean apply(JsonObject o) {
        boolean any = false;
        // layouts saved before 1.28 hold screen fractions; the elements convert them on their next draw
        double anchor = o.has("_anchor") ? 1.0 : 0.0;
        for (Module m : ModuleManager.inCategory(Category.HUD)) {
            // layouts saved before 1.20 call the Now Playing widget "Music"
            String key = o.has(m.name) ? m.name : m.name.equals("Now Playing") && o.has("Music") ? "Music" : m.name;
            if (!(m instanceof HudModule) || !o.has(key) || !o.get(key).isJsonObject()) continue;
            HudModule h = (HudModule) m;
            JsonObject e = o.getAsJsonObject(key);
            try {
                if (e.has("x")) h.posX.set(clamp(e.get("x").getAsDouble(), 0, 1));
                if (e.has("y")) h.posY.set(clamp(e.get("y").getAsDouble(), 0, 1));
                if (e.has("x") || e.has("y")) h.anchor.set(anchor);
                if (e.has("scale")) h.scale.set(clamp(e.get("scale").getAsDouble(), 0.5, 2.5));
                if (e.has("on") && h.toggleable()) h.setEnabled(e.get("on").getAsBoolean());
                // layouts from before 1.27.4 have no look: the elements keep theirs
                if (e.has("bg")) h.background.fromJson(e.get("bg")); // ignores unknown names
                if (e.has("bgA")) h.bgOpacity.setClamped(e.get("bgA").getAsDouble());
                if (e.has("r")) h.radius.setClamped(e.get("r").getAsDouble());
                if (e.has("border")) h.border.fromJson(e.get("border"));
                any = true;
            } catch (RuntimeException ignored) {
                // a bad entry only skips that element
            }
        }
        if (any) ConfigManager.markDirty();
        return any;
    }

    private static double clamp(double v, double a, double b) {
        return Double.isNaN(v) ? a : Math.max(a, Math.min(b, v));
    }

    private static JsonObject readAll() {
        try {
            File f = file();
            if (!f.isFile()) return new JsonObject();
            JsonElement e = new JsonParser().parse(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8));
            return e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
        } catch (Exception ex) {
            return new JsonObject();
        }
    }

    private static JsonObject cache;
    private static long cacheAt;

    /** Same as reading the file, but cached for a second (the editor asks every frame). */
    public static boolean hasSlotCached(int slot) {
        long now = System.currentTimeMillis();
        if (cache == null || now - cacheAt > 1000L) {
            cache = readAll();
            cacheAt = now;
        }
        return cache.has(String.valueOf(slot));
    }

    public static void save(int slot) {
        JsonObject all = readAll();
        all.add(String.valueOf(slot), capture());
        try {
            File f = file(), tmp = new File(f.getPath() + ".tmp");
            Files.write(tmp.toPath(), new GsonBuilder().setPrettyPrinting().create().toJson(all).getBytes(StandardCharsets.UTF_8));
            Files.move(tmp.toPath(), f.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            cache = null;
            Notifier.post(Notifier.Kind.SYSTEM, "HUD layout", "Saved to slot " + slot, Notifier.GOOD, 1600);
        } catch (Exception ex) {
            Mod1227.LOGGER.warn("Could not save HUD layout", ex);
            Notifier.post(Notifier.Kind.SYSTEM, "HUD layout", "Could not save", Notifier.BAD, 1600);
        }
    }

    public static void load(int slot) {
        JsonObject all = readAll();
        String k = String.valueOf(slot);
        boolean ok = all.has(k) && all.get(k).isJsonObject() && apply(all.getAsJsonObject(k));
        Notifier.post(Notifier.Kind.SYSTEM, "HUD layout", ok ? "Loaded slot " + slot : "Slot " + slot + " is empty",
                ok ? Notifier.GOOD : Notifier.BAD, 1600);
    }

    public static void copy() {
        JsonObject o = new JsonObject();
        o.addProperty("type", "1227-hud-layout");
        o.add("layout", capture());
        net.minecraft.client.gui.GuiScreen.setClipboardString(o.toString());
        Notifier.post(Notifier.Kind.SYSTEM, "HUD layout", "Copied to clipboard", Notifier.GOOD, 1600);
    }

    public static void paste() {
        boolean ok = false;
        try {
            String t = net.minecraft.client.gui.GuiScreen.getClipboardString();
            JsonObject o = new JsonParser().parse(t).getAsJsonObject();
            if ("1227-hud-layout".equals(o.get("type").getAsString())) ok = apply(o.getAsJsonObject("layout"));
        } catch (Exception ignored) {
            ok = false;
        }
        Notifier.post(Notifier.Kind.SYSTEM, "HUD layout", ok ? "Pasted from clipboard" : "Clipboard has no HUD layout",
                ok ? Notifier.GOOD : Notifier.BAD, 1800);
    }

    // ------------------------------------------------------------- ready layouts (1.27.3)

    /** Names of the ready layouts, in the order the editor shows them. */
    public static final String[] PRESETS = {"Minimal PvP", "Competitive", "Streaming", "Cinematic", "Clean"};

    /**
     * One element of a ready layout: the point (x, y) as a fraction of the screen and which point
     * of the element sits there (ax, ay: 0 = left/top, 0.5 = centre, 1 = right/bottom), so the
     * layout fits any resolution and any element size.
     */
    private static Object[] at(String name, double ax, double ay, double x, double y, double scale) {
        return new Object[]{name, ax, ay, x, y, scale};
    }

    private static Object[][] preset(String name) {
        if (name.equals("Minimal PvP")) return new Object[][]{
                at("Info Bar", 0, 0, 0.006, 0.01, 1.0),
                at("Keystrokes", 0, 1, 0.006, 0.985, 0.9),
                at("Armor", 1, 1, 0.994, 0.985, 1.0),
                at("Potions", 1, 0.5, 0.994, 0.5, 0.9),
                at("Combo Counter", 0.5, 0, 0.5, 0.56, 0.8)};
        if (name.equals("Competitive")) return new Object[][]{
                at("Info Bar", 0, 0, 0.006, 0.01, 1.0),
                at("Keystrokes", 0, 1, 0.006, 0.985, 0.9),
                at("Armor", 1, 1, 0.994, 0.985, 1.0),
                at("Potions", 1, 0.5, 0.994, 0.45, 0.9),
                at("Combo Counter", 0.5, 0, 0.5, 0.56, 0.8),
                at("Target HUD", 0, 0.5, 0.56, 0.5, 0.9),
                at("Reach Display", 0.5, 0, 0.5, 0.6, 0.8),
                at("Hit Delay", 0.5, 0, 0.5, 0.64, 0.8),
                at("Server Info", 1, 0, 0.994, 0.01, 0.9)};
        if (name.equals("Streaming")) return new Object[][]{
                at("Watermark", 0, 0, 0.006, 0.01, 1.0),
                at("Info Bar", 0, 0, 0.006, 0.07, 1.0),
                at("Keystrokes", 0, 1, 0.006, 0.985, 1.0),
                at("Session Stats", 1, 0, 0.994, 0.01, 1.0),
                at("Now Playing", 1, 1, 0.994, 0.985, 1.0),
                at("Target HUD", 0, 0.5, 0.56, 0.5, 1.0),
                at("Armor", 1, 1, 0.994, 0.86, 1.0),
                at("Potions", 1, 0.5, 0.994, 0.5, 0.9)};
        if (name.equals("Cinematic")) return new Object[][]{
                at("Now Playing", 0, 1, 0.012, 0.975, 0.9)};
        if (name.equals("Clean")) return new Object[][]{
                at("Armor", 1, 1, 0.994, 0.985, 1.0),
                at("Potions", 1, 0.5, 0.994, 0.5, 0.9)};
        return null;
    }

    /**
     * Applies a ready layout: the elements it lists are turned on and placed, every other movable
     * element is turned off. Elements that are always on (not toggleable) keep their place.
     */
    public static boolean applyPreset(String name) {
        Object[][] p = preset(name);
        if (p == null) return false;
        net.minecraft.client.gui.ScaledResolution sr = new net.minecraft.client.gui.ScaledResolution(net.minecraft.client.Minecraft.getMinecraft());
        float sw = sr.getScaledWidth(), sh = sr.getScaledHeight();
        java.util.Map<String, Object[]> want = new java.util.HashMap<String, Object[]>();
        for (Object[] e : p) want.put((String) e[0], e);
        for (Module m : ModuleManager.inCategory(Category.HUD)) {
            if (!(m instanceof HudModule)) continue;
            HudModule h = (HudModule) m;
            Object[] e = want.get(h.name);
            if (e == null) {
                if (h.toggleable()) h.setEnabled(false);
                continue;
            }
            double scale = (Double) e[5];
            h.scale.set(clamp(scale, 0.5, 2.5));
            float w = h.width() * h.scale.f(), hh = h.height() * h.scale.f();
            double x = (Double) e[3] * sw - (Double) e[1] * w;
            double y = (Double) e[4] * sh - (Double) e[2] * hh;
            h.moveTo((float) x, (float) y, sw, sh);
            if (h.toggleable()) h.setEnabled(true);
        }
        ConfigManager.markDirty();
        Notifier.post(Notifier.Kind.SYSTEM, "HUD layout", name, Notifier.GOOD, 1600);
        return true;
    }

    // ------------------------------------------------------------- styles (1.27.4)

    /** One look for every element at once. Each element can still be changed on its own afterwards. */
    public static final String[] STYLES = {"Clean", "Glass", "Dark", "Neon", "Futuristic", "Minimal"};

    public static void applyStyle(String name) {
        String bg, border;
        double alpha, r;
        if (name.equals("Clean")) { bg = "Solid"; alpha = 0.42; r = 4; border = "None"; }
        else if (name.equals("Glass")) { bg = "Liquid Glass"; alpha = 0.55; r = 5; border = "Style default"; }
        else if (name.equals("Dark")) { bg = "Solid"; alpha = 0.82; r = 3; border = "Subtle"; }
        else if (name.equals("Neon")) { bg = "Neon"; alpha = 0.75; r = 4; border = "Style default"; }
        else if (name.equals("Futuristic")) { bg = "Gradient"; alpha = 0.7; r = 1; border = "Accent"; }
        else if (name.equals("Minimal")) { bg = "None"; alpha = 0.55; r = 4; border = "Style default"; }
        else return;
        for (Module m : ModuleManager.inCategory(Category.HUD)) {
            if (!(m instanceof HudModule)) continue;
            HudModule h = (HudModule) m;
            h.background.set(bg);
            h.bgOpacity.setClamped(alpha);
            h.radius.setClamped(r);
            h.border.set(border);
        }
        ConfigManager.markDirty();
        Notifier.post(Notifier.Kind.SYSTEM, "HUD style", name, Notifier.GOOD, 1600);
    }
}
