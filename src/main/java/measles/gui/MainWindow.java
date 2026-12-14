package measles.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import measles.data.DataFileException;
import measles.data.DataPack;
import measles.data.DataPackLoader;
import measles.engine.ExperimentResult;
import measles.engine.InvalidConfigurationException;
import measles.engine.ReproductionCheck;
import measles.engine.ScenarioConfig;
import measles.model.EffectivenessSet;

/**
 * The optional graphical interface. It builds a {@link ScenarioConfig} from
 * its controls, hands it to a {@link SimulationWorker}, and shows the results
 * in four views. It uses exactly the same model classes as the command line,
 * which is the evidence for the separation of presentation and model.
 */
public final class MainWindow extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final String ALL = "All seven boards";

    private DataPack data;

    private final JComboBox<String> boardBox = new JComboBox<>();
    private final JSpinner runsSpinner = new JSpinner(new SpinnerNumberModel(100, 1, 100000, 10));
    private final JTextField seedField = new JTextField("2026", 8);
    private final JSpinner pSpinner = new JSpinner(new SpinnerNumberModel(0.15, 0.0, 1.0, 0.005));
    private final JRadioButton setA = new JRadioButton("A (Perry)", true);
    private final JRadioButton setB = new JRadioButton("B (Uzicanin)");
    private final JCheckBox isolation = new JCheckBox("Case isolation (no contacts after rash)");
    private final JCheckBox catchUp = new JCheckBox("Catch-up vaccination campaign");
    private final JSpinner coverageSpinner = new JSpinner(new SpinnerNumberModel(0.5, 0.0, 1.0, 0.05));
    private final JCheckBox susceptible = new JCheckBox("Fully susceptible mode (check only)");
    private final JButton runButton = new JButton("Run simulation");
    private final JButton checkButton = new JButton("Check R (Check 1)");
    private final JButton stopButton = new JButton("Stop");
    private final JProgressBar progress = new JProgressBar(0, 100);
    private final JLabel status = new JLabel(" ");
    private final JComboBox<String> viewBoard = new JComboBox<>();

    private final RiskChartPanel riskChart = new RiskChartPanel();
    private final CurveChartPanel curveChart = new CurveChartPanel();
    private final AgeChartPanel ageChart = new AgeChartPanel();
    private final SummaryTableModel tableModel = new SummaryTableModel();
    private final JTabbedPane tabs = new JTabbedPane();

    private List<ExperimentResult> lastResults = new ArrayList<>();
    private SimulationWorker worker;

    public MainWindow(DataPack data) {
        super("Measles outbreak simulator - CMP7001");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        add(buildControls(), BorderLayout.WEST);
        add(buildViews(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
        setData(data);
        pack();
        setMinimumSize(new Dimension(1150, 640));
        setLocationRelativeTo(null);
    }

    private JPanel buildControls() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(8, 8, 8, 0),
                BorderFactory.createTitledBorder("Run parameters")));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 6, 3, 6);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        int row = 0;
        row = addRow(p, c, row, "Health board", boardBox);
        row = addRow(p, c, row, "Runs N", runsSpinner);
        row = addRow(p, c, row, "Base seed", seedField);
        JSpinner.NumberEditor pe = new JSpinner.NumberEditor(pSpinner, "0.000");
        pSpinner.setEditor(pe);
        row = addRow(p, c, row, "Transmission p", pSpinner);
        ButtonGroup g = new ButtonGroup();
        g.add(setA);
        g.add(setB);
        JPanel sets = new JPanel();
        sets.add(setA);
        sets.add(setB);
        row = addRow(p, c, row, "Effectiveness", sets);
        c.gridx = 0;
        c.gridwidth = 2;
        c.gridy = row++;
        p.add(isolation, c);
        c.gridy = row++;
        p.add(catchUp, c);
        c.gridwidth = 1;
        row = addRow(p, c, row, "Catch-up coverage c", coverageSpinner);
        c.gridx = 0;
        c.gridwidth = 2;
        c.gridy = row++;
        p.add(susceptible, c);
        coverageSpinner.setEnabled(false);
        catchUp.addActionListener(e -> coverageSpinner.setEnabled(catchUp.isSelected()));
        c.gridy = row++;
        c.insets = new Insets(14, 6, 3, 6);
        p.add(runButton, c);
        c.insets = new Insets(3, 6, 3, 6);
        c.gridy = row++;
        p.add(checkButton, c);
        c.gridy = row++;
        p.add(stopButton, c);
        c.gridy = row++;
        c.weighty = 1;
        p.add(new JLabel(" "), c);
        stopButton.setEnabled(false);
        runButton.addActionListener(e -> startSimulation());
        checkButton.addActionListener(e -> startCheck());
        stopButton.addActionListener(e -> stop());
        return p;
    }

    private static int addRow(JPanel p, GridBagConstraints c, int row, String label, java.awt.Component comp) {
        c.gridwidth = 1;
        c.gridx = 0;
        c.gridy = row;
        c.weightx = 0;
        p.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        p.add(comp, c);
        return row + 1;
    }

    private JPanel buildViews() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 8));
        JPanel top = new JPanel();
        top.add(new JLabel("Board shown in curve and age views:"));
        top.add(viewBoard);
        viewBoard.addActionListener(e -> showSelectedBoard());
        tabs.addTab("Outbreak risk", riskChart);
        tabs.addTab("Epidemic curve", curveChart);
        tabs.addTab("Age distribution", ageChart);
        JTable table = new JTable(tableModel);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setRowHeight(22);
        tabs.addTab("Summary statistics", new JScrollPane(table));
        p.add(top, BorderLayout.NORTH);
        p.add(tabs, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildStatusBar() {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));
        progress.setStringPainted(true);
        progress.setPreferredSize(new Dimension(260, 20));
        p.add(progress, BorderLayout.EAST);
        p.add(status, BorderLayout.CENTER);
        return p;
    }

    private void setData(DataPack d) {
        this.data = d;
        boardBox.removeAllItems();
        boardBox.addItem(ALL);
        for (String b : d.boardNames()) {
            boardBox.addItem(b);
        }
        status.setText("Loaded " + d.boardNames().size() + " health boards from the data pack.");
    }

    /** Reads the controls into one configuration per selected board. */
    private List<ScenarioConfig> readConfigs() throws InvalidConfigurationException {
        long seed;
        try {
            seed = Long.parseLong(seedField.getText().trim());
        } catch (NumberFormatException e) {
            throw new InvalidConfigurationException("base seed must be a whole number, not '" + seedField.getText() + "'");
        }
        List<String> boards = new ArrayList<>();
        String chosen = (String) boardBox.getSelectedItem();
        if (ALL.equals(chosen)) {
            boards.addAll(data.boardNames());
        } else {
            boards.add(chosen);
        }
        List<ScenarioConfig> out = new ArrayList<>();
        for (String b : boards) {
            out.add(ScenarioConfig.builder()
                    .healthBoard(b)
                    .runs((Integer) runsSpinner.getValue())
                    .baseSeed(seed)
                    .transmissionProbability((Double) pSpinner.getValue())
                    .effectiveness(setB.isSelected() ? EffectivenessSet.B : EffectivenessSet.A)
                    .caseIsolation(isolation.isSelected())
                    .catchUp(catchUp.isSelected())
                    .catchUpCoverage((Double) coverageSpinner.getValue())
                    .fullySusceptible(susceptible.isSelected())
                    .build());
        }
        return out;
    }

    private void startSimulation() {
        List<ScenarioConfig> configs;
        try {
            configs = readConfigs();
        } catch (InvalidConfigurationException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Invalid configuration", JOptionPane.ERROR_MESSAGE);
            return;
        }
        setRunning(true);
        status.setText("Running " + configs.size() + " board(s) x " + configs.get(0).runs() + " runs...");
        int threads = Math.max(1, Runtime.getRuntime().availableProcessors());
        worker = new SimulationWorker(data, configs, threads, progress::setValue, this::showResults, this::showError);
        worker.execute();
    }

    private void startCheck() {
        List<ScenarioConfig> configs;
        try {
            configs = readConfigs();
        } catch (InvalidConfigurationException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Invalid configuration", JOptionPane.ERROR_MESSAGE);
            return;
        }
        ScenarioConfig cfg = configs.get(0);
        setRunning(true);
        status.setText("Check 1 on " + cfg.healthBoard() + "...");
        new SwingWorker<ReproductionCheck.Result, Integer>() {
            @Override
            protected ReproductionCheck.Result doInBackground() throws Exception {
                return new ReproductionCheck(data, cfg).run((d, t, r) -> publish(100 * d / t));
            }

            @Override
            protected void process(List<Integer> chunks) {
                progress.setValue(chunks.get(chunks.size() - 1));
            }

            @Override
            protected void done() {
                setRunning(false);
                try {
                    ReproductionCheck.Result r = get();
                    double[] ci = r.interval95();
                    String msg = String.format("Board: %s%np = %.3f, %d runs (fully susceptible)%n"
                            + "Realised R (direct infections by the seed) = %.2f%n95%% CI %.2f - %.2f, sd %.2f%n%s",
                            r.board(), r.p(), r.runs(), r.realisedR(), ci[0], ci[1], r.sd(),
                            r.withinTolerance() ? "Inside the target range 12-18." : "OUTSIDE the target range 12-18.");
                    status.setText(String.format("Check 1: R = %.2f at p = %.3f", r.realisedR(), r.p()));
                    JOptionPane.showMessageDialog(MainWindow.this, msg, "Check 1 - realised reproduction number",
                            JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception e) {
                    showError(e.getCause() != null ? e.getCause() : e);
                }
            }
        }.execute();
    }

    private void stop() {
        if (worker != null) {
            worker.stop();
            status.setText("Stopping after the current run...");
        }
    }

    private void showResults(List<ExperimentResult> results) {
        setRunning(false);
        lastResults = results;
        riskChart.setResults(results);
        tableModel.setResults(results);
        viewBoard.removeAllItems();
        for (ExperimentResult r : results) {
            viewBoard.addItem(r.board().name());
        }
        showSelectedBoard();
        String settings = results.get(0).config().describe();
        if (results.size() > 1) {
            settings = settings.replaceFirst("board=[^,]+, ", "");
        }
        status.setText("Finished: " + results.size() + " board(s), " + settings);
    }

    private void showSelectedBoard() {
        int i = viewBoard.getSelectedIndex();
        if (i >= 0 && i < lastResults.size()) {
            curveChart.setResult(lastResults.get(i));
            ageChart.setResult(lastResults.get(i));
        }
    }

    private void showError(Throwable t) {
        setRunning(false);
        if (t instanceof InterruptedException) {
            status.setText("Stopped.");
            return;
        }
        status.setText("Error: " + t.getMessage());
        JOptionPane.showMessageDialog(this, String.valueOf(t.getMessage()), "Simulation error", JOptionPane.ERROR_MESSAGE);
    }

    private void setRunning(boolean running) {
        runButton.setEnabled(!running);
        checkButton.setEnabled(!running);
        stopButton.setEnabled(running);
        if (!running) {
            progress.setValue(100);
        } else {
            progress.setValue(0);
        }
    }

    /** Selects a tab by index (used when demonstrating the window). */
    public void showTab(int index) {
        tabs.setSelectedIndex(index);
    }

    /**
     * Starts the window. The data folder can be given as the first argument;
     * if loading fails the user may choose another folder.
     */
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // the default look and feel is fine
        }
        Path dir = Paths.get(args.length > 0 ? args[0] : "data");
        SwingUtilities.invokeLater(() -> {
            DataPack d = loadOrAsk(dir);
            if (d != null) {
                new MainWindow(d).setVisible(true);
            }
        });
    }

    private static DataPack loadOrAsk(Path dir) {
        Path current = dir;
        while (true) {
            try {
                return new DataPackLoader().load(current);
            } catch (DataFileException e) {
                int choice = JOptionPane.showConfirmDialog(null,
                        "Cannot load the data pack:\n" + e.getMessage() + "\n\nChoose another folder?",
                        "Data error", JOptionPane.YES_NO_OPTION, JOptionPane.ERROR_MESSAGE);
                if (choice != JOptionPane.YES_OPTION) {
                    return null;
                }
                JFileChooser fc = new JFileChooser(current.toFile());
                fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
                if (fc.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) {
                    return null;
                }
                current = fc.getSelectedFile().toPath();
            }
        }
    }
}
