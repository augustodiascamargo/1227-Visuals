package net.m1227.hud;

import net.m1227.core.Setting;
import net.m1227.ui.Gfx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.entity.player.EntityPlayer;

/** One compact pill per stat: FPS, ping, CPS and movement speed, in a row or column. */
public final class InfoHud extends HudModule {
    private final Setting.Bool fps, ping, cps, speed, server;
    private final Setting.Mode layout;
    private float w = 60, h = 14;

    public InfoHud() {
        super("Info Bar", "FPS, ping, CPS and speed.", 0.01, 0.085);
        fps = add(new Setting.Bool("FPS", true));
        ping = add(new Setting.Bool("Ping", true));
        cps = add(new Setting.Bool("CPS", true));
        speed = add(new Setting.Bool("Speed (blocks/s)", false));
        layout = add(new Setting.Mode("Layout", "Segmented", "Segmented", "Row", "Column"));
        server = add(new Setting.Bool("Server (Segmented)", true)).showIf(() -> layout.is("Segmented"));
    }

    /** Reused between frames: labels, values and units of the visible stats. */
    private final String[] lbl = new String[5], val = new String[5], unit = new String[5];

    /** Segmented: one plate, "215 fps | 0 ms | Singleplayer", the number bright and the unit quiet. */
    private void drawSegmented(float x, float y, int n) {
        float total = 7f;
        for (int i = 0; i < n; i++) {
            net.m1227.ui.Gfx.weight(lbl[i].isEmpty() ? net.m1227.ui.TtfFont.REGULAR : net.m1227.ui.TtfFont.BOLD);
            float vw = Gfx.textWidth(val[i]);
            net.m1227.ui.Gfx.weight(net.m1227.ui.TtfFont.REGULAR);
            total += vw + (unit[i].isEmpty() ? 0f : 2.5f + Gfx.textWidth(unit[i], 0.8f)) + 7f;
            if (i < n - 1) total += 1f + 7f;
        }
        w = total;
        h = 15;
        panel(x, y, w, h);
        float cx = x + 7f;
        for (int i = 0; i < n; i++) {
            net.m1227.ui.Gfx.weight(net.m1227.ui.TtfFont.BOLD);
            // the server name is plain text; numbers are bold
            if (unit[i].isEmpty() && lbl[i].isEmpty()) net.m1227.ui.Gfx.weight(net.m1227.ui.TtfFont.REGULAR);
            Gfx.text(val[i], cx, y + 4f, unit[i].isEmpty() ? 0xFFDADCE3 : value());
            cx += Gfx.textWidth(val[i]);
            net.m1227.ui.Gfx.weight(net.m1227.ui.TtfFont.REGULAR);
            if (!unit[i].isEmpty()) {
                Gfx.textScaled(unit[i], cx + 2.5f, y + 5f, 0.8f, LABEL);
                cx += 2.5f + Gfx.textWidth(unit[i], 0.8f);
            }
            cx += 7f;
            if (i < n - 1) {
                Gfx.rect(cx, y + 3.5f, 0.75f, h - 7f, Gfx.alpha(0xFFFFFFFF, 0.18f));
                cx += 1f + 7f;
            }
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

    public static int ping() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.getNetHandler() == null) return -1;
        if (mc.isSingleplayer()) return 0;
        NetworkPlayerInfo i = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
        return i == null ? -1 : i.getResponseTime();
    }

    public static double speed(EntityPlayer p) {
        double dx = p.posX - p.prevPosX, dz = p.posZ - p.prevPosZ;
        return Math.sqrt(dx * dx + dz * dz) * 20.0;
    }

    @Override
    protected void draw(float x, float y, boolean editing) {
        Minecraft mc = Minecraft.getMinecraft();
        boolean seg = layout.is("Segmented");
        int n = 0;
        if (fps.on()) {
            lbl[n] = "FPS";
            unit[n] = "fps";
            val[n++] = String.valueOf(Minecraft.getDebugFPS());
        }
        if (ping.on()) {
            int p = ping();
            lbl[n] = "PING";
            unit[n] = seg ? "ms" : "";
            val[n++] = p < 0 ? "-" : seg ? String.valueOf(p) : p + "ms";
        }
        if (cps.on()) {
            lbl[n] = "CPS";
            unit[n] = "cps";
            val[n++] = ClickCounter.cps(0) + " | " + ClickCounter.cps(1);
        }
        if (speed.on() && mc.thePlayer != null) {
            lbl[n] = "BPS";
            unit[n] = "b/s";
            double sp = speed(mc.thePlayer);
            val[n++] = (int) sp + "." + (int) (sp * 10 % 10);
        }
        if (seg && server.on() && n < 5) {
            lbl[n] = "";
            unit[n] = "";
            val[n++] = mc.getCurrentServerData() != null ? mc.getCurrentServerData().serverIP : mc.isSingleplayer() ? "Singleplayer" : "Menu";
        }
        if (seg && n > 0) {
            drawSegmented(x, y, n);
            return;
        }
        if (n == 0) {
            w = 30;
            h = 14;
            return;
        }
        boolean row = layout.is("Row");
        float cx = x, cy = y, maxW = 0;
        for (int i = 0; i < n; i++) {
            float pw = Gfx.textWidth(lbl[i]) + Gfx.textWidth(val[i]) + 14;
            panel(cx, cy, pw, 14);
            Gfx.text(lbl[i], cx + 5, cy + 3.5f, LABEL);
            Gfx.text(val[i], cx + 9 + Gfx.textWidth(lbl[i]), cy + 3.5f, value());
            maxW = Math.max(maxW, pw);
            if (row) cx += pw + 3;
            else cy += 17;
        }
        w = row ? cx - x - 3 : maxW;
        h = row ? 14 : cy - y - 3;
    }
}
