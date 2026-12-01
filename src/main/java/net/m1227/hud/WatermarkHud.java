package net.m1227.hud;

import java.text.SimpleDateFormat;
import java.util.Date;
import net.m1227.Mod1227;
import net.m1227.core.Setting;
import net.m1227.ui.Gfx;
import net.minecraft.client.Minecraft;

/** The 1227 mark on screen, in a few quiet styles, optionally with FPS / time / server. */
public final class WatermarkHud extends HudModule {
    private final Setting.Mode style;
    private final Setting.Bool fps, time, server, version, logo, playerName;
    private final SimpleDateFormat clock = new SimpleDateFormat("HH:mm");
    /** Formatted once a minute instead of every frame (a Date and a String less per frame). */
    private String clockText = "";
    private long clockMinute = -1;
    /** Segments of the Split style, reused between frames. */
    private final String[] seg = new String[4];
    private float w = 60, h = 16;

    public WatermarkHud() {
        super("Watermark", "The 1227 mark with optional info.", 0.01, 0.01);
        style = add(new Setting.Mode("Style", "Split", "Split", "Pill", "Minimal", "Card", "Bracket", "Gradient bar"));
        fps = add(new Setting.Bool("FPS", false)); // the Info Bar shows it
        time = add(new Setting.Bool("Clock", true));
        server = add(new Setting.Bool("Server", false));
        version = add(new Setting.Bool("Version", false));
        logo = add(new Setting.Bool("1227 symbol", true));
        playerName = add(new Setting.Bool("Show your name instead of 1227", false));
    }

    private String clockText() {
        long minute = System.currentTimeMillis() / 60000L;
        if (minute != clockMinute) {
            clockMinute = minute;
            clockText = clock.format(new Date());
        }
        return clockText;
    }

    private String brand() {
        Minecraft mc = Minecraft.getMinecraft();
        if (playerName.on() && mc.thePlayer != null) return net.m1227.module.NickHiderModule.name(mc.thePlayer.getName());
        return "1227";
    }

    /** Split style: [brand | segment | segment], one quiet plate with thin dividers. */
    private void drawSplit(float x, float y) {
        Minecraft mc = Minecraft.getMinecraft();
        int n = 0;
        if (time.on()) seg[n++] = clockText();
        if (fps.on()) seg[n++] = Minecraft.getDebugFPS() + " fps";
        if (server.on()) seg[n++] = mc.getCurrentServerData() != null ? mc.getCurrentServerData().serverIP : "Singleplayer";
        if (version.on()) seg[n++] = "v" + Mod1227.VERSION;
        String b = brand();
        float lo = logo.on() && !playerName.on() ? 11f : 0f;
        net.m1227.ui.Gfx.weight(net.m1227.ui.TtfFont.BOLD);
        float bw = Gfx.textWidth(b);
        net.m1227.ui.Gfx.weight(net.m1227.ui.TtfFont.REGULAR);
        float total = 7f + lo + bw + 7f;
        for (int i = 0; i < n; i++) total += 1f + 7f + Gfx.textWidth(seg[i]) + 7f;
        w = total;
        h = 15;
        panel(x, y, w, h);
        float cx = x + 7f;
        if (lo > 0f) {
            Gfx.logo(cx - 3f, y + 0.5f, 14f, accent(), 0.7f);
            cx += lo;
        }
        net.m1227.ui.Gfx.weight(net.m1227.ui.TtfFont.BOLD);
        Gfx.text(b, cx, y + 4f, 0xFFFFFFFF);
        net.m1227.ui.Gfx.weight(net.m1227.ui.TtfFont.REGULAR);
        cx += bw + 7f;
        for (int i = 0; i < n; i++) {
            Gfx.rect(cx, y + 3.5f, 0.75f, h - 7f, Gfx.alpha(0xFFFFFFFF, 0.18f));
            cx += 1f + 7f;
            Gfx.text(seg[i], cx, y + 4f, LABEL);
            cx += Gfx.textWidth(seg[i]) + 7f;
        }
    }

    @Override
    public float width() {
        return w;
    }

    @Override
    public float height() {
        return h;
    }

