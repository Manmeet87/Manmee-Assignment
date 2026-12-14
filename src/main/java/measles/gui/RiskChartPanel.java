package measles.gui;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import measles.engine.ExperimentResult;
import measles.engine.Summary;

/** Bar chart: proportion of runs that became outbreaks, per board, with 95% intervals. */
final class RiskChartPanel extends ChartPanel {

    private static final long serialVersionUID = 1L;
    private List<ExperimentResult> results = new ArrayList<>();

    void setResults(List<ExperimentResult> results) {
        this.results = new ArrayList<>(results);
        repaint();
    }

    @Override
    protected String title() {
        return "Outbreak risk by health board (proportion of runs with attack rate >= 5%)";
    }

    @Override
    protected String yLabel() {
        return "P(outbreak)";
    }

    @Override
    protected String xLabel() {
        return "Health board (bars: proportion of runs; whiskers: Wilson 95% interval)";
    }

    @Override
    protected boolean hasData() {
        return !results.isEmpty();
    }

    @Override
    protected double dataMax() {
        return 1.0;
    }

    @Override
    protected void drawData(Graphics2D g, double yMax) {
        int n = results.size();
        double slot = plotWidth() / (double) n;
        int barW = (int) Math.min(70, slot * 0.6);
        g.setFont(getFont().deriveFont(10.5f));
        for (int i = 0; i < n; i++) {
            ExperimentResult e = results.get(i);
            Summary s = e.summary();
            int cx = LEFT + (int) (slot * i + slot / 2);
            int y = yToPixel(s.outbreakProportion(), yMax);
            int base = yToPixel(0, yMax);
            g.setColor(SERIES_1);
            g.fillRect(cx - barW / 2, y, barW, base - y);
            double[] ci = s.outbreakInterval();
            g.setColor(INK);
            int lo = yToPixel(ci[0], yMax);
            int hi = yToPixel(ci[1], yMax);
            g.drawLine(cx, lo, cx, hi);
            g.drawLine(cx - 5, lo, cx + 5, lo);
            g.drawLine(cx - 5, hi, cx + 5, hi);
            String v = String.format("%.2f", s.outbreakProportion());
            g.drawString(v, cx - g.getFontMetrics().stringWidth(v) / 2, hi - 4);
            String name = e.board().name().replace(" UHB", "").replace(" Teaching", "");
            String[] words = name.split(" ");
            String l1 = words.length > 2 ? words[0] + " " + words[1] : words[0];
            String l2 = words.length > 2 ? String.join(" ", java.util.Arrays.copyOfRange(words, 2, words.length))
                    : (words.length == 2 ? words[1] : "");
            g.drawString(l1, cx - g.getFontMetrics().stringWidth(l1) / 2, base + 16);
            g.drawString(l2, cx - g.getFontMetrics().stringWidth(l2) / 2, base + 30);
        }
    }
}
