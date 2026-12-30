import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.Random;

/**
 * After Dark's "Spotlight": the screen goes dark and a soft roaming spotlight
 * sweeps across it, revealing a hidden night scene beneath — a starry sky, a
 * moon, and a distant skyline — only where the beam falls.
 */
public final class SpotlightScene implements Scene {

    private final Random rng = new Random();

    private int width;
    private int height;
    private double radius;

    // Spotlight centre driven by two out-of-phase oscillators for a smooth,
    // never-repeating wander.
    private double t;
    private double ax, ay, bx, by;   // amplitudes/frequencies

    // Hidden background.
    private int[] starX;
    private int[] starY;
    private float[] starMag;

    @Override
    public String name() {
        return "Spotlight";
    }

    @Override
    public void init(int width, int height) {
        this.width = width;
        this.height = height;
        this.radius = Math.min(width, height) * 0.17;
        t = 0;
        ax = 0.23 + rng.nextDouble() * 0.15;
        ay = 0.19 + rng.nextDouble() * 0.15;
        bx = 0.11 + rng.nextDouble() * 0.09;
        by = 0.13 + rng.nextDouble() * 0.09;

        int stars = Math.max(120, (width * height) / 6000);
        starX = new int[stars];
        starY = new int[stars];
        starMag = new float[stars];
        for (int i = 0; i < stars; i++) {
            starX[i] = rng.nextInt(width);
            starY[i] = rng.nextInt((int) (height * 0.7));
            starMag[i] = 0.3f + rng.nextFloat() * 0.7f;
        }
    }

    @Override
    public void update(double dt) {
        t += dt;
    }

    private Point2D center() {
        double cx = width / 2.0
                + Math.sin(t * ax) * (width * 0.5 - radius)
                + Math.sin(t * bx + 1.7) * (width * 0.12);
        double cy = height / 2.0
                + Math.cos(t * ay) * (height * 0.5 - radius)
                + Math.cos(t * by + 0.6) * (height * 0.12);
        return new Point2D.Double(cx, cy);
    }

    @Override
    public void render(Graphics2D g, int width, int height) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        // Dark room.
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, width, height);

        Point2D c = center();
        double reveal = radius * 1.15;

        // Clip to the beam and paint the hidden scene inside it.
        java.awt.Shape oldClip = g.getClip();
        g.setClip(new Ellipse2D.Double(c.getX() - reveal, c.getY() - reveal,
                reveal * 2, reveal * 2));
        paintHiddenScene(g);
        g.setClip(oldClip);

        // Feather the beam edge: transparent at the centre fading to black out.
        float r = (float) reveal;
        RadialGradientPaint feather = new RadialGradientPaint(
                new Point2D.Double(c.getX(), c.getY()), r,
                new float[]{0f, 0.72f, 1f},
                new Color[]{new Color(0, 0, 0, 0),
                        new Color(0, 0, 0, 0),
                        new Color(0, 0, 0, 255)});
        g.setPaint(feather);
        g.fill(new Ellipse2D.Double(c.getX() - r, c.getY() - r, r * 2, r * 2));
    }

    private void paintHiddenScene(Graphics2D g) {
        // Night sky gradient.
        g.setPaint(new java.awt.GradientPaint(0, 0, new Color(20, 24, 60),
                0, height, new Color(8, 10, 26)));
        g.fillRect(0, 0, width, height);

        // Stars.
        for (int i = 0; i < starX.length; i++) {
            int b = (int) (160 + 95 * starMag[i]);
            g.setColor(new Color(b, b, Math.min(255, b + 20)));
            int s = starMag[i] > 0.8f ? 2 : 1;
            g.fillRect(starX[i], starY[i], s, s);
        }

        // Moon.
        double mx = width * 0.72;
        double my = height * 0.22;
        double mr = Math.min(width, height) * 0.09;
        g.setColor(new Color(240, 240, 220));
        g.fill(new Ellipse2D.Double(mx - mr, my - mr, mr * 2, mr * 2));
        g.setColor(new Color(215, 215, 195));
        g.fill(new Ellipse2D.Double(mx - mr * 0.4, my - mr * 0.5, mr * 0.4, mr * 0.4));
        g.fill(new Ellipse2D.Double(mx + mr * 0.1, my + mr * 0.1, mr * 0.3, mr * 0.3));

        // Distant skyline.
        g.setColor(new Color(12, 14, 30));
        double baseY = height * 0.78;
        double bx = 0;
        int seed = 1;
        while (bx < width) {
            seed = seed * 1103515245 + 12345;
            int bw = 40 + Math.abs((seed >> 8) % 90);
            seed = seed * 1103515245 + 12345;
            int bh = 60 + Math.abs((seed >> 8) % (int) (height * 0.18));
            g.fillRect((int) bx, (int) (baseY - bh), bw, (int) (height - baseY + bh));
            // A few lit windows.
            g.setColor(new Color(200, 190, 90, 160));
            for (int wy = (int) (baseY - bh) + 8; wy < baseY - 8; wy += 16) {
                for (int wx = (int) bx + 6; wx < bx + bw - 6; wx += 14) {
                    if (((wx + wy) / 7) % 3 == 0) {
                        g.fillRect(wx, wy, 5, 7);
                    }
                }
            }
            g.setColor(new Color(12, 14, 30));
            bx += bw + 4;
        }
    }
}
