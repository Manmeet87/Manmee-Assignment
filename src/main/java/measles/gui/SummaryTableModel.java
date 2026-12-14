package measles.gui;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import measles.engine.ExperimentResult;
import measles.engine.Summary;

/** Adapter from experiment results to a Swing table (one row per board). */
final class SummaryTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNS = {
        "Health board", "S(0)", "P(outbreak)", "95% CI", "Mean cases", "Median", "SD", "Min", "Max",
        "Median peak day", "Mean peak/day", "Cap", "Mean detected"
    };

    private List<ExperimentResult> rows = new ArrayList<>();

    void setResults(List<ExperimentResult> results) {
        rows = new ArrayList<>(results);
        fireTableDataChanged();
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int c) {
        return COLUMNS[c];
    }

    @Override
    public Object getValueAt(int r, int c) {
        ExperimentResult e = rows.get(r);
        Summary s = e.summary();
        switch (c) {
            case 0: return e.board().name();
            case 1: return String.format("%,.0f", s.meanSusceptibleAtStart());
            case 2: return String.format("%.3f", s.outbreakProportion());
            case 3:
                double[] ci = s.outbreakInterval();
                return String.format("%.3f-%.3f", ci[0], ci[1]);
            case 4: return String.format("%,.1f", s.meanCases());
            case 5: return String.format("%,.1f", s.medianCases());
            case 6: return String.format("%,.1f", s.sdCases());
            case 7: return String.format("%,.0f", s.minCases());
            case 8: return String.format("%,.0f", s.maxCases());
            case 9: return String.format("%.1f", s.medianPeakDay());
            case 10: return String.format("%.1f", s.meanPeakDailyCases());
            case 11: return String.format("%.2f", s.capProportion());
            case 12: return String.format("%,.1f", s.meanDetected());
            default: return "";
        }
    }
}
