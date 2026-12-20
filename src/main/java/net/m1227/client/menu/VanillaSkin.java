package net.m1227.client.menu;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.m1227.Mod1227;
import net.m1227.client.Reflect;
import net.m1227.module.ClientModule;
import net.m1227.module.InterfaceModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * 1227 look for Minecraft's own Options screens (1.28.5, like Lunar): same layout, same buttons,
 * same logic, only the look changes.
 * <p>
 * While one of these screens is open, the two textures they draw with are swapped for ones 1227
 * paints itself: the button texture (dark rounded buttons with a soft rim, the accent colour on
 * hover, the hotbar copied unchanged from the texture in use, resource packs included) and the
 * dirt background (a graphite tone instead of dirt). Button text stays white on hover instead of
 * yellow. The originals are put back as soon as the player leaves these screens, so nothing else
 * in the game changes. Interface > "1227 look for Minecraft's options" turns it off.
 */
public final class VanillaSkin {
    public static final VanillaSkin INSTANCE = new VanillaSkin();

    private static final ResourceLocation WIDGETS = new ResourceLocation("textures/gui/widgets.png");
    private static final ResourceLocation BACKGROUND = new ResourceLocation("textures/gui/options_background.png");

    /** Minecraft's and Forge's option screens (class names, so a missing class never breaks loading). */
    private static final String[] SCREENS = {
            "net.minecraft.client.gui.GuiIngameMenu", "net.minecraft.client.gui.GuiOptions", "net.minecraft.client.gui.GuiVideoSettings",
            "net.minecraft.client.gui.GuiControls", "net.minecraft.client.gui.GuiScreenOptionsSounds",
            "net.minecraft.client.gui.ScreenChatOptions", "net.minecraft.client.gui.GuiCustomizeSkin",
            "net.minecraft.client.gui.GuiLanguage", "net.minecraft.client.gui.GuiSnooper",
            // not Resource Packs: changing packs reloads every texture while the look would be applied
            "net.minecraft.client.gui.stream.GuiStreamOptions",
            "net.minecraftforge.fml.client.GuiModList", "net.minecraftforge.fml.client.config.GuiConfig"};

    private boolean applied;
    /** Minecraft's own texture objects, kept untouched (never deleted or reloaded) while ours are shown. */
    private ITextureObject origWidgets, origBackground;
    private DynamicTexture ownWidgets, ownBackground;
    private int builtAccent = -1;
    /** Buttons whose text colour we set (to give it back when the look is turned off). */
    private final Map<GuiButton, Boolean> tinted = new WeakHashMap<GuiButton, Boolean>();
    private final Map<GuiScreen, List<GuiButton>> lists = new WeakHashMap<GuiScreen, List<GuiButton>>();

    private VanillaSkin() {}

