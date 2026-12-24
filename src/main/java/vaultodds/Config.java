package vaultodds;

import net.fabricmc.loader.api.FabricLoader;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Settings, saved in config/dropglass.properties. */
final class Config {
    static final String[] SHOW = {"Mobs and blocks", "Mobs only", "Blocks only"};
    static final String[] ACTIVATION = {"Automatic (key turns it on/off)", "Only while holding the key"};
    static final String[] SIZE = {"Small", "Normal", "Large"};
    static int show = 0, activation = 0, size = 1;
    static boolean enabled = true, decorations = true, animations = true, egg = true, bold = false, italic = false;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("dropglass.properties");
    }

    static void load() {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file())) {
            p.load(in);
            show = number(p, "show", show, 3);
            activation = number(p, "activation", activation, 2);
            size = number(p, "size", size, 3);
            enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
            decorations = Boolean.parseBoolean(p.getProperty("decorations", "true"));
            animations = Boolean.parseBoolean(p.getProperty("animations", "true"));
            bold = Boolean.parseBoolean(p.getProperty("bold", "false"));
            italic = Boolean.parseBoolean(p.getProperty("italic", "false"));
            egg = Boolean.parseBoolean(p.getProperty("egg", "true"));
        } catch (Exception e) {
            // First run or unreadable file: keep the defaults
        }
    }

    private static int number(Properties p, String key, int fallback, int count) {
        try {
            return Math.floorMod(Integer.parseInt(p.getProperty(key)), count);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    static void save() {
        Properties p = new Properties();
        p.setProperty("show", "" + show);
        p.setProperty("activation", "" + activation);
        p.setProperty("size", "" + size);
        p.setProperty("bold", "" + bold);
        p.setProperty("italic", "" + italic);
        p.setProperty("enabled", "" + enabled);
        p.setProperty("decorations", "" + decorations);
        p.setProperty("animations", "" + animations);
        p.setProperty("egg", "" + egg);
        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "Dropglass");
        } catch (Exception e) {
            System.err.println("[Dropglass] Could not save settings: " + e);
        }
    }
}
