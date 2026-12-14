package measles.gui;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import measles.engine.ExperimentResult;
import measles.engine.RunResult;

/** Line chart: true and detected new cases per day for a typical run of one board. */
final class CurveChartPanel extends ChartPanel {

    private static final long serialVersionUID = 1L;
    private ExperimentResult result;
    private RunResult run;

    void setResult(ExperimentResult result) {
        this.result = result;
        this.run = result == null ? null : result.representativeRun();
        repaint();
    }

    @Override
    protected String title() {
        if (run == null) {
            return "Epidemic curve";
        }
        return String.format("Epidemic curve: %s, run %d (%,d cases, %,d detected)",
                result.board().name(), run.runIndex(), run.totalCases(), run.totalDetected());
    }

    @Override
    protected String yLabel() {
        return "New cases per day";
    }

    @Override
    protected String xLabel() {
        return "Day since the seed case was exposed";
    }

    @Override
    protected boolean hasData() {
        return run != null;
    }

    @Override
    protected double dataMax() {
        return Math.max(1, run.peakDailyCases());
    }

    @Override
    protected void drawData(Graphics2D g, double yMax) {
        int[] all = run.newCasesPerDay();
        int[] det = run.detectedPerDay();
        int days = Math.max(30, Math.min(all.length - 1, run.duration() + 20));
        drawSeries(g, all, days, yMax, SERIES_1);
        drawSeries(g, det, days, yMax, SERIES_2);
        g.setColor(INK);
        g.setFont(getFont().deriveFont(10.5f));
        int base = yToPixel(0, yMax);
        int step = days > 200 ? 50 : (days > 80 ? 20 : 10);
        for (int d = 0; d <= days; d += step) {
            int x = LEFT + (int) Math.round(plotWidth() * d / (double) days);
            g.drawLine(x, base, x, base + 4);
            String s = Integer.toString(d);
            g.drawString(s, x - g.getFontMetrics().stringWidth(s) / 2, base + 17);
        }
        legend(g, LEFT + plotWidth() - 210, TOP + 12, SERIES_1, "true new cases (exposures)");
        legend(g, LEFT + plotWidth() - 210, TOP + 28, SERIES_2, "detected cases (rash, 60%)");
        if (run.hitCap()) {
            g.setColor(INK);
            g.drawString("run reached the 365-day cap", LEFT + 10, TOP + 14);
        }
    }

    private void drawSeries(Graphics2D g, int[] ys, int days, double yMax, java.awt.Color c) {
        Path2D path = new Path2D.Double();
        for (int d = 0; d <= days && d < ys.length; d++) {
            double x = LEFT + plotWidth() * d / (double) days;
            double y = yToPixel(ys[d], yMax);
            if (d == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        g.setColor(c);
        g.setStroke(new BasicStroke(1.6f));
        g.draw(path);
        g.setStroke(new BasicStroke(1f));
    }
}
