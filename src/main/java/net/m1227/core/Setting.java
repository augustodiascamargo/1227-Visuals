package net.m1227.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

/**
 * Typed, persistent setting. The menu is generated from these, so a new
 * option on a module never needs UI code.
 */
public abstract class Setting<T> {
    public final String name;
    protected T value;
    /** Value the setting starts with; restored by {@link #reset()}. */
    public final T def;
    /** Optional: only shown in the menu while this returns true. */
    private Visibility visibility;

    public interface Visibility {
        boolean visible();
    }

    protected Setting(String name, T def) {
        this.name = name;
        this.value = def;
        this.def = def;
    }

    public void reset() {
        value = def;
        ConfigManager.markDirty();
        changed();
    }

    // 1.27.4: a module can react when one of its settings is changed (menu, preset, profile,
    // HUD editor...). Not called while the config is being loaded (fromJson).
    private java.util.List<Runnable> listeners;

    /** Runs r after every change of this setting by the user or by code (not on config load). */
    @SuppressWarnings("unchecked")
    public <S extends Setting<T>> S onChange(Runnable r) {
        if (listeners == null) listeners = new java.util.ArrayList<Runnable>(2);
        listeners.add(r);
        return (S) this;
    }

    protected void changed() {
        if (listeners == null) return;
        for (Runnable r : listeners) {
            try {
                r.run();
            } catch (RuntimeException e) {
                net.m1227.Mod1227.LOGGER.warn("Setting " + name + ": change handler failed", e);
            }
        }
    }

    @SuppressWarnings("unchecked")
    public <S extends Setting<T>> S showIf(Visibility v) {
        visibility = v;
        return (S) this;
    }

    public boolean visible() {
        return visibility == null || visibility.visible();
    }

    public T get() {
        return value;
    }

    public void set(T v) {
        T before = value;
        value = v;
        ConfigManager.markDirty();
        if (before == null ? v != null : !before.equals(v)) changed();
    }

    /** False for settings that are not saved (buttons). */
    public boolean persistent() {
        return true;
    }

    public abstract JsonElement toJson();

    /** Loads without marking the config dirty. Must tolerate bad input. */
    public abstract void fromJson(JsonElement e);

    // ------------------------------------------------------------------

    public static final class Bool extends Setting<Boolean> {
        public Bool(String name, boolean def) {
            super(name, def);
        }

        public boolean on() {
            return value;
        }

        public void toggle() {
            set(!value);
        }

        @Override
        public JsonElement toJson() {
            return new JsonPrimitive(value);
        }

        @Override
        public void fromJson(JsonElement e) {
            if (e.isJsonPrimitive()) value = e.getAsBoolean();
        }
    }

    // ------------------------------------------------------------------

    public static final class Num extends Setting<Double> {
        public final double min, max, step;
        public final String suffix;

        public Num(String name, double def, double min, double max, double step, String suffix) {
            super(name, def);
            this.min = min;
            this.max = max;
            this.step = step;
            this.suffix = suffix;
        }

        public float f() {
            return value.floatValue();
        }

        public int i() {
            return (int) Math.round(value);
        }

        public void setClamped(double v) {
            set(Double.valueOf(snap(v)));
        }

        private double snap(double v) {
            v = Math.max(min, Math.min(max, v));
            if (step > 0) v = min + Math.round((v - min) / step) * step;
            v = Math.max(min, Math.min(max, v));
            return Math.round(v * 10000d) / 10000d;
        }

        @Override
        public JsonElement toJson() {
            return new JsonPrimitive(value);
        }

        @Override
        public void fromJson(JsonElement e) {
            if (e.isJsonPrimitive()) value = snap(e.getAsDouble());
        }
    }

    // ------------------------------------------------------------------

    public static final class Mode extends Setting<String> {
        public String[] options;

        public Mode(String name, String def, String... options) {
            super(name, def);
            this.options = options;
        }

        /** Changes the value without saving (used by menu previews, always restored right after). */
        public void setSilently(String v) {
            value = v;
        }

        public boolean is(String s) {
            return value.equals(s);
        }

        /** Replaces the choices (used for the list of custom sound files). */
        public void setOptions(String[] o) {
            options = o;
            for (String s : o) {
                if (s.equals(value)) return;
            }
            if (o.length > 0) value = o[0];
        }

        public void cycle(int dir) {
            int i = 0;
            for (int k = 0; k < options.length; k++) {
                if (options[k].equals(value)) i = k;
            }
            i = (i + dir + options.length) % options.length;
            set(options[i]);
        }

        @Override
        public JsonElement toJson() {
            return new JsonPrimitive(value);
        }

        @Override
        public void fromJson(JsonElement e) {
            if (!e.isJsonPrimitive()) return;
            String s = e.getAsString();
            for (String o : options) {
                if (o.equals(s)) {
                    value = s;
                    return;
                }
            }
        }
    }

    // ------------------------------------------------------------------

    /**
     * Colour stored as hue + saturation at full brightness. Brightness is
     * fixed because the effects use additive blending, where dark colours
     * are simply invisible.
     */
    public static final class Col extends Setting<Integer> {
        public float hue, sat, bri = 1f;

        /**
         * 1.28.4: Client > "One color for every module". -1 = off; otherwise every colour follows
         * this one (see {@link #role}). Set once per tick by ClientModule.
         */
        public static volatile int globalColor = -1;

