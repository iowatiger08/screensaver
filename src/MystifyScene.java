import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * The "Mystify"/bouncing-lines module: a couple of polygons whose vertices
 * ricochet around the screen, each dragging a fading rainbow tail behind it.
 */
public final class MystifyScene implements Scene {

    private static final int TRAIL = 24;

    private final Random rng = new Random();
    private final List<Polygon> polygons = new ArrayList<>();

    private int width;
    private int height;

    private static final class Vertex {
        double x, y, vx, vy;
    }

    private static final class Polygon {
        Vertex[] verts;
        Deque<double[]> history = new ArrayDeque<>();  // each entry: flattened x,y pairs
        float hue;
        float hueRate;
    }

    @Override
    public String name() {
        return "Mystify";
    }

    @Override
    public void init(int width, int height) {
        this.width = width;
        this.height = height;
        polygons.clear();
        int shapes = 2;
        for (int s = 0; s < shapes; s++) {
            Polygon p = new Polygon();
            int n = 4;
            p.verts = new Vertex[n];
            double speed = Math.max(width, height) * 0.18;
            for (int i = 0; i < n; i++) {
                Vertex v = new Vertex();
                v.x = rng.nextDouble() * width;
                v.y = rng.nextDouble() * height;
                double ang = rng.nextDouble() * Math.PI * 2;
                v.vx = Math.cos(ang) * speed;
                v.vy = Math.sin(ang) * speed;
                p.verts[i] = v;
            }
            p.hue = rng.nextFloat();
            p.hueRate = 0.05f + rng.nextFloat() * 0.08f;
            polygons.add(p);
        }
    }

    @Override
    public void update(double dt) {
        for (Polygon p : polygons) {
            for (Vertex v : p.verts) {
                v.x += v.vx * dt;
                v.y += v.vy * dt;
                if (v.x < 0) { v.x = 0; v.vx = Math.abs(v.vx); }
                else if (v.x > width) { v.x = width; v.vx = -Math.abs(v.vx); }
                if (v.y < 0) { v.y = 0; v.vy = Math.abs(v.vy); }
                else if (v.y > height) { v.y = height; v.vy = -Math.abs(v.vy); }
            }
            double[] snap = new double[p.verts.length * 2];
            for (int i = 0; i < p.verts.length; i++) {
                snap[i * 2] = p.verts[i].x;
                snap[i * 2 + 1] = p.verts[i].y;
            }
            p.history.addFirst(snap);
            while (p.history.size() > TRAIL) {
                p.history.removeLast();
            }
            p.hue = (p.hue + p.hueRate * (float) dt) % 1f;
        }
    }

    @Override
    public void render(Graphics2D g, int width, int height) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        for (Polygon p : polygons) {
            int idx = 0;
            int size = p.history.size();
            for (double[] snap : p.history) {
                float f = 1f - (idx / (float) Math.max(1, size));
                float hue = (p.hue - idx * 0.01f) % 1f;
                if (hue < 0) hue += 1f;
                Color base = Color.getHSBColor(hue, 0.85f, 1f);
                int alpha = (int) (200 * f * f);
                g.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), alpha));
                g.setStroke(new BasicStroke(1.5f + 1.5f * f));
                drawPoly(g, snap);
                idx++;
            }
        }
    }

    private void drawPoly(Graphics2D g, double[] snap) {
        int n = snap.length / 2;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            g.drawLine((int) snap[i * 2], (int) snap[i * 2 + 1],
                    (int) snap[j * 2], (int) snap[j * 2 + 1]);
        }
    }
}
