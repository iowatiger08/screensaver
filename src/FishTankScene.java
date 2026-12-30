import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * A pseudo-3D aquarium. Fish, seaweed and bubbles live in a world-space volume
 * (x, y, and a depth axis z) and are projected with a perspective camera:
 * nearer things are drawn larger and crisper, farther things shrink and fade
 * into the blue. Everything is painted back-to-front (painter's algorithm) so
 * fish correctly pass in front of and behind one another.
 */
public final class FishTankScene implements Scene {

    private final Random rng = new Random();
    private final List<Fish> fish = new ArrayList<>();
    private final List<Bubble> bubbles = new ArrayList<>();
    private final List<Weed> weeds = new ArrayList<>();

    private int width;
    private int height;
    private double focal;      // perspective focal length in pixels
    private double cx, cy;     // vanishing point / camera centre on screen

    // Depth range of the tank. z grows into the screen.
    private static final double NEAR = 1.4;
    private static final double FAR = 11.0;
    private static final double FLOOR_Y = 2.6;   // world y of the sandy bottom

    private static final Color WATER_NEAR = new Color(24, 105, 165);
    private static final Color WATER_FAR = new Color(6, 34, 78);
    private static final Color FOG = new Color(12, 60, 120);

    private static final Color[] FISH_COLORS = {
            new Color(255, 140, 40), new Color(255, 205, 60),
            new Color(90, 190, 255), new Color(120, 230, 160),
            new Color(240, 90, 130), new Color(210, 120, 255),
    };

    private static final class Fish {
        double x, y, z;          // world position
        double size;             // world half-length
        double speed;            // world units/sec along x
        double dir;              // +1 right, -1 left
        double bobPhase, bobRate;
        double wagPhase, wagRate;
        double zDrift;           // slow depth weave
        double zPhase;
        double baseY;
        Color color;
    }

    private static final class Bubble {
        double x, y, z, r, speed, wobble, wobbleRate;
    }

    private static final class Weed {
        double x, z;
        double height;           // world height
        double phase, sway;
        int segments;
    }

    @Override
    public String name() {
        return "Fish Tank 3D";
    }

    @Override
    public void init(int width, int height) {
        this.width = width;
        this.height = height;
        this.focal = width * 0.82;
        this.cx = width / 2.0;
        this.cy = height * 0.42;

        fish.clear();
        bubbles.clear();
        weeds.clear();

        int count = Math.max(9, (width * height) / 90000);
        for (int i = 0; i < count; i++) {
            fish.add(spawnFish(true));
        }
        int bubbleCount = Math.max(16, width / 30);
        for (int i = 0; i < bubbleCount; i++) {
            Bubble b = spawnBubble();
            b.y = (rng.nextDouble() * 2 - 1) * worldHalfH(b.z);
            bubbles.add(b);
        }
        int weedCount = Math.max(10, width / 90);
        for (int i = 0; i < weedCount; i++) {
            Weed w = new Weed();
            w.z = NEAR + rng.nextDouble() * (FAR - NEAR);
            w.x = (rng.nextDouble() * 2 - 1) * worldHalfW(w.z) * 1.1;
            w.height = 0.8 + rng.nextDouble() * 1.6;
            w.phase = rng.nextDouble() * Math.PI * 2;
            w.sway = 0.15 + rng.nextDouble() * 0.2;
            w.segments = 8;
            weeds.add(w);
        }
    }

    private Fish spawnFish(boolean anywhere) {
        Fish f = new Fish();
        f.z = NEAR + rng.nextDouble() * (FAR - NEAR);
        f.size = 0.42 + rng.nextDouble() * 0.5;
        f.dir = rng.nextBoolean() ? 1 : -1;
        double limit = worldHalfW(f.z) * 1.15;
        f.x = anywhere ? (rng.nextDouble() * 2 - 1) * limit : -f.dir * limit;
        f.baseY = (rng.nextDouble() * 2 - 1) * worldHalfH(f.z) * 0.7;
        f.y = f.baseY;
        f.speed = 0.9 + rng.nextDouble() * 1.8;
        f.bobPhase = rng.nextDouble() * Math.PI * 2;
        f.bobRate = 1.2 + rng.nextDouble() * 1.4;
        f.wagPhase = rng.nextDouble() * Math.PI * 2;
        f.wagRate = 7 + rng.nextDouble() * 4;
        f.zPhase = rng.nextDouble() * Math.PI * 2;
        f.zDrift = 0.15 + rng.nextDouble() * 0.35;
        f.color = FISH_COLORS[rng.nextInt(FISH_COLORS.length)];
        return f;
    }

    private Bubble spawnBubble() {
        Bubble b = new Bubble();
        b.z = NEAR + rng.nextDouble() * (FAR - NEAR);
        b.x = (rng.nextDouble() * 2 - 1) * worldHalfW(b.z);
        b.y = worldHalfH(b.z);          // start near the bottom
        b.r = 0.02 + rng.nextDouble() * 0.05;
        b.speed = 0.6 + rng.nextDouble() * 1.1;
        b.wobble = rng.nextDouble() * Math.PI * 2;
        b.wobbleRate = 2 + rng.nextDouble() * 3;
        return b;
    }

    /** World half-width visible at a given depth (so fish fill the frame). */
    private double worldHalfW(double z) {
        return (width * 0.62) * z / focal;
    }

    private double worldHalfH(double z) {
        return (height * 0.5) * z / focal;
    }

    @Override
    public void update(double dt) {
        for (Fish f : fish) {
            f.x += f.dir * f.speed * dt;
            f.bobPhase += f.bobRate * dt;
            f.wagPhase += f.wagRate * dt;
            f.zPhase += f.zDrift * dt;
            f.z += Math.sin(f.zPhase) * 0.4 * dt;
            f.z = clamp(f.z, NEAR, FAR);
            f.y = f.baseY + Math.sin(f.bobPhase) * f.size * 0.6;
            double limit = worldHalfW(f.z) * 1.15;
            if (f.dir > 0 && f.x > limit) {
                respawn(f);
            } else if (f.dir < 0 && f.x < -limit) {
                respawn(f);
            }
        }
        for (Bubble b : bubbles) {
            b.y -= b.speed * dt;
            b.wobble += b.wobbleRate * dt;
            if (b.y < -worldHalfH(b.z)) {
                Bubble n = spawnBubble();
                b.x = n.x; b.y = n.y; b.z = n.z; b.r = n.r;
                b.speed = n.speed; b.wobble = n.wobble; b.wobbleRate = n.wobbleRate;
            }
        }
        for (Weed w : weeds) {
            w.phase += 1.1 * dt;
        }
    }

    private void respawn(Fish f) {
        Fish n = spawnFish(false);
        f.x = n.x; f.y = n.y; f.z = n.z; f.baseY = n.baseY;
        f.size = n.size; f.speed = n.speed; f.dir = n.dir;
        f.color = n.color; f.zDrift = n.zDrift; f.zPhase = n.zPhase;
    }

    @Override
    public void render(Graphics2D g, int width, int height) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        // Water column — brighter near the surface, deep blue below.
        g.setPaint(new GradientPaint(0, 0, WATER_NEAR, 0, height, WATER_FAR));
        g.fillRect(0, 0, width, height);

        drawFloor(g);
        drawGodRays(g);

        // Collect every element with its depth and paint far-to-near.
        List<Renderable> items = new ArrayList<>();
        for (Weed w : weeds) {
            items.add(new Renderable(w.z, () -> drawWeed(g, w)));
        }
        for (Bubble b : bubbles) {
            items.add(new Renderable(b.z, () -> drawBubble(g, b)));
        }
        for (Fish f : fish) {
            items.add(new Renderable(f.z, () -> drawFish(g, f)));
        }
        items.sort(Comparator.comparingDouble((Renderable r) -> r.z).reversed());
        for (Renderable r : items) {
            r.draw.run();
        }
    }

    private static final class Renderable {
        final double z;
        final Runnable draw;
        Renderable(double z, Runnable draw) {
            this.z = z;
            this.draw = draw;
        }
    }

    // --- environment -------------------------------------------------------

    private void drawFloor(Graphics2D g) {
        double horizonY = cy + (FLOOR_Y * focal / FAR);
        double frontY = cy + (FLOOR_Y * focal / NEAR);
        frontY = Math.min(frontY, height + 40);

        g.setPaint(new GradientPaint(0, (float) horizonY, new Color(30, 70, 95),
                0, (float) Math.min(height, frontY), new Color(120, 105, 70)));
        Path2D floor = new Path2D.Double();
        floor.moveTo(0, height);
        floor.lineTo(width, height);
        floor.lineTo(width, frontY);
        floor.lineTo(0, frontY);
        floor.closePath();
        g.fill(floor);

        // Perspective grid lines converging toward the vanishing point.
        g.setStroke(new BasicStroke(1.5f));
        g.setColor(new Color(180, 160, 110, 60));
        for (double wx = -6; wx <= 6; wx += 1) {
            double nearScale = focal / NEAR;
            double farScale = focal / FAR;
            int x1 = (int) (cx + wx * nearScale);
            int y1 = (int) (cy + FLOOR_Y * nearScale);
            int x2 = (int) (cx + wx * farScale);
            int y2 = (int) (cy + FLOOR_Y * farScale);
            g.drawLine(x1, y1, x2, y2);
        }
        for (double z = NEAR; z <= FAR; z += 1.2) {
            double s = focal / z;
            int y = (int) (cy + FLOOR_Y * s);
            int xl = (int) (cx - 6 * s);
            int xr = (int) (cx + 6 * s);
            g.drawLine(xl, y, xr, y);
        }
    }

    private void drawGodRays(Graphics2D g) {
        java.awt.Composite old = g.getComposite();
        for (int i = 0; i < 5; i++) {
            double bx = (i + 0.5) / 5.0 * width + Math.sin(i * 2.1) * 40;
            Path2D ray = new Path2D.Double();
            double topW = width * 0.02;
            double botW = width * 0.10;
            ray.moveTo(bx - topW, 0);
            ray.lineTo(bx + topW, 0);
            ray.lineTo(bx + botW, height);
            ray.lineTo(bx - botW, height);
            ray.closePath();
            g.setPaint(new GradientPaint(0, 0, new Color(180, 220, 255, 32),
                    0, height, new Color(180, 220, 255, 0)));
            g.fill(ray);
        }
        g.setComposite(old);
    }

    // --- projected sprites -------------------------------------------------

    private void drawBubble(Graphics2D g, Bubble b) {
        double s = focal / b.z;
        double sx = cx + (b.x + Math.sin(b.wobble) * b.r * 2) * s;
        double sy = cy + b.y * s;
        double r = Math.max(1, b.r * s);
        int alpha = (int) (140 * fog(b.z));
        g.setColor(new Color(220, 240, 255, alpha));
        g.drawOval((int) (sx - r), (int) (sy - r), (int) (r * 2), (int) (r * 2));
        g.setColor(new Color(255, 255, 255, alpha));
        g.fillOval((int) (sx - r * 0.4), (int) (sy - r * 0.5),
                (int) Math.max(1, r * 0.5), (int) Math.max(1, r * 0.5));
    }

    private void drawWeed(Graphics2D g, Weed w) {
        double s = focal / w.z;
        double baseX = cx + w.x * s;
        double baseY = cy + FLOOR_Y * s;
        float alpha = fog(w.z);
        g.setColor(blendFog(new Color(30, 130, 75), w.z, 210 * alpha));
        g.setStroke(new BasicStroke((float) Math.max(2, 0.06 * s),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D path = new Path2D.Double();
        path.moveTo(baseX, baseY);
        for (int seg = 1; seg <= w.segments; seg++) {
            double t = seg / (double) w.segments;
            double sway = Math.sin(w.phase + t * 3) * w.sway * t;
            double wx = w.x + sway;
            double wy = FLOOR_Y - t * w.height;
            path.lineTo(cx + wx * s, cy + wy * s);
        }
        g.draw(path);
    }

    private void drawFish(Graphics2D g, Fish f) {
        double s = focal / f.z;
        double sx = cx + f.x * s;
        double sy = cy + f.y * s;
        double bodyLen = f.size * 2.0 * s;
        double bodyH = f.size * 1.1 * s;
        if (bodyLen < 2) {
            return;
        }
        double dir = f.dir;
        float alpha = fog(f.z);

        Color body = blendFogColor(f.color, f.z);
        Color dark = shade(body, 0.62);
        Color light = shade(body, 1.35);

        // Tail — behind the body, wagging, foreshortens with wag angle.
        double wag = Math.sin(f.wagPhase);
        double tailBaseX = sx - dir * bodyLen * 0.42;
        Path2D tail = new Path2D.Double();
        tail.moveTo(tailBaseX, sy);
        tail.lineTo(tailBaseX - dir * bodyLen * 0.32, sy - bodyH * 0.55 + wag * bodyH * 0.35);
        tail.lineTo(tailBaseX - dir * bodyLen * 0.22, sy);
        tail.lineTo(tailBaseX - dir * bodyLen * 0.32, sy + bodyH * 0.55 + wag * bodyH * 0.35);
        tail.closePath();
        g.setColor(withAlpha(dark, alpha));
        g.fill(tail);

        // Body with a top-lit vertical gradient for roundness (fake 3D shading).
        java.awt.Shape bodyShape = new Ellipse2D.Double(
                sx - bodyLen / 2, sy - bodyH / 2, bodyLen, bodyH);
        g.setPaint(new GradientPaint(
                0, (float) (sy - bodyH / 2), withAlpha(light, alpha),
                0, (float) (sy + bodyH / 2), withAlpha(dark, alpha)));
        g.fill(bodyShape);

        // Dorsal fin.
        Path2D fin = new Path2D.Double();
        fin.moveTo(sx - dir * bodyLen * 0.05, sy - bodyH * 0.45);
        fin.lineTo(sx - dir * bodyLen * 0.28, sy - bodyH * 0.95);
        fin.lineTo(sx + dir * bodyLen * 0.12, sy - bodyH * 0.4);
        fin.closePath();
        g.setColor(withAlpha(dark, alpha));
        g.fill(fin);

        // Pectoral fin catching the light.
        Path2D pec = new Path2D.Double();
        pec.moveTo(sx + dir * bodyLen * 0.08, sy + bodyH * 0.05);
        pec.lineTo(sx - dir * bodyLen * 0.05, sy + bodyH * 0.5);
        pec.lineTo(sx + dir * bodyLen * 0.2, sy + bodyH * 0.15);
        pec.closePath();
        g.setColor(withAlpha(light, alpha * 0.9f));
        g.fill(pec);

        // Eye with a specular highlight.
        double eyeX = sx + dir * bodyLen * 0.3;
        double eyeY = sy - bodyH * 0.14;
        double eyeR = Math.max(1.5, bodyH * 0.14);
        g.setColor(withAlpha(Color.WHITE, alpha));
        g.fill(new Ellipse2D.Double(eyeX - eyeR, eyeY - eyeR, eyeR * 2, eyeR * 2));
        g.setColor(withAlpha(Color.BLACK, alpha));
        g.fill(new Ellipse2D.Double(eyeX - eyeR * 0.45, eyeY - eyeR * 0.45,
                eyeR * 0.9, eyeR * 0.9));
        g.setColor(withAlpha(Color.WHITE, alpha));
        g.fill(new Ellipse2D.Double(eyeX + eyeR * 0.05, eyeY - eyeR * 0.5,
                Math.max(1, eyeR * 0.4), Math.max(1, eyeR * 0.4)));
    }

    // --- depth helpers -----------------------------------------------------

    /** 1.0 near, approaching ~0.35 far — used for alpha/contrast. */
    private float fog(double z) {
        double t = (z - NEAR) / (FAR - NEAR);
        return (float) clamp(1.0 - t * 0.65, 0.0, 1.0);
    }

    private Color blendFogColor(Color c, double z) {
        double t = clamp((z - NEAR) / (FAR - NEAR), 0, 1) * 0.7;
        return new Color(
                (int) (c.getRed() + (FOG.getRed() - c.getRed()) * t),
                (int) (c.getGreen() + (FOG.getGreen() - c.getGreen()) * t),
                (int) (c.getBlue() + (FOG.getBlue() - c.getBlue()) * t));
    }

    private Color blendFog(Color c, double z, double alpha) {
        Color b = blendFogColor(c, z);
        return new Color(b.getRed(), b.getGreen(), b.getBlue(),
                (int) clamp(alpha, 0, 255));
    }

    private static Color shade(Color c, double f) {
        return new Color(
                (int) clamp(c.getRed() * f, 0, 255),
                (int) clamp(c.getGreen() * f, 0, 255),
                (int) clamp(c.getBlue() * f, 0, 255));
    }

    private static Color withAlpha(Color c, float alpha) {
        int a = (int) clamp(255 * alpha, 0, 255);
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
