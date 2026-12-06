package net.m1227.client.menu;

import net.m1227.client.settings.SettingsScreen;
import net.m1227.client.ui.DS;
import net.m1227.client.ui.Glyph;
import net.m1227.client.ui.Ui;
import net.m1227.client.ui.UiScreen;
import net.m1227.module.InterfaceModule;
import net.m1227.ui.ClickGui;
import net.m1227.ui.Gfx;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiShareToLan;
import net.minecraft.client.gui.achievement.GuiAchievements;
import net.minecraft.client.gui.achievement.GuiStats;
import net.minecraft.client.multiplayer.WorldClient;

/**
 * The 1227 pause menu (1.28.2: simplified). Same buttons, order and layout as Minecraft's own
 * menu with Forge (Back to Game, Achievements | Statistics, Open to LAN, Options | Mod Options,
 * Save and Quit / Disconnect) in one centred column, drawn in the 1227 style, plus one quiet
 * link to the module menu. Players who prefer the original turn "1227 pause menu" off in
 * Options > Interface.
 */
public final class PauseScreen extends UiScreen {
    private boolean blur, quitting;

    public PauseScreen() {
        super(null);
    }

    @Override
    public void initGui() {
        super.initGui();
        InterfaceModule m = InterfaceModule.INSTANCE;
        if (m != null && m.pauseBlur.on() && !blur) {
            try {
                if (net.minecraft.client.renderer.OpenGlHelper.shadersSupported && !mc.entityRenderer.isShaderActive()) {
                    mc.entityRenderer.loadShader(new net.minecraft.util.ResourceLocation("shaders/post/blur.json"));
                    blur = mc.entityRenderer.isShaderActive();
                }
            } catch (Throwable t) {
                blur = false;
            }
        }
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        if (blur && mc.entityRenderer.isShaderActive()) mc.entityRenderer.stopUseShader();
        blur = false;
    }

    @Override
    protected void back() {
        mc.displayGuiScreen(null);
        mc.setIngameFocus();
    }

    @Override
    protected void render(float pt) {
        int w = width, h = height;
        // the game stays visible behind a light dim, like Minecraft's own pause menu
        Gfx.gradient(0, 0, w, h, Gfx.alpha(0xFF000000, 0.35f), Gfx.alpha(0xFF000000, 0.55f));
        float a = appear();
        boolean sp = mc.isSingleplayer();
        boolean canLan = sp && mc.getIntegratedServer() != null && !mc.getIntegratedServer().getPublic();
        String quit = mc.isIntegratedServerRunning() ? "Save and Quit to Title" : "Disconnect";

        float colW = 200, bh = 20, g = 4, half = (colW - g) / 2f;
        float x = (w - colW) / 2f;
        float y = h / 4f + 8f;
        Ui.textCenter("Game menu", w / 2f, y - 22, DS.T_LABEL, Gfx.alpha(DS.TEXT, a));
        ui.button("resume", "Back to Game", x, y, colW, bh, Ui.PRIMARY, true, -1, this::back);
        y += bh + g;
        ui.button("ach", "Achievements", x, y, half, bh, Ui.SECONDARY, mc.thePlayer != null, -1,
                () -> mc.displayGuiScreen(new GuiAchievements(this, mc.thePlayer.getStatFileWriter())));
        ui.button("stats", "Statistics", x + half + g, y, half, bh, Ui.SECONDARY, mc.thePlayer != null, -1,
                () -> mc.displayGuiScreen(new GuiStats(this, mc.thePlayer.getStatFileWriter())));
        y += bh + g;
        ui.button("lan", "Open to LAN", x, y, colW, bh, Ui.SECONDARY, canLan, -1, () -> mc.displayGuiScreen(new GuiShareToLan(this)));
        y += bh + g;
        ui.button("opts", "Options...", x, y, half, bh, Ui.SECONDARY, true, -1, () -> mc.displayGuiScreen(new SettingsScreen(this, null)));
        ui.button("modopts", "Mod Options...", x + half + g, y, half, bh, Ui.SECONDARY, true, -1,
                () -> mc.displayGuiScreen(new net.minecraftforge.fml.client.GuiModList(this))); // what Forge 1.8.9 "Mod Options" opens
        y += bh + g;
        ui.button("quit", quit, x, y, colW, bh, Ui.SECONDARY, !quitting, -1, this::quit);
        y += bh + 14;
        // one quiet way into the 1227 modules (also Right Ctrl in game)
        ui.button("modules", "1227 Modules", x + colW / 2f - 50, y, 100, 16, Ui.GHOST, true, Glyph.GEAR, () -> ClickGui.open(null, this));
    }

    /** Same steps as Minecraft's pause menu "Disconnect" / "Save and Quit to Title". */
    private void quit() {
        quitting = true;
        boolean integrated = mc.isIntegratedServerRunning();
        if (mc.theWorld != null) mc.theWorld.sendQuittingDisconnectingPacket();
        mc.loadWorld((WorldClient) null);
        if (integrated) mc.displayGuiScreen(new GuiMainMenu());
        else mc.displayGuiScreen(new GuiMultiplayer(new GuiMainMenu()));
    }
}
