import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Timer;

/**
 * Orchestrates the whole screensaver: opens one {@link ScreenWindow} per display
 * (or just the primary), drives them all from a single ~60fps clock, routes
 * input, and handles auto-cycling — either the same module everywhere or a
 * different one per screen.
 */
public final class ScreensaverController {

    private final Config config;
    private final List<SceneType> types;
    private final List<ScreenWindow> windows = new ArrayList<>();

    private final boolean sameEverywhere;
    private Timer loop;
    private long lastNanos;
    private boolean armed;                 // mouse-dismiss becomes active after a grace period
    private boolean autoCycle;
    private double sharedCycleTimer;       // used only in same-everywhere mode
    private int sharedIndex;

    public ScreensaverController(Config config) {
        this.config = config;
        this.types = config.enabledScenes();
        this.autoCycle = config.isAutoCycle();
        this.sameEverywhere = config.isSameSceneEverywhere();
    }

    public void start() {
        GraphicsEnvironment env = GraphicsEnvironment.getLocalGraphicsEnvironment();
        GraphicsDevice[] devices = config.isAllScreens()
                ? env.getScreenDevices()
                : new GraphicsDevice[]{env.getDefaultScreenDevice()};

        for (int i = 0; i < devices.length; i++) {
            ScreenWindow win = new ScreenWindow(this, devices[i], types, true);
            windows.add(win);
        }
        for (ScreenWindow win : windows) {
            win.display(true);
        }

        // Assign starting scenes now that the windows are sized.
        for (int i = 0; i < windows.size(); i++) {
            int start = sameEverywhere ? 0 : (i % types.size());
            windows.get(i).setScene(start);
        }
        sharedIndex = 0;

        // Arm mouse-dismiss after a short grace period so start-up jitter
        // doesn't close the saver immediately.
        Timer arm = new Timer(700, e -> armed = true);
        arm.setRepeats(false);
        arm.start();

        lastNanos = System.nanoTime();
        loop = new Timer(16, e -> tick());
        loop.start();
    }

    private void tick() {
        long now = System.nanoTime();
        double dt = (now - lastNanos) / 1_000_000_000.0;
        lastNanos = now;
        if (dt > 0.1) {
            dt = 0.1;
        }

        boolean ownCycle = autoCycle && !sameEverywhere;
        for (ScreenWindow win : windows) {
            win.update(dt, ownCycle, config.getCycleSeconds());
        }

        if (autoCycle && sameEverywhere) {
            sharedCycleTimer += dt;
            if (sharedCycleTimer >= config.getCycleSeconds()) {
                sharedCycleTimer = 0;
                sharedIndex = (sharedIndex + 1) % types.size();
                for (ScreenWindow win : windows) {
                    win.setScene(sharedIndex);
                }
            }
        }
    }

    // --- input from any window --------------------------------------------

    public void onKey(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_ESCAPE:
            case KeyEvent.VK_Q:
                exit();
                return;
            case KeyEvent.VK_SPACE:
                advanceAll();
                return;
            case KeyEvent.VK_C:
                autoCycle = !autoCycle;
                sharedCycleTimer = 0;
                return;
            default:
                if (keyCode >= KeyEvent.VK_1 && keyCode <= KeyEvent.VK_9) {
                    int idx = keyCode - KeyEvent.VK_1;
                    if (idx < types.size()) {
                        setAll(idx);
                    }
                    return;
                }
                exit();   // any other key dismisses, like a real screensaver
        }
    }

    public void onPointerActivity(boolean click) {
        if (click || armed) {
            exit();
        }
    }

    private void advanceAll() {
        sharedIndex = (sharedIndex + 1) % types.size();
        for (ScreenWindow win : windows) {
            win.setScene(win.currentIndex() + 1);
        }
    }

    private void setAll(int index) {
        sharedIndex = index;
        for (ScreenWindow win : windows) {
            win.setScene(index);
        }
    }

    private void exit() {
        if (loop != null) {
            loop.stop();
        }
        for (ScreenWindow win : windows) {
            win.releaseFullScreen();
            win.dispose();
        }
        System.exit(0);
    }
}
