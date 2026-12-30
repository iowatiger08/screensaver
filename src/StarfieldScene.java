import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Random;

/**
 * After Dark's "Warp!" starfield: stars streaking out from the centre of the
 * screen toward the viewer, leaving short motion trails as they accelerate past.
 */
public final class StarfieldScene implements Scene {

    private static final int STAR_COUNT = 700;
    private static final double FOCAL = 320.0;

    private final Random rng = new Random();

    private double[] x;
    private double[] y;
    private double[] z;
    private double[] pz;     // previous z, for trail length
    private int width;
    private int height;
    private double maxZ;

    @Override
    public String name() {
        return "Warp Starfield";
    }

    @Override
    public void init(int width, int height) {
        this.width = width;
        this.height = height;
        this.maxZ = Math.max(width, height);
        x = new double[STAR_COUNT];
        y = new double[STAR_COUNT];
        z = new double[STAR_COUNT];
        pz = new double[STAR_COUNT];
        for (int i = 0; i < STAR_COUNT; i++) {
            reset(i);
            z[i] = rng.nextDouble() * maxZ;
            pz[i] = z[i];
        }
    }

    private void reset(int i) {
        x[i] = (rng.nextDouble() * 2 - 1) * width;
        y[i] = (rng.nextDouble() * 2 - 1) * height;
        z[i] = maxZ;
        pz[i] = maxZ;
    }

    @Override
    public void update(double dt) {
        double speed = maxZ * 0.55 * dt;
        for (int i = 0; i < STAR_COUNT; i++) {
            pz[i] = z[i];
            z[i] -= speed;
            if (z[i] < 1) {
                reset(i);
            }
        }
    }

    @Override
    public void render(Graphics2D g, int width, int height) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        double cx = width / 2.0;
        double cy = height / 2.0;
        for (int i = 0; i < STAR_COUNT; i++) {
            double sx = cx + (x[i] / z[i]) * FOCAL;
            double sy = cy + (y[i] / z[i]) * FOCAL;
            double px = cx + (x[i] / pz[i]) * FOCAL;
            double py = cy + (y[i] / pz[i]) * FOCAL;

            double depth = 1.0 - z[i] / maxZ;           // 0 far … 1 near
            int bright = (int) (60 + 195 * depth);
            bright = Math.min(255, Math.max(0, bright));
            g.setColor(new Color(bright, bright, Math.min(255, bright + 20)));

            float thickness = (float) (0.5 + depth * 2.5);
            g.setStroke(new java.awt.BasicStroke(thickness));
            g.drawLine((int) px, (int) py, (int) sx, (int) sy);
        }
    }
}
