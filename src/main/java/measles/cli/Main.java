package measles.cli;

import java.util.ArrayList;
import java.util.List;
import measles.data.DataFileException;
import measles.data.DataPack;
import measles.data.DataPackLoader;
import measles.data.HealthBoard;
import measles.engine.Calibration;
import measles.engine.Experiment;
import measles.engine.ExperimentResult;
import measles.engine.InvalidConfigurationException;
import measles.engine.ReproductionCheck;
import measles.engine.ScenarioConfig;

/**
 * Entry point of the command-line interface. Parses options, loads and
 * validates the data, runs what was asked and prints the results. Every
 * expected failure ends with a one-line message and a non-zero exit status.
 *
 * <p>Exit status: 0 success, 2 bad command line or configuration,
 * 3 data file problem, 1 unexpected error.</p>
 */
public final class Main {

    public static final int OK = 0;
    public static final int UNEXPECTED = 1;
    public static final int BAD_USAGE = 2;
    public static final int BAD_DATA = 3;

    private Main() { }

    public static void main(String[] args) {
        System.exit(run(args, new ConsoleReporter(System.out, System.err)));
    }

    /** Runs the program and returns the exit status (testable without exiting). */
    static int run(String[] args, ConsoleReporter ui) {
        try {
            CommandLineOptions opt = CommandLineOptions.parse(args);
            if (opt.mode() == CommandLineOptions.Mode.HELP) {
                ui.line(CommandLineOptions.usage());
                return OK;
            }
            DataPack data = new DataPackLoader().load(opt.dataDir());
            List<String> boards = selectBoards(opt, data);
            switch (opt.mode()) {
                case CHECK_R:
                    return checkR(opt, data, boards, ui);
                case CALIBRATE:
                    return calibrate(opt, data, boards, ui);
                default:
                    return simulate(opt, data, boards, ui);
            }
        } catch (UsageException e) {
            ui.error(e.getMessage());
            ui.error("run with --help to see the options");
            return BAD_USAGE;
        } catch (InvalidConfigurationException e) {
            ui.error("invalid configuration: " + e.getMessage());
            return BAD_USAGE;
        } catch (DataFileException e) {
            ui.error("cannot load data: " + e.getMessage());
            return BAD_DATA;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            ui.error("interrupted");
            return UNEXPECTED;
        } catch (OutOfMemoryError e) {
            ui.error("out of memory; try fewer --threads or a larger -Xmx");
            return UNEXPECTED;
        } catch (RuntimeException e) {
            ui.error("unexpected error: " + e);
            return UNEXPECTED;
        }
    }

    private static List<String> selectBoards(CommandLineOptions opt, DataPack data)
            throws InvalidConfigurationException {
        List<String> boards = new ArrayList<>();
        if (opt.allBoards()) {
            boards.addAll(data.boardNames());
        } else {
            try {
                HealthBoard b = data.board(opt.board());
                boards.add(b.name());
            } catch (IllegalArgumentException e) {
                throw new InvalidConfigurationException(e.getMessage());
            }
        }
        return boards;
    }

    private static int simulate(CommandLineOptions opt, DataPack data, List<String> boards, ConsoleReporter ui)
            throws InvalidConfigurationException, DataFileException, InterruptedException {
        ui.header(opt.toConfig(boards.get(0)), opt.threads());
        List<ExperimentResult> results = new ArrayList<>();
        for (String b : boards) {
            ScenarioConfig cfg = opt.toConfig(b);
            Experiment ex = new Experiment(data, cfg);
            results.add(ex.runParallel(ui.progress(ConsoleReporter.shortName(b)), opt.threads()));
        }
        ui.boardTable(results);
        ui.ageTable(results);
        if (opt.curve()) {
            for (ExperimentResult r : results) {
                ui.curve(r);
            }
        }
        if (opt.csvOut() != null) {
            new ResultsCsvWriter().write(opt.csvOut(), results);
            ui.line("");
            ui.line("per-run results written to " + opt.csvOut());
        }
        return OK;
    }

    private static int checkR(CommandLineOptions opt, DataPack data, List<String> boards, ConsoleReporter ui)
            throws InvalidConfigurationException {
        List<ReproductionCheck.Result> results = new ArrayList<>();
        for (String b : boards) {
            results.add(new ReproductionCheck(data, opt.toConfig(b)).run(ui.progress(ConsoleReporter.shortName(b))));
        }
        ui.reproduction(results);
        return OK;
    }

    private static int calibrate(CommandLineOptions opt, DataPack data, List<String> boards, ConsoleReporter ui)
            throws InvalidConfigurationException {
        for (String b : boards) {
            Calibration cal = new Calibration(data, opt.toConfig(b));
            List<ReproductionCheck.Result> grid = cal.search(opt.calFrom(), opt.calTo(), opt.calStep());
            ui.reproduction(grid);
            ReproductionCheck.Result best = Calibration.closestToTarget(grid);
            ui.line("");
            ui.line(String.format("closest to 15 for %s: p = %.3f (R = %.2f)", b, best.p(), best.realisedR()));
            ui.line("");
        }
        return OK;
    }
}
