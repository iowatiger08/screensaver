import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

/**
 * Persistent user settings for the screensaver, stored as a small properties
 * file in the user's home directory. Governs which modules run, how they cycle,
 * and how they spread across monitors.
 */
public final class Config {

    private static final Path FILE =
            Paths.get(System.getProperty("user.home"), ".matrix-afterdark-screensaver.properties");

    private final Set<SceneType> enabled = new LinkedHashSet<>();
    private boolean autoCycle = true;
    private int cycleSeconds = 30;
    private boolean allScreens = true;
    private boolean sameSceneEverywhere = false;

    public Config() {
        // Default: every module enabled, in registry order.
        for (SceneType t : SceneType.values()) {
            enabled.add(t);
        }
    }

    // --- accessors ---------------------------------------------------------

    public boolean isEnabled(SceneType t) {
        return enabled.contains(t);
    }

    public void setEnabled(SceneType t, boolean on) {
        if (on) {
            enabled.add(t);
        } else {
            enabled.remove(t);
        }
    }

    /** Enabled modules in registry order; never empty (falls back to all). */
    public List<SceneType> enabledScenes() {
        List<SceneType> list = new ArrayList<>();
        for (SceneType t : SceneType.values()) {
            if (enabled.contains(t)) {
                list.add(t);
            }
        }
        if (list.isEmpty()) {
            for (SceneType t : SceneType.values()) {
                list.add(t);
            }
        }
        return list;
    }

    public boolean isAutoCycle() { return autoCycle; }
    public void setAutoCycle(boolean v) { autoCycle = v; }

    public int getCycleSeconds() { return cycleSeconds; }
    public void setCycleSeconds(int v) { cycleSeconds = Math.max(3, v); }

    public boolean isAllScreens() { return allScreens; }
    public void setAllScreens(boolean v) { allScreens = v; }

    public boolean isSameSceneEverywhere() { return sameSceneEverywhere; }
    public void setSameSceneEverywhere(boolean v) { sameSceneEverywhere = v; }

    // --- persistence -------------------------------------------------------

    public static Config load() {
        Config c = new Config();
        if (!Files.exists(FILE)) {
            return c;
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) {
            p.load(in);
        } catch (IOException e) {
            return c;   // fall back to defaults on any read error
        }

        String modules = p.getProperty("modules");
        if (modules != null) {
            c.enabled.clear();
            for (String name : modules.split(",")) {
                String trimmed = name.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                try {
                    c.enabled.add(SceneType.valueOf(trimmed));
                } catch (IllegalArgumentException ignored) {
                    // unknown/renamed module — skip
                }
            }
            if (c.enabled.isEmpty()) {
                for (SceneType t : SceneType.values()) {
                    c.enabled.add(t);
                }
            }
        }
        c.autoCycle = Boolean.parseBoolean(p.getProperty("autoCycle", "true"));
        c.cycleSeconds = parseInt(p.getProperty("cycleSeconds"), 30);
        c.allScreens = Boolean.parseBoolean(p.getProperty("allScreens", "true"));
        c.sameSceneEverywhere =
                Boolean.parseBoolean(p.getProperty("sameSceneEverywhere", "false"));
        return c;
    }

    public void save() {
        Properties p = new Properties();
        StringBuilder modules = new StringBuilder();
        for (SceneType t : SceneType.values()) {
            if (enabled.contains(t)) {
                if (modules.length() > 0) {
                    modules.append(',');
                }
                modules.append(t.name());
            }
        }
        p.setProperty("modules", modules.toString());
        p.setProperty("autoCycle", Boolean.toString(autoCycle));
        p.setProperty("cycleSeconds", Integer.toString(cycleSeconds));
        p.setProperty("allScreens", Boolean.toString(allScreens));
        p.setProperty("sameSceneEverywhere", Boolean.toString(sameSceneEverywhere));
        try (OutputStream out = Files.newOutputStream(FILE)) {
            p.store(out, "Matrix + After Dark screensaver settings");
        } catch (IOException e) {
            System.err.println("Could not save settings: " + e.getMessage());
        }
    }

    private static int parseInt(String s, int fallback) {
        if (s == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
