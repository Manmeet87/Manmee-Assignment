package measles.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/**
 * Template Method: draws the frame, title, axes and grid of a chart, and
 * leaves the data marks to subclasses. Plain Java2D, no chart library.
 */
abstract class ChartPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    protected static final Color INK = new Color(0x33, 0x33, 0x33);
    protected static final Color GRID = new Color(0xE3, 0xE3, 0xE3);
    protected static final Color SERIES_1 = new Color(0x1F, 0x5F, 0xAE);
    protected static final Color SERIES_2 = new Color(0xE0, 0x7B, 0x1F);
    protected static final Color SERIES_3 = new Color(0x2E, 0x8B, 0x57);

    protected static final int LEFT = 70;
    protected static final int RIGHT = 25;
    protected static final int TOP = 45;
    protected static final int BOTTOM = 70;

    ChartPanel() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(760, 460));
    }

    /** Template method: the fixed drawing steps. */
    @Override
    protected final void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            drawTitle(g2);
            if (!hasData()) {
                drawCentred(g2, "Set the parameters and press Run.");
                return;
            }
            double yMax = niceMax(dataMax());
            drawYAxis(g2, yMax);
            drawData(g2, yMax);
            drawXAxisLabel(g2);
        } finally {
            g2.dispose();
        }
    }

    /** @return the chart title */
    protected abstract String title();

    protected abstract String yLabel();

    protected abstract String xLabel();

    protected abstract boolean hasData();

    /** @return the largest y value to show */
    protected abstract double dataMax();

    /** Draws the data marks inside the plot area. */
    protected abstract void drawData(Graphics2D g, double yMax);

    /** Hook: format a y tick label. */
    protected String formatY(double v) {
        return v >= 1000 ? String.format("%,.0f", v) : (v == Math.rint(v) ? String.format("%.0f", v) : String.format("%.2f", v));
    }

    protected int plotWidth() {
        return getWidth() - LEFT - RIGHT;
    }

    protected int plotHeight() {
        return getHeight() - TOP - BOTTOM;
    }

    protected int yToPixel(double v, double yMax) {
        return TOP + plotHeight() - (int) Math.round(plotHeight() * v / yMax);
    }

    private void drawTitle(Graphics2D g) {
        g.setColor(INK);
        g.setFont(getFont().deriveFont(Font.BOLD, 15f));
        g.drawString(title(), LEFT, 26);
    }

    private void drawYAxis(Graphics2D g, double yMax) {
        g.setFont(getFont().deriveFont(11f));
        FontMetrics fm = g.getFontMetrics();
        for (int i = 0; i <= 5; i++) {
            double v = yMax * i / 5;
            int y = yToPixel(v, yMax);
            g.setColor(GRID);
            g.drawLine(LEFT, y, LEFT + plotWidth(), y);
            g.setColor(INK);
            String s = formatY(v);
            g.drawString(s, LEFT - 8 - fm.stringWidth(s), y + 4);
        }
        g.setColor(INK);
        g.setStroke(new BasicStroke(1f));
        g.drawLine(LEFT, TOP + plotHeight(), LEFT + plotWidth(), TOP + plotHeight());
        Graphics2D r = (Graphics2D) g.create();
        r.rotate(-Math.PI / 2);
        r.drawString(yLabel(), -(TOP + plotHeight() / 2 + fm.stringWidth(yLabel()) / 2), 16);
        r.dispose();
    }

    private void drawXAxisLabel(Graphics2D g) {
        g.setColor(INK);
        g.setFont(getFont().deriveFont(11f));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(xLabel(), LEFT + plotWidth() / 2 - fm.stringWidth(xLabel()) / 2, getHeight() - 12);
    }

    protected void drawCentred(Graphics2D g, String text) {
        g.setColor(Color.GRAY);
        g.setFont(getFont().deriveFont(13f));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, getWidth() / 2 - fm.stringWidth(text) / 2, getHeight() / 2);
    }

    /** Draws a legend entry at (x, y). */
    protected void legend(Graphics2D g, int x, int y, Color c, String label) {
        g.setColor(c);
        g.fillRect(x, y - 9, 14, 10);
        g.setColor(INK);
        g.setFont(getFont().deriveFont(11f));
        g.drawString(label, x + 20, y);
    }

    /** Rounds a maximum up to 1, 2 or 5 times a power of ten. */
    static double niceMax(double max) {
        if (max <= 0) {
            return 1;
        }
        double exp = Math.pow(10, Math.floor(Math.log10(max)));
        for (double m : new double[] {1, 2, 2.5, 5, 10}) {
            if (m * exp >= max) {
                return m * exp;
            }
        }
        return 10 * exp;
    }
}
