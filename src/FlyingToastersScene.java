import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The flagship After Dark module: chrome toasters with flapping wings gliding
 * across a black sky from the upper-right to the lower-left, interspersed with
 * tumbling slices of toast. Everything is drawn procedurally.
 */
public final class FlyingToastersScene implements Scene {

    private final Random rng = new Random();
    private final List<Sprite> sprites = new ArrayList<>();

    private int width;
    private int height;
    private int unit;        // base sprite size, scaled to the screen

    private static final double DIR_X = -1.0;
    private static final double DIR_Y = 0.42;   // drift downward as they fly left

    private static final class Sprite {
        double x, y;
        double scale;
        double speed;       // pixels/sec along the flight vector
        double flapPhase;   // radians
        double flapRate;    // radians/sec
        boolean toast;      // true = slice of toast, false = toaster
        double spin;        // toast tumble angle
        double spinRate;
    }

    @Override
    public String name() {
        return "Flying Toasters";
    }

    @Override
    public void init(int width, int height) {
        this.width = width;
        this.height = height;
        this.unit = Math.max(48, height / 10);
        sprites.clear();
        // Seed the sky with sprites already in flight.
        int count = Math.max(8, (width * height) / 90000);
        for (int i = 0; i < count; i++) {
            Sprite s = spawn();
            // Scatter across the whole screen for the initial frame.
            s.x = rng.nextDouble() * (width + unit) - unit / 2.0;
            s.y = rng.nextDouble() * (height + unit) - unit / 2.0;
            sprites.add(s);
        }
    }

    private Sprite spawn() {
        Sprite s = new Sprite();
        s.scale = 0.55 + rng.nextDouble() * 0.9;
        s.speed = (90 + rng.nextDouble() * 130) * s.scale;
        s.flapPhase = rng.nextDouble() * Math.PI * 2;
        s.flapRate = 7 + rng.nextDouble() * 4;
        s.toast = rng.nextInt(4) == 0;   // roughly one in four is toast
        s.spin = rng.nextDouble() * Math.PI * 2;
        s.spinRate = (rng.nextDouble() - 0.5) * 2.5;
        // Enter from the top or the right edge, moving down-and-left.
        if (rng.nextBoolean()) {
            s.x = rng.nextDouble() * (width + unit);
            s.y = -unit;
        } else {
            s.x = width + unit;
            s.y = rng.nextDouble() * height - unit;
        }
        return s;
    }

    @Override
    public void update(double dt) {
        double len = Math.hypot(DIR_X, DIR_Y);
        double nx = DIR_X / len;
        double ny = DIR_Y / len;
        for (Sprite s : sprites) {
            s.x += nx * s.speed * dt;
            s.y += ny * s.speed * dt;
            s.flapPhase += s.flapRate * dt;
            s.spin += s.spinRate * dt;
            double size = unit * s.scale;
            if (s.x < -size * 1.5 || s.y > height + size * 1.5) {
                respawn(s);
            }
        }
    }

    private void respawn(Sprite fresh) {
        Sprite s = spawn();
        fresh.x = s.x;
        fresh.y = s.y;
        fresh.scale = s.scale;
        fresh.speed = s.speed;
        fresh.flapPhase = s.flapPhase;
        fresh.flapRate = s.flapRate;
        fresh.toast = s.toast;
        fresh.spin = s.spin;
        fresh.spinRate = s.spinRate;
    }

