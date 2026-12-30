import javax.swing.SwingUtilities;

/**
 * Entry point for the Matrix + After Dark screensaver.
 *
 * <p>Usage:
 * <ul>
 *   <li>no arguments — open the settings control panel (default)</li>
 *   <li>{@code --start} / {@code -s} — skip the panel and run with saved settings</li>
 *   <li>{@code --config} / {@code -c} — force the settings control panel</li>
 * </ul>
 *
 * <p>While running: number keys switch modules, SPACE advances, C toggles
 * auto-cycle, and ESC / any other key / mouse activity quits. It covers every
 * connected display unless configured otherwise.
 */
public final class Main {

    public static void main(String[] args) {
        boolean startImmediately = false;
        for (String a : args) {
            String arg = a.trim().toLowerCase();
            if (arg.equals("--start") || arg.equals("-s")) {
                startImmediately = true;
            } else if (arg.equals("--config") || arg.equals("-c")) {
                startImmediately = false;
            }
        }

        Config config = Config.load();
        final boolean start = startImmediately;

        SwingUtilities.invokeLater(() -> {
            if (start) {
                new ScreensaverController(config).start();
            } else {
                new ConfigDialog(config,
                        cfg -> new ScreensaverController(cfg).start())
                        .setVisible(true);
            }
        });
    }
}
