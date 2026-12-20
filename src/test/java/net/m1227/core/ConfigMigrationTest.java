package net.m1227.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.Test;

/** Config format 4 (1.28): HUD positions saved before it are marked so they are read as screen fractions. */
public class ConfigMigrationTest {
    private static JsonObject parse(String s) {
        return new JsonParser().parse(s).getAsJsonObject();
    }

    @Test
    public void oldHudPositionsAreMarkedLegacy() {
        JsonObject root = parse("{\"version\":3,\"modules\":{"
                + "\"Watermark\":{\"enabled\":true,\"settings\":{\"x\":0.9,\"y\":0.01,\"Scale\":1.0}},"
                + "\"Motion Blur\":{\"enabled\":false,\"settings\":{\"Strength\":0.5}}}}");
        ConfigManager.migrate(root);
        JsonObject mods = root.getAsJsonObject("modules");
        JsonObject wm = mods.getAsJsonObject("Watermark").getAsJsonObject("settings");
        assertEquals(0, wm.get("anchor").getAsInt());
        assertEquals(0.9, wm.get("x").getAsDouble(), 1e-9); // the value itself is untouched
        assertFalse(mods.getAsJsonObject("Motion Blur").getAsJsonObject("settings").has("anchor"));
        assertEquals(ConfigManager.FORMAT, root.get("version").getAsInt());
    }

    @Test
    public void currentFilesAreLeftAlone() {
        JsonObject root = parse("{\"version\":4,\"modules\":{\"Watermark\":{\"settings\":{\"x\":1.0,\"y\":0.0,\"anchor\":1}}}}");
        ConfigManager.migrate(root);
        JsonObject wm = root.getAsJsonObject("modules").getAsJsonObject("Watermark").getAsJsonObject("settings");
        assertEquals(1, wm.get("anchor").getAsInt());
        assertTrue(wm.get("x").getAsDouble() == 1.0);
    }

    @Test
    public void motionBlurModeBecomesTrigger() {
        JsonObject root = parse("{\"version\":4,\"modules\":{\"Motion Blur\":{\"enabled\":true,\"settings\":{\"Mode\":\"Constant\",\"Intensity\":0.5}}}}");
        ConfigManager.migrate(root);
        JsonObject s = root.getAsJsonObject("modules").getAsJsonObject("Motion Blur").getAsJsonObject("settings");
        assertEquals("Constant", s.get("Trigger").getAsString());
        assertFalse(s.has("Mode")); // so the new Mode starts at its default (Directional)
    }

    @Test
    public void displayF11ModeGoesBackOff() {
        JsonObject root = parse("{\"version\":5,\"modules\":{\"Display\":{\"settings\":{\"Use the chosen fullscreen mode with F11\":true,"
                + "\"Use the saved window size at start-up\":true}}}}");
        ConfigManager.migrate(root);
        JsonObject s = root.getAsJsonObject("modules").getAsJsonObject("Display").getAsJsonObject("settings");
        assertFalse(s.get("Use the chosen fullscreen mode with F11").getAsBoolean());
        assertTrue(s.get("Use the saved window size at start-up").getAsBoolean()); // a choice the player made stays
    }

    @Test
    public void optionsOpensMinecraftsScreenAgain() {
        JsonObject root = parse("{\"version\":6,\"modules\":{\"Interface\":{\"settings\":{\"Options opens 1227 Settings\":true,\"1227 pause menu\":true}}}}");
        ConfigManager.migrate(root);
        JsonObject s = root.getAsJsonObject("modules").getAsJsonObject("Interface").getAsJsonObject("settings");
        assertFalse(s.get("Options opens 1227 Settings").getAsBoolean());
        // (format 8 then turns "1227 pause menu" off too, see minecraftsPauseMenuByDefault)
    }

    @Test
    public void minecraftsPauseMenuByDefault() {
        JsonObject root = parse("{\"version\":7,\"modules\":{\"Interface\":{\"settings\":{\"1227 pause menu\":true,\"1227 main menu\":true}}}}");
        ConfigManager.migrate(root);
        JsonObject s = root.getAsJsonObject("modules").getAsJsonObject("Interface").getAsJsonObject("settings");
        assertFalse(s.get("1227 pause menu").getAsBoolean());
        assertTrue(s.get("1227 main menu").getAsBoolean());
    }

    @Test
    public void glassBackgroundsBecomeSolid() {
        JsonObject root = parse("{\"version\":8,\"modules\":{"
                + "\"Dynamic Island\":{\"settings\":{\"Background style\":\"Liquid Glass\"}},"
                + "\"Watermark\":{\"settings\":{\"x\":0.01,\"y\":0.01,\"Background\":\"Liquid Glass\",\"Background opacity\":0.55}},"
                + "\"Info Bar\":{\"settings\":{\"x\":0.01,\"y\":0.08,\"Background\":\"Neon\",\"Background opacity\":0.4}}}}");
        ConfigManager.migrate(root);
        JsonObject mods = root.getAsJsonObject("modules");
        assertEquals("Solid", mods.getAsJsonObject("Dynamic Island").getAsJsonObject("settings").get("Background style").getAsString());
        JsonObject wm = mods.getAsJsonObject("Watermark").getAsJsonObject("settings");
        assertEquals("Solid", wm.get("Background").getAsString());
        assertEquals(0.72, wm.get("Background opacity").getAsDouble(), 1e-9);
        // a non-glass look the player chose stays as it is
        assertEquals("Neon", mods.getAsJsonObject("Info Bar").getAsJsonObject("settings").get("Background").getAsString());
    }
}
