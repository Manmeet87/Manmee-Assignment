package measles.gui;

import java.awt.Graphics2D;
import java.util.Map;
import measles.engine.ExperimentResult;
import measles.model.AgeBand;

/** Bar chart: share of all cases in each age band for one board, pooled over runs. */
final class AgeChartPanel extends ChartPanel {

    private static final long serialVersionUID = 1L;
    private ExperimentResult result;

    void setResult(ExperimentResult result) {
        this.result = result;
        repaint();
    }

    @Override
    protected String title() {
        return result == null ? "Age distribution of cases"
                : "Age distribution of cases: " + result.board().name() + " (pooled over all runs)";
    }

    @Override
    protected String yLabel() {
        return "Share of cases";
    }

    @Override
    protected String xLabel() {
        return "Age band";
    }

    @Override
    protected boolean hasData() {
        return result != null;
    }

    @Override
    protected double dataMax() {
        double m = 0;
        for (double v : result.summary().ageShare().values()) {
            m = Math.max(m, v);
        }
        return Math.max(m, 0.01);
    }

    @Override
    protected String formatY(double v) {
        return String.format("%.0f%%", 100 * v);
    }

    @Override
    protected void drawData(Graphics2D g, double yMax) {
        Map<AgeBand, Double> share = result.summary().ageShare();
        int n = AgeBand.values().length;
        double slot = plotWidth() / (double) n;
        int barW = (int) (slot * 0.6);
        int base = yToPixel(0, yMax);
        g.setFont(getFont().deriveFont(10.5f));
        for (AgeBand b : AgeBand.values()) {
            int cx = LEFT + (int) (slot * b.ordinal() + slot / 2);
            int y = yToPixel(share.get(b), yMax);
            g.setColor(SERIES_3);
            g.fillRect(cx - barW / 2, y, barW, base - y);
            g.setColor(INK);
            String v = String.format("%.1f%%", 100 * share.get(b));
            g.drawString(v, cx - g.getFontMetrics().stringWidth(v) / 2, y - 4);
            g.drawString(b.label(), cx - g.getFontMetrics().stringWidth(b.label()) / 2, base + 16);
        }
    }
}