    static boolean handles(GuiScreen g) {
        if (g == null) return false;
        InterfaceModule im = InterfaceModule.INSTANCE;
        if (im == null || !im.vanillaLook.on()) return false;
        String n = g.getClass().getName();
        for (String s : SCREENS) if (s.equals(n)) return true;
        // Forge config screens of other mods extend GuiConfig
        for (Class<?> c = g.getClass().getSuperclass(); c != null; c = c.getSuperclass()) {
            if (c.getName().equals("net.minecraftforge.fml.client.config.GuiConfig")) return true;
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onOpen(GuiOpenEvent e) {
        if (e.isCanceled()) return;
        if (handles(e.gui)) apply();
        else restore();
    }

    @SubscribeEvent
    public void onInit(GuiScreenEvent.InitGuiEvent.Post e) {
        if (handles(e.gui)) lists.put(e.gui, e.buttonList);
    }

    @SubscribeEvent
    public void onDraw(GuiScreenEvent.DrawScreenEvent.Pre e) {
        if (!handles(e.gui)) {
            if (applied) restore(); // the option was turned off while a screen was open
            return;
        }
        if (!applied) apply();
        int acc = ClientModule.accent() & 0xFFFFFF;
        if (acc != builtAccent) {
            // accent changed (or "One color for every module"): repaint the buttons
            restore();
            apply();
        }
        List<GuiButton> bl = lists.get(e.gui);
        if (bl != null) for (GuiButton b : bl) tint(b);
        // the option rows of Video Settings live in a list, not in the screen's buttons
        if (e.gui instanceof net.minecraft.client.gui.GuiVideoSettings) {
            Object list = Reflect.get(e.gui, net.minecraft.client.gui.GuiVideoSettings.class, net.minecraft.client.gui.GuiListExtended.class, 0);
            List<?> rows = list == null ? null : Reflect.get(list, net.minecraft.client.gui.GuiOptionsRowList.class, List.class, 0);
            if (rows != null) {
                for (Object r : rows) {
                    tint(Reflect.get(r, net.minecraft.client.gui.GuiOptionsRowList.Row.class, GuiButton.class, 0));
                    tint(Reflect.get(r, net.minecraft.client.gui.GuiOptionsRowList.Row.class, GuiButton.class, 1));
                }
            }
        }
    }

    /** White text on enabled buttons (Minecraft turns hovered text yellow); disabled keep their grey. */
    private void tint(GuiButton b) {
        if (b == null) return;
        if (b.enabled) {
            if (b.packedFGColour == 0 || tinted.containsKey(b)) {
                b.packedFGColour = 0xF2F3F7;
                tinted.put(b, Boolean.TRUE);
            }
        } else if (tinted.containsKey(b)) {
            b.packedFGColour = 0;
        }
    }

    /** TextureManager's location -> texture map (read by type, works with any mapping names). */
    @SuppressWarnings("unchecked")
    private static Map<ResourceLocation, ITextureObject> textureMap(TextureManager tm) {
        return Reflect.get(tm, TextureManager.class, Map.class, 0);
    }

    /**
     * Shows 1227's textures under Minecraft's names. 1.28.5: the original objects are only taken out
     * of the map and put back later, never deleted or reloaded; reloading them freed and re-created
     * GL texture ids, and a recycled id once made the hotbar draw with the font atlas.
     */
    private void apply() {
        if (applied) return;
        Minecraft mc = Minecraft.getMinecraft();
        TextureManager tm = mc.getTextureManager();
        Map<ResourceLocation, ITextureObject> map = textureMap(tm);
        if (map == null) return; // no access: keep Minecraft's look
        try {
            BufferedImage widgets = paintWidgets(readOriginal(mc, WIDGETS));
            BufferedImage bg = paintBackground();
            ownWidgets = new DynamicTexture(widgets);
            ownBackground = new DynamicTexture(bg);
            origWidgets = map.get(WIDGETS);
            origBackground = map.get(BACKGROUND);
            map.put(WIDGETS, ownWidgets);
            map.put(BACKGROUND, ownBackground);
            builtAccent = ClientModule.accent() & 0xFFFFFF;
            applied = true;
        } catch (Throwable t) {
            Mod1227.LOGGER.warn("1227: could not restyle Minecraft's option screens (they keep their own look)", t);
            builtAccent = ClientModule.accent() & 0xFFFFFF;
            restore();
        }
    }

    private void restore() {
        if (applied) {
            Map<ResourceLocation, ITextureObject> map = textureMap(Minecraft.getMinecraft().getTextureManager());
            if (map != null) {
                back(map, WIDGETS, origWidgets, ownWidgets);
                back(map, BACKGROUND, origBackground, ownBackground);
            }
        }
        if (ownWidgets != null) ownWidgets.deleteGlTexture();
        if (ownBackground != null) ownBackground.deleteGlTexture();
        ownWidgets = ownBackground = null;
        origWidgets = origBackground = null;
        applied = false;
        for (Map.Entry<GuiButton, Boolean> en : tinted.entrySet()) en.getKey().packedFGColour = 0;
        tinted.clear();
    }

    /** Puts Minecraft's own object back (only if ours is still the one mapped there). */
    private static void back(Map<ResourceLocation, ITextureObject> map, ResourceLocation loc, ITextureObject original, ITextureObject ours) {
        if (map.get(loc) != ours) return; // something else replaced it meanwhile: leave it
        if (original != null) map.put(loc, original);
        else map.remove(loc); // never loaded before: Minecraft loads it again when it is needed
    }

    private static BufferedImage readOriginal(Minecraft mc, ResourceLocation loc) throws Exception {
        InputStream in = mc.getResourceManager().getResource(loc).getInputStream();
        try {
            BufferedImage img = javax.imageio.ImageIO.read(in);
            BufferedImage out = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.drawImage(img, 0, 0, null);
            g.dispose();
            return out;
        } finally {
            in.close();
        }
    }

    /**
     * Repaints the three button rows of widgets.png (disabled at v=46, normal at 66, hover at 86;
     * 200 x 20 each, drawn by Minecraft as a left and a right half). Everything else in the texture
     * (hotbar, selection frame, icons) is kept as it was.
     */
    static BufferedImage paintWidgets(BufferedImage img) {
        float s = img.getWidth() / 256f;
        int accent = ClientModule.accent() & 0xFFFFFF;
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setComposite(java.awt.AlphaComposite.Clear);
        g.fillRect(0, Math.round(46 * s), Math.round(200 * s), Math.round(60 * s));
        g.setComposite(java.awt.AlphaComposite.SrcOver);
        // disabled (also the track of sliders)
        row(g, s, 46, new Color(22, 23, 29, 175), new Color(255, 255, 255, 16), null);
        // normal
        row(g, s, 66, new Color(26, 27, 34, 225), new Color(255, 255, 255, 70), new Color(255, 255, 255, 12));
        // hover: a touch of the accent in the fill and an accent rim
        Color a = new Color(accent);
        Color fill = new Color((26 * 3 + a.getRed()) / 4, (27 * 3 + a.getGreen()) / 4, (34 * 3 + a.getBlue()) / 4, 235);
        row(g, s, 86, fill, new Color(a.getRed(), a.getGreen(), a.getBlue(), 230), new Color(255, 255, 255, 18));
        g.dispose();
        return img;
    }

    private static void row(Graphics2D g, float s, int v, Color fill, Color rim, Color sheen) {
        float x = 0.5f * s, y = (v + 0.5f) * s, w = 199f * s, h = 19f * s, r = 7f * s;
        RoundRectangle2D shape = new RoundRectangle2D.Float(x, y, w, h, r * 2, r * 2);
        g.setColor(fill);
        g.fill(shape);
        if (sheen != null) {
            g.setColor(sheen);
            g.fill(new RoundRectangle2D.Float(x + 2 * s, y + 1 * s, w - 4 * s, h * 0.45f, r * 1.6f, r * 1.6f));
        }
        g.setColor(rim);
        g.setStroke(new BasicStroke(Math.max(1f, s)));
        g.draw(shape);
    }

    /**
     * The dirt background: one quiet graphite tone. Minecraft darkens this texture (to 1/4 behind
     * screens, 1/8 behind lists), so a light value here becomes the dark panels the screens show.
     */
    static BufferedImage paintBackground() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        java.util.Random r = new java.util.Random(1227);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int n = r.nextInt(7) - 3;
                img.setRGB(x, y, 0xFF000000 | ((176 + n) << 16) | ((178 + n) << 8) | (200 + n));
            }
        }
        return img;
    }
}