    @Override
    public void render(Graphics2D g, int width, int height) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        for (Sprite s : sprites) {
            double size = unit * s.scale;
            if (s.toast) {
                drawToast(g, s.x, s.y, size, s.spin);
            } else {
                drawToaster(g, s.x, s.y, size, s.flapPhase);
            }
        }
    }

    private void drawToaster(Graphics2D g, double x, double y, double size, double flap) {
        double bodyW = size;
        double bodyH = size * 0.72;
        double bx = x;
        double by = y;

        // Body — chrome gradient faked with a few stacked fills.
        RoundRectangle2D body = new RoundRectangle2D.Double(
                bx, by, bodyW, bodyH, bodyH * 0.35, bodyH * 0.35);
        g.setColor(new Color(120, 130, 145));
        g.fill(body);
        RoundRectangle2D bodyTop = new RoundRectangle2D.Double(
                bx, by, bodyW, bodyH * 0.5, bodyH * 0.35, bodyH * 0.35);
        g.setColor(new Color(196, 205, 218));
        g.fill(bodyTop);
        // Highlight streak.
        g.setColor(new Color(235, 240, 248));
        g.fill(new RoundRectangle2D.Double(
                bx + bodyW * 0.1, by + bodyH * 0.12, bodyW * 0.28, bodyH * 0.14,
                bodyH * 0.1, bodyH * 0.1));

        // Slot on the top.
        g.setColor(new Color(40, 44, 52));
        g.fill(new RoundRectangle2D.Double(
                bx + bodyW * 0.2, by + bodyH * 0.16, bodyW * 0.6, bodyH * 0.12,
                bodyH * 0.08, bodyH * 0.08));

        // A slice of toast poking out of the slot.
        double tW = bodyW * 0.42;
        double tH = bodyH * 0.3;
        drawToast(g, bx + bodyW * 0.29, by - tH * 0.7, Math.min(tW, tH) * 2.0, 0);

        g.setColor(new Color(60, 66, 76));
        g.setStroke(new BasicStroke((float) Math.max(1, size * 0.02)));
        g.draw(body);

        // Wings — flap between raised and lowered.
        double flapAmt = Math.sin(flap);
        drawWing(g, bx, by + bodyH * 0.42, size, flapAmt, true);
        drawWing(g, bx + bodyW, by + bodyH * 0.42, size, flapAmt, false);
    }

    private void drawWing(Graphics2D g, double hingeX, double hingeY,
                          double size, double flapAmt, boolean left) {
        double span = size * 0.5;
        double rise = size * 0.32 * flapAmt;
        int dir = left ? -1 : 1;

        Path2D wing = new Path2D.Double();
        wing.moveTo(hingeX, hingeY);
        wing.lineTo(hingeX + dir * span, hingeY - rise - size * 0.12);
        wing.lineTo(hingeX + dir * span * 0.9, hingeY - rise + size * 0.06);
        wing.lineTo(hingeX + dir * span * 0.55, hingeY + size * 0.05);
        wing.closePath();

        g.setColor(new Color(245, 248, 252));
        g.fill(wing);
        g.setColor(new Color(120, 128, 140));
        g.setStroke(new BasicStroke((float) Math.max(1, size * 0.018)));
        g.draw(wing);
        // Feather lines.
        g.drawLine((int) hingeX, (int) hingeY,
                (int) (hingeX + dir * span * 0.7), (int) (hingeY - rise - size * 0.02));
    }

    private void drawToast(Graphics2D g, double x, double y, double size, double spin) {
        Graphics2D gg = (Graphics2D) g.create();
        double w = size * 0.8;
        double h = size * 0.7;
        gg.translate(x + w / 2, y + h / 2);
        gg.rotate(spin);
        gg.translate(-w / 2, -h / 2);

        // Crust.
        RoundRectangle2D bread = new RoundRectangle2D.Double(0, h * 0.18, w, h * 0.82,
                w * 0.28, w * 0.28);
        gg.setColor(new Color(206, 152, 74));
        gg.fill(bread);
        // Rounded top for the classic bread silhouette.
        gg.fillArc(0, (int) (-h * 0.15), (int) w, (int) (h * 0.9), 0, 180);
        // Lighter inner crumb.
        gg.setColor(new Color(240, 205, 140));
        gg.fill(new RoundRectangle2D.Double(w * 0.12, h * 0.28, w * 0.76, h * 0.62,
                w * 0.18, w * 0.18));
        gg.fillArc((int) (w * 0.1), (int) (-h * 0.02), (int) (w * 0.8), (int) (h * 0.7), 0, 180);
        gg.dispose();
    }
}
