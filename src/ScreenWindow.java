import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsDevice;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.JFrame;
import javax.swing.JPanel;

/**
 * One fullscreen window bound to a single physical display. Owns its own set of
 * scene instances (sized to this screen) and its own current-module index, so
 * every monitor can show a different effect. Animation timing and input are
 * driven by {@link ScreensaverController}.
 */
public final class ScreenWindow extends JFrame {

    private final ScreensaverController controller;
    private final GraphicsDevice device;
    private final List<SceneType> types;
    private final Scene[] scenes;
    private final Canvas canvas = new Canvas();

    private int current;
    private double bannerTime;
    private double cycleTimer;
    private final boolean showBanner;

    public ScreenWindow(ScreensaverController controller, GraphicsDevice device,
                        List<SceneType> types, boolean showBanner) {
        this.controller = controller;
        this.device = device;
        this.types = types;
        this.showBanner = showBanner;
        this.scenes = new Scene[types.size()];
        for (int i = 0; i < types.size(); i++) {
            scenes[i] = types.get(i).create();
        }

        setUndecorated(true);
        setBackground(Color.BLACK);
        add(canvas);

        Input input = new Input();
        canvas.addKeyListener(input);
        canvas.addMouseListener(input);
        canvas.addMouseMotionListener(input);
        canvas.setFocusable(true);

        // Re-init the active scene whenever the surface gets a real size, so
        // fullscreen layout timing can never leave a scene sized to 0×0.
        canvas.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                int w = canvas.getWidth();
                int h = canvas.getHeight();
                if (w > 0 && h > 0) {
                    scenes[current].init(w, h);
                }
            }
        });
    }

    /** Position on this display and go fullscreen. */
    public void display(boolean exclusive) {
        Rectangle b = device.getDefaultConfiguration().getBounds();
        setBounds(b);
        setVisible(true);
        if (exclusive && device.isFullScreenSupported()) {
            try {
                device.setFullScreenWindow(this);
            } catch (RuntimeException ignored) {
                // Keep the plain undecorated bounds if exclusive mode is refused.
            }
        } else {
            setAlwaysOnTop(true);
        }
        canvas.requestFocusInWindow();
    }

    public void setScene(int index) {
        current = wrap(index);
        int w = canvas.getWidth();
        int h = canvas.getHeight();
        if (w > 0 && h > 0) {
            scenes[current].init(w, h);
        }
        // If the surface isn't sized yet, the resize listener will init it.
        bannerTime = 2.5;
        cycleTimer = 0;
    }

    public int sceneCount() {
        return scenes.length;
    }

    public int currentIndex() {
        return current;
    }

    /**
     * Advance this window's animation. When {@code ownCycle} is true the window
     * also runs its own auto-cycle clock (independent-per-screen mode).
     */
    public void update(double dt, boolean ownCycle, double cycleSeconds) {
        scenes[current].update(dt);
        if (bannerTime > 0) {
            bannerTime -= dt;
        }
        if (ownCycle) {
            cycleTimer += dt;
            if (cycleTimer >= cycleSeconds) {
                setScene(current + 1);
            }
        }
        canvas.repaint();
    }

    public void releaseFullScreen() {
        if (device.getFullScreenWindow() == this) {
            device.setFullScreenWindow(null);
        }
    }

    private int wrap(int i) {
        int n = scenes.length;
        return ((i % n) + n) % n;
    }

    private final class Canvas extends JPanel {
        Canvas() {
            setBackground(Color.BLACK);
            setDoubleBuffered(true);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            int w = getWidth();
            int h = getHeight();
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, w, h);
            scenes[current].render(g, w, h);
            if (showBanner && bannerTime > 0) {
                drawBanner(g, w, h);
            }
        }

        private void drawBanner(Graphics2D g, int w, int h) {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            float fade = (float) Math.min(1.0, bannerTime);
            String label = (current + 1) + " / " + scenes.length + "  —  "
                    + types.get(current).displayName();
            String hint = "1-" + scenes.length
                    + " switch · SPACE next · C cycle · ESC quit";

            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(18, h / 30)));
            g.setColor(new Color(1f, 1f, 1f, 0.85f * fade));
            g.drawString(label, 40, h - 70);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, Math.max(12, h / 60)));
            g.setColor(new Color(1f, 1f, 1f, 0.5f * fade));
            g.drawString(hint, 40, h - 40);
        }
    }

    private final class Input extends MouseAdapter implements KeyListener {
        @Override
        public void keyPressed(KeyEvent e) {
            controller.onKey(e.getKeyCode());
        }
        @Override public void keyReleased(KeyEvent e) { }
        @Override public void keyTyped(KeyEvent e) { }

        @Override
        public void mousePressed(MouseEvent e) {
            controller.onPointerActivity(true);
        }
        @Override
        public void mouseMoved(MouseEvent e) {
            controller.onPointerActivity(false);
        }
        @Override
        public void mouseDragged(MouseEvent e) {
            controller.onPointerActivity(false);
        }
    }
}