    private String info() {
        Minecraft mc = Minecraft.getMinecraft();
        StringBuilder sb = new StringBuilder();
        if (version.on()) sb.append("v").append(Mod1227.VERSION);
        if (fps.on()) sep(sb).append(Minecraft.getDebugFPS()).append(" fps");
        if (server.on()) sep(sb).append(mc.getCurrentServerData() != null ? mc.getCurrentServerData().serverIP : "singleplayer");
        if (time.on()) sep(sb).append(clockText());
        return sb.toString();
    }

    private static StringBuilder sep(StringBuilder sb) {
        if (sb.length() > 0) sb.append("  ·  ");
        return sb;
    }

    @Override
    protected void draw(float x, float y, boolean editing) {
        String st = style.get();
        if (st.equals("Split")) {
            drawSplit(x, y);
            return;
        }
        String in = info();
        int ac = accent();
        float tw = Gfx.textWidth("1227") * 1.25f;
        float iw = in.isEmpty() ? 0 : Gfx.textWidth(in) + 10;
        double t = System.currentTimeMillis() / 1000.0;
        if (st.equals("Minimal")) {
            w = tw + iw + 4;
            h = 12;
            Gfx.textScaled("1227", x, y, 1.25f, 0xFFFFFFFF);
            Gfx.rect(x, y + 11, 8, 1, ac);
            if (!in.isEmpty()) Gfx.text(in, x + tw + 8, y + 2, LABEL);
        } else if (st.equals("Card")) {
            w = Math.max(tw + 16, Gfx.textWidth(in) + 16);
            h = in.isEmpty() ? 20 : 30;
            panel(x, y, w, h);
            Gfx.rect(x + 6, y + 4, 2, 12, ac);
            Gfx.textScaled("1227", x + 11, y + 5, 1.25f, 0xFFFFFFFF);
            if (!in.isEmpty()) Gfx.text(in, x + 8, y + 19, LABEL);
        } else if (st.equals("Bracket")) {
            w = tw + iw + 16;
            h = 16;
            panel(x, y, w, h);
            Gfx.text("[", x + 4, y + 4, ac);
            Gfx.textScaled("1227", x + 9, y + 3, 1.25f, 0xFFFFFFFF);
            Gfx.text("]", x + 10 + tw, y + 4, ac);
            if (!in.isEmpty()) Gfx.text(in, x + tw + 20, y + 4, LABEL);
        } else if (st.equals("Gradient bar")) {
            w = tw + iw + 16;
            h = 17;
            panel(x, y, w, h);
            float p = (float) (t * 0.25 % 1.0);
            for (int i = 0; i < 24; i++) {
                float f = i / 24f;
                int c = Gfx.mix(ac, 0xFFFFFFFF, 0.5f + 0.5f * (float) Math.sin((f + p) * Math.PI * 2));
                Gfx.rect(x + 3 + (w - 6) * f, y, (w - 6) / 24f + 0.5f, 1.5f, c);
            }
            Gfx.textScaled("1227", x + 6, y + 5, 1.25f, 0xFFFFFFFF);
            if (!in.isEmpty()) Gfx.text(in, x + tw + 14, y + 5.5f, LABEL);
        } else { // Pill
            float lo = logo.on() ? 10f : 0f;
            w = tw + iw + 18 + lo;
            h = 16;
            panel(x, y, w, h);
            if (logo.on()) Gfx.logo(x + 2.5f, y + 0.5f, 15f, ac, 0.6f + 0.4f * (float) Math.sin(t * 2));
            else Gfx.circle(x + 7, y + 8, 2.2f, Gfx.alpha(ac, 0.75f + 0.25f * (float) Math.sin(t * 3)));
            Gfx.textScaled("1227", x + 12 + lo, y + 3.5f, 1.25f, 0xFFFFFFFF);
            if (!in.isEmpty()) {
                Gfx.rect(x + tw + 16 + lo, y + 4, 1, 8, Gfx.alpha(0xFFFFFFFF, 0.2f));
                Gfx.text(in, x + tw + 21 + lo, y + 4.5f, LABEL);
            }
        }
    }
}
