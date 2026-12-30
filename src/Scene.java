import java.awt.Graphics2D;

/**
 * A single screensaver effect. Implementations own their own state and are
 * driven by the render loop in {@link ScreensaverFrame}.
 */
public interface Scene {

    /** Human-readable name shown briefly when the scene is switched to. */
    String name();

    /**
     * Called whenever this scene becomes active, or when the surface is
     * resized. Use it to (re)initialise anything that depends on dimensions.
     */
    void init(int width, int height);

    /**
     * Advance the animation.
     *
     * @param dtSeconds elapsed wall-clock time since the previous frame
     */
    void update(double dtSeconds);

    /** Draw the current frame. The panel is already cleared to black. */
    void render(Graphics2D g, int width, int height);
}
