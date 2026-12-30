import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Random;

/**
 * The Matrix "digital rain" crawl: columns of glowing glyphs falling down the
 * screen, each led by a bright white head that fades to dark green.
 */
public final class MatrixScene implements Scene {

    private static final char[] GLYPHS = buildGlyphs();

    private final Random rng = new Random();

    private Font font;
    private int cellW;
    private int cellH;
    private int cols;
    private int rows;

    // Per-column state.
    private double[] head;      // head position in rows (can be negative/off-screen)
    private double[] speed;     // rows per second
    private int[] trailLen;     // length of the lit trail behind the head
    private char[][] grid;      // the glyph currently shown in each cell
    private double[] mutateAcc; // accumulator that drives random glyph churn

    @Override
    public String name() {
        return "The Matrix";
    }

    @Override
    public void init(int width, int height) {
        int fontSize = Math.max(14, height / 45);
        font = new Font(Font.MONOSPACED, Font.BOLD, fontSize);
        cellW = Math.max(10, (int) Math.round(fontSize * 0.62));
        cellH = fontSize;

        cols = Math.max(1, width / cellW);
        rows = Math.max(1, height / cellH) + 1;

        head = new double[cols];
        speed = new double[cols];
        trailLen = new int[cols];
        mutateAcc = new double[cols];
        grid = new char[cols][rows];

        for (int c = 0; c < cols; c++) {
            resetColumn(c, true);
            for (int r = 0; r < rows; r++) {
                grid[c][r] = randomGlyph();
            }
        }
    }

    private void resetColumn(int c, boolean stagger) {
        head[c] = stagger ? -rng.nextInt(rows * 2) : -rng.nextInt(6);
        speed[c] = 8 + rng.nextDouble() * 22;       // rows/sec
        trailLen[c] = 6 + rng.nextInt(Math.max(1, rows / 2));
    }

    @Override
    public void update(double dt) {
        for (int c = 0; c < cols; c++) {
            head[c] += speed[c] * dt;
            if (head[c] - trailLen[c] > rows) {
                resetColumn(c, false);
            }
            // Occasionally flip a random glyph in this column for the shimmer.
            mutateAcc[c] += dt * (4 + rng.nextInt(8));
            while (mutateAcc[c] >= 1) {
                mutateAcc[c] -= 1;
                grid[c][rng.nextInt(rows)] = randomGlyph();
            }
        }
    }

    @Override
    public void render(Graphics2D g, int width, int height) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g.setFont(font);
        int ascent = cellH - Math.max(2, cellH / 6);

        for (int c = 0; c < cols; c++) {
            int x = c * cellW;
            int headRow = (int) Math.floor(head[c]);
            for (int t = 0; t < trailLen[c]; t++) {
                int r = headRow - t;
                if (r < 0 || r >= rows) {
                    continue;
                }
                int y = r * cellH + ascent;
                char ch = grid[c][r];
                if (t == 0) {
                    g.setColor(new Color(215, 255, 215));   // bright head
                } else {
                    float f = 1f - (t / (float) trailLen[c]);
                    int green = (int) (90 + 165 * f);
                    int side = (int) (30 * f);
                    g.setColor(new Color(side, green, side));
                }
                g.drawString(String.valueOf(ch), x, y);
            }
        }
    }

    private char randomGlyph() {
        return GLYPHS[rng.nextInt(GLYPHS.length)];
    }

    private static char[] buildGlyphs() {
        StringBuilder sb = new StringBuilder();
        // Half-width katakana — the signature Matrix glyphs.
        for (char c = 0xFF66; c <= 0xFF9D; c++) {
            sb.append(c);
        }
        sb.append("0123456789");
        sb.append("ABCDEFGHIJKLMNOPQRSTUVWXYZ:.=*+-<>|");
        return sb.toString().toCharArray();
    }
}
