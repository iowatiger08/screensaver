import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;

/**
 * After Dark's "Mowin' Man": a little mower serpentines across a field of shaggy
 * tall grass, leaving neat striped lawn behind. When the whole field is cut it
 * grows back and the mowing begins again.
 */
public final class MowinManScene implements Scene {

    private final Random rng = new Random();

    private int width;
    private int height;

    private int rows;            // horizontal mowing stripes
    private double stripeH;
    private int currentRow;
    private double mowerX;
    private int dir;             // +1 mowing rightward, -1 leftward
    private double speed;

    // Tall-grass texture: a random light-green blade offset per column.
    private int[] bladeShade;
    private int bladeStep = 4;

    @Override
    public String name() {
        return "Mowin' Man";
    }

    @Override
    public void init(int width, int height) {
        this.width = width;
        this.height = height;
        rows = Math.max(10, height / 46);
        stripeH = height / (double) rows;
        speed = Math.max(220, width * 0.28);
        reset();
    }

    private void reset() {
        currentRow = 0;
        dir = 1;
        mowerX = 0;
        int cols = width / bladeStep + 2;
        bladeShade = new int[cols];
        for (int i = 0; i < cols; i++) {
            bladeShade[i] = rng.nextInt(40);
        }
    }

    @Override
    public void update(double dt) {
        if (currentRow >= rows) {
            // Field fully mown — let it sit a beat, then regrow.
            mowerX += speed * dt;
            if (mowerX > width * 1.4) {
                reset();
            }
            return;
        }
        mowerX += dir * speed * dt;
        if (dir > 0 && mowerX >= width) {
            mowerX = width;
            currentRow++;
            dir = -1;
        } else if (dir < 0 && mowerX <= 0) {
            mowerX = 0;
            currentRow++;
            dir = 1;
        }
    }

    @Override
    public void render(Graphics2D g, int width, int height) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        for (int r = 0; r < rows; r++) {
            double y0 = r * stripeH;
            if (r < currentRow) {
                drawMownStripe(g, r, y0, 0, width);
            } else if (r == currentRow && currentRow < rows) {
                // Partially mown: split at the mower's current position.
                if (dir > 0) {
                    drawMownStripe(g, r, y0, 0, (int) mowerX);
                    drawTallStripe(g, y0, (int) mowerX, width);
                } else {
                    drawMownStripe(g, r, y0, (int) mowerX, width);
                    drawTallStripe(g, y0, 0, (int) mowerX);
                }
            } else {
                drawTallStripe(g, y0, 0, width);
            }
        }

        if (currentRow < rows) {
            double my = currentRow * stripeH + stripeH / 2;
            drawMower(g, mowerX, my, dir);
        }
    }

    private void drawMownStripe(Graphics2D g, int r, double y0, int x0, int x1) {
        // Alternating light/dark lawn bands — the classic mower stripe.
        Color base = (r % 2 == 0) ? new Color(70, 165, 70) : new Color(55, 140, 55);
        g.setColor(base);
        g.fillRect(x0, (int) y0, x1 - x0, (int) Math.ceil(stripeH) + 1);
        // A subtle cut line at the top of the stripe.
        g.setColor(new Color(255, 255, 255, 20));
        g.fillRect(x0, (int) y0, x1 - x0, 2);
    }

    private void drawTallStripe(Graphics2D g, double y0, int x0, int x1) {
        g.setColor(new Color(38, 105, 40));
        g.fillRect(x0, (int) y0, x1 - x0, (int) Math.ceil(stripeH) + 1);
        // Shaggy blades poking up.
        g.setStroke(new BasicStroke(2f));
        int start = (x0 / bladeStep);
        int end = (x1 / bladeStep);
        for (int i = start; i < end && i < bladeShade.length; i++) {
            int x = i * bladeStep;
            int shade = bladeShade[i];
            g.setColor(new Color(60 + shade, 150 + shade, 55 + shade / 2));
            int bh = (int) (stripeH * 0.55) + (shade % 6);
            int lean = (i % 3) - 1;
            g.drawLine(x, (int) (y0 + stripeH), x + lean * 3, (int) (y0 + stripeH) - bh);
        }
    }

    private void drawMower(Graphics2D g, double x, double y, int dir) {
        double w = Math.max(46, width * 0.045);
        double h = w * 0.7;
        double bx = x - w / 2;
        double by = y - h / 2;

        // Grass-catcher / deck.
        g.setColor(new Color(200, 40, 40));
        g.fill(new RoundRectangle2D.Double(bx, by + h * 0.35, w, h * 0.5,
                h * 0.2, h * 0.2));
        // Engine block.
        g.setColor(new Color(70, 70, 78));
        g.fill(new RoundRectangle2D.Double(bx + w * 0.25, by + h * 0.05, w * 0.5, h * 0.5,
                h * 0.2, h * 0.2));
        // Wheels.
        g.setColor(Color.BLACK);
        double wr = h * 0.28;
        g.fillOval((int) (bx - wr * 0.2), (int) (by + h * 0.6), (int) (wr * 2), (int) (wr * 2));
        g.fillOval((int) (bx + w - wr * 1.8), (int) (by + h * 0.6), (int) (wr * 2), (int) (wr * 2));

        // Handle, angled back the way the mower came from.
        g.setStroke(new BasicStroke((float) Math.max(3, w * 0.05)));
        g.setColor(new Color(30, 30, 34));
        double hx = x - dir * w * 0.9;
        double hy = by - h * 0.7;
        g.drawLine((int) (bx + w * 0.5), (int) (by + h * 0.2), (int) hx, (int) hy);

        // Little mower man behind the handle.
        double px = hx - dir * 4;
        g.setColor(new Color(240, 200, 160));
        g.fillOval((int) (px - 6), (int) (hy - 18), 12, 12);   // head
        g.setColor(new Color(60, 110, 200));
        g.fillRect((int) (px - 6), (int) (hy - 6), 12, 20);    // torso

        // A little puff of cut clippings on the mowing side.
        g.setColor(new Color(120, 200, 90, 160));
        for (int i = 0; i < 6; i++) {
            int px2 = (int) (x + dir * (w * 0.5 + i * 3));
            int py2 = (int) (by + h * 0.5 + ((i * 37) % 20) - 10);
            g.fillOval(px2, py2, 4, 4);
        }
    }
}