        /** Colours that carry a meaning or are text/background: they keep their own value. */
        private static final java.util.Set<String> KEEP = new java.util.HashSet<String>(java.util.Arrays.asList(
                "Tint", "Text color", "Fog color", "Current word color", "Next line color", "In range", "Out of range",
                "Close to range", "Better color", "Heal color", "Damage color", "Victory color", "Defeat color",
                "Hilt color", "Entity color", "Color for every module"));
        /** Second colours of a pair: a lighter shade of the global colour, so gradients keep depth. */
        private static final java.util.Set<String> SECOND = new java.util.HashSet<String>(java.util.Arrays.asList(
                "Color 2", "Second color", "Second accent", "Tip color", "Fade-to color", "Shader color 2", "Shader color 3",
                "Landing color", "Critical color"));

        /** 0 = follows the global colour, 1 = lighter shade of it, 2 = keeps its own. */
        private final int role;

        public Col(String name, int rgb) {
            super(name, rgb & 0xFFFFFF);
            float[] hsb = java.awt.Color.RGBtoHSB((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, null);
            hue = hsb[0];
            sat = hsb[1];
            bri = hsb[2];
            role = KEEP.contains(name) ? 2 : SECOND.contains(name) ? 1 : 0;
        }

        /** The colour to draw with (the global colour when "One color for every module" is on). */
        public int rgb() {
            int g = globalColor;
            if (g < 0 || role == 2) return value;
            return role == 1 ? lighter(g) : g;
        }

        /** This setting's own colour, whatever the global colour (colour pickers show and edit this). */
        public int own() {
            return value;
        }

        /** True when the global colour is drawn instead of this one. */
        public boolean overridden() {
            return globalColor >= 0 && role != 2;
        }

        static int lighter(int c) {
            int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
            return ((r + (255 - r) * 2 / 5) << 16) | ((g + (255 - g) * 2 / 5) << 8) | (b + (255 - b) * 2 / 5);
        }

        public void setRgb(int rgb) {
            float[] hsb = java.awt.Color.RGBtoHSB((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, null);
            setHSB(hsb[0], hsb[1], hsb[2]);
        }

        public void setHSB(float h, float s, float b) {
            bri = Math.max(0f, Math.min(1f, b));
            setHS(h, s);
        }

        @Override
        public void reset() {
            float[] hsb = java.awt.Color.RGBtoHSB((def >> 16) & 255, (def >> 8) & 255, def & 255, null);
            hue = hsb[0];
            sat = hsb[1];
            bri = hsb[2];
            super.reset();
        }

        public void setHS(float h, float s) {
            hue = Math.max(0f, Math.min(1f, h));
            sat = Math.max(0f, Math.min(1f, s));
            set(java.awt.Color.HSBtoRGB(hue, sat, bri) & 0xFFFFFF);
        }

        @Override
        public JsonElement toJson() {
            JsonObject o = new JsonObject();
            o.addProperty("h", hue);
            o.addProperty("s", sat);
            o.addProperty("b", bri);
            return o;
        }

        @Override
        public void fromJson(JsonElement e) {
            if (!e.isJsonObject()) return;
            JsonObject o = e.getAsJsonObject();
            if (!o.has("h") || !o.has("s")) return;
            hue = Math.max(0f, Math.min(1f, o.get("h").getAsFloat()));
            sat = Math.max(0f, Math.min(1f, o.get("s").getAsFloat()));
            // configs from before brightness existed: keep the default's brightness (dark tints stayed dark)
            float defBri = java.awt.Color.RGBtoHSB((def >> 16) & 255, (def >> 8) & 255, def & 255, null)[2];
            bri = o.has("b") ? Math.max(0f, Math.min(1f, o.get("b").getAsFloat())) : defBri;
            value = java.awt.Color.HSBtoRGB(hue, sat, bri) & 0xFFFFFF;
        }
    }

    // ------------------------------------------------------------------

    /** A button in the menu (previews, presets). Not saved to the config. */
    public static final class Action extends Setting<Boolean> {
        private final Runnable task;

        public Action(String name, Runnable task) {
            super(name, Boolean.FALSE);
            this.task = task;
        }

        public void run() {
            task.run();
        }

        @Override
        public boolean persistent() {
            return false;
        }

        @Override
        public JsonElement toJson() {
            return new JsonPrimitive(false);
        }

        @Override
        public void fromJson(JsonElement e) {
            // nothing to load
        }
    }

    // ------------------------------------------------------------------

    /** A short line of text (an ID, a link, a name). Edited in the menu with paste support. */
    public static final class Text extends Setting<String> {
        public final int maxLength;
        public final String placeholder;

        public Text(String name, String def, int maxLength, String placeholder) {
            super(name, def);
            this.maxLength = maxLength;
            this.placeholder = placeholder;
        }

        /** Never longer than maxLength, whoever sets it (UI, profile, clipboard import). */
        @Override
        public void set(String v) {
            String s = v == null ? "" : v;
            super.set(s.length() > maxLength ? s.substring(0, maxLength) : s);
        }

        @Override
        public JsonElement toJson() {
            return new JsonPrimitive(value);
        }

        @Override
        public void fromJson(JsonElement e) {
            if (e.isJsonPrimitive()) {
                String v = e.getAsString();
                value = v.length() > maxLength ? v.substring(0, maxLength) : v;
            }
        }
    }

    // ------------------------------------------------------------------

    /** A keyboard key (LWJGL key code). 0 means "not bound". */
    public static final class Key extends Setting<Integer> {
        public Key(String name, int def) {
            super(name, def);
        }

        public int code() {
            return value;
        }

        @Override
        public JsonElement toJson() {
            return new JsonPrimitive(value);
        }

        @Override
        public void fromJson(JsonElement e) {
            // -100..-85 are mouse buttons (Minecraft's own convention), 1..255 keyboard keys
            if (e.isJsonPrimitive()) value = Math.max(-100, Math.min(255, e.getAsInt()));
        }
    }
}
