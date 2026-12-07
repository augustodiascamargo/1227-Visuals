package net.m1227.module;

import java.io.File;
import net.m1227.Mod1227;
import net.m1227.core.Category;
import net.m1227.core.Module;
import net.m1227.core.Setting;

/**
 * Settings of the 1227 client interface: which Minecraft screens are replaced by 1227's own
 * (main menu, pause, servers, options, death, disconnect), the restyle of the remaining vanilla
 * screens, and the menu background. Every replacement can be turned off here, and every 1227
 * screen keeps a way to open the original one.
 */
public final class InterfaceModule extends Module {
    public static InterfaceModule INSTANCE;
    /** 1.28.5: 1227 look (buttons, background) on Minecraft's own Options screens. */
    public final Setting.Bool vanillaLook;
    public final Setting.Bool mainMenu, pauseMenu, servers, worlds, character, walkIn, options, death, disconnect, restyle, parallax, changelog, pauseBlur;
    public final Setting.Mode background, layout, intro, introWhen, hudFont;
    public final Setting.Text image, title;
    public final Setting.Bool customTitle;
    private String appliedTitle;
    private int titleTicks;
    public final Setting.Num dim;

    public InterfaceModule() {
        super("Interface", "1227 main menu, pause menu, server list, settings and screen style.", Category.SETTINGS, true);
        INSTANCE = this;
        mainMenu = add(new Setting.Bool("1227 main menu", true));
        pauseMenu = add(new Setting.Bool("1227 pause menu", true));
        servers = add(new Setting.Bool("1227 server list", true));
        worlds = add(new Setting.Bool("1227 world list", true));
        // 1.28.3: off by default; Options is Minecraft's own screen (with a "1227 Settings..." button), like Lunar
        options = add(new Setting.Bool("Options opens 1227 Settings", false));
        death = add(new Setting.Bool("1227 death screen", true));
        disconnect = add(new Setting.Bool("1227 disconnect screen", true));
        restyle = add(new Setting.Bool("Restyle connecting, loading and confirmation screens", true));
        vanillaLook = add(new Setting.Bool("1227 look for Minecraft's options", true));
        layout = add(new Setting.Mode("Main menu layout", "Left", "Left", "Center"));
        character = add(new Setting.Bool("Your character on the main menu", true));
        walkIn = add(new Setting.Bool("Character walks in", true)).showIf(() -> character.on());
        intro = add(new Setting.Mode("Opening animation", "Press to enter", "Press to enter", "Converge", "Glitch", "Minimal", "Off"));
        introWhen = add(new Setting.Mode("Play the animation", "When the game starts", "When the game starts", "Every time the menu opens"))
                .showIf(() -> !intro.is("Off"));
        add(new Setting.Action("Preview the opening animation", () -> net.m1227.client.menu.MainMenuScreen.preview()));
        background = add(new Setting.Mode("Menu background", "Aurora", "Aurora", "Smoke", "Constellation", "Image", "Solid"));
        image = add(new Setting.Text("Background image file", "", 64, "empty = first image in config/1227/backgrounds"))
                .showIf(() -> background.is("Image"));
        add(new Setting.Action("Open backgrounds folder", () -> net.m1227.client.menu.MenuBackground.openFolder()));
        dim = add(new Setting.Num("Background dim", 0.35, 0.0, 0.9, 0.05, ""));
        parallax = add(new Setting.Bool("Background follows the mouse", true));
        changelog = add(new Setting.Bool("Show what's new on the main menu", true));
        pauseBlur = add(new Setting.Bool("Blur the game behind the pause menu", true));
        // 1.28: the HUD uses the same smooth typeface as the menus (Minecraft's pixel font on request)
        hudFont = add(new Setting.Mode("HUD font", "Smooth", "Smooth", "Minecraft"));
        customTitle = add(new Setting.Bool("Custom window title", true));
        title = add(new Setting.Text("Window title", "1227 Client \u00b7 Minecraft 1.8.9", 60, "text of the game window's title bar"))
                .showIf(() -> customTitle.on());
    }

    /** Keeps the game window's title in sync with the setting (checked once a second). */
    @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
    public void onTick(net.minecraftforge.fml.common.gameevent.TickEvent.ClientTickEvent e) {
        if (e.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END || ++titleTicks % 20 != 0) return;
        String want = customTitle.on() ? title.get().trim() : "Minecraft 1.8.9";
        if (want.isEmpty()) want = "Minecraft 1.8.9";
        if (!want.equals(appliedTitle)) {
            org.lwjgl.opengl.Display.setTitle(want);
            appliedTitle = want;
        }
    }

    @Override
    public boolean toggleable() {
        return false;
    }

    /** True when HUD elements draw their text with the smooth 1227 typeface. */
    public static boolean smoothHud() {
        return INSTANCE == null || INSTANCE.hudFont.is("Smooth");
    }

    public static boolean on(Setting.Bool b) {
        return INSTANCE != null && b.on();
    }

    public static File backgroundsDir() {
        File d = new File(new File(Mod1227.configDir, "1227"), "backgrounds");
        d.mkdirs();
        return d;
    }
}
