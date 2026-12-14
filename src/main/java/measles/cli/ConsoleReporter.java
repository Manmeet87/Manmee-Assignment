package measles.cli;

import java.io.PrintStream;
import java.util.List;
import java.util.Map;
import measles.engine.ExperimentListener;
import measles.engine.ExperimentResult;
import measles.engine.ReproductionCheck;
import measles.engine.RunResult;
import measles.engine.ScenarioConfig;
import measles.engine.Summary;
import measles.model.AgeBand;

/**
 * The console presentation layer: formats results as text. Observes an
 * experiment's progress through {@link ExperimentListener}. This is the only
 * place (with Main) that prints.
 */
final class ConsoleReporter {

    private final PrintStream out;
    private final PrintStream err;

    ConsoleReporter(PrintStream out, PrintStream err) {
        this.out = out;
        this.err = err;
    }

    /** A progress observer that prints a dot line every 10% of runs. */
    ExperimentListener progress(String label) {
        return (completed, total, latest) -> {
            int step = Math.max(1, total / 10);
            if (completed % step == 0 || completed == total) {
                err.printf("  %-24s %3d/%d runs%n", label, completed, total);
            }
        };
    }

    void header(ScenarioConfig c, int threads) {
        out.println("Measles outbreak simulation - CMP7001 PRAC1");
        out.printf("N=%d runs per board, base seed %d, p=%.3f, effectiveness set %s%n",
                c.runs(), c.baseSeed(), c.transmissionProbability(), c.effectiveness().displayName());
        out.printf("case isolation %s, catch-up %s%s, fully susceptible %s, threads %d%n",
                c.caseIsolation() ? "on" : "off",
                c.catchUp() ? "on" : "off",
                c.catchUp() ? String.format(" (c=%.2f)", c.catchUpCoverage()) : "",
                c.fullySusceptible() ? "on" : "off", threads);
        out.println("outbreak = attack rate >= 5% of susceptibles at start; cap = 365 days");
        out.println();
    }

    void boardTable(List<ExperimentResult> results) {
        out.printf("%-22s %7s %6s %13s %8s %8s %8s %6s %7s %6s %5s %6s %5s%n",
                "health board", "S(0)", "P(ob)", "95% CI", "mean", "median", "sd", "min", "max",
                "pkday", "cap", "detect", "AR");
        for (ExperimentResult e : results) {
            Summary s = e.summary();
            double[] ci = s.outbreakInterval();
            out.printf("%-22s %7.0f %6.3f  %5.3f-%5.3f %8.1f %8.1f %8.1f %6.0f %7.0f %6.1f %5.2f %6.1f %5.3f%n",
                    shortName(e.board().name()), s.meanSusceptibleAtStart(), s.outbreakProportion(),
                    ci[0], ci[1], s.meanCases(), s.medianCases(), s.sdCases(), s.minCases(), s.maxCases(),
                    s.medianPeakDay(), s.capProportion(), s.meanDetected(), s.meanAttackRate());
        }
        out.println();
        out.println("S(0) mean susceptibles at start; P(ob) proportion of runs that were outbreaks (Wilson 95% CI);");
        out.println("mean/median/sd/min/max of total cases; pkday median peak day; cap proportion of runs at 365 days;");
        out.println("detect mean detected cases; AR mean attack rate.");
    }

    void ageTable(List<ExperimentResult> results) {
        out.println();
        out.println("Share of cases by age band (pooled over all runs):");
        StringBuilder h = new StringBuilder(String.format("%-22s", "health board"));
        for (AgeBand b : AgeBand.values()) {
            h.append(String.format(" %6s", b.label()));
        }
        out.println(h);
        for (ExperimentResult e : results) {
            StringBuilder line = new StringBuilder(String.format("%-22s", shortName(e.board().name())));
            for (Map.Entry<AgeBand, Double> en : e.summary().ageShare().entrySet()) {
                line.append(String.format(" %5.1f%%", 100 * en.getValue()));
            }
            out.println(line);
        }
    }

    void curve(ExperimentResult e) {
        RunResult r = e.representativeRun();
        int[] all = r.newCasesPerDay();
        int[] det = r.detectedPerDay();
        int last = Math.max(r.duration(), 1);
        int week = 7;
        int max = 1;
        for (int d = 0; d <= last; d += week) {
            max = Math.max(max, sum(all, d, week));
        }
        out.println();
        out.printf("Epidemic curve, %s, run %d (seed %d): %d cases, %d detected, peak %d on day %d%n",
                e.board().name(), r.runIndex(), r.seed(), r.totalCases(), r.totalDetected(),
                r.peakDailyCases(), r.peakDay());
        out.println("week  new cases  detected  (# = true new cases, scaled)");
        for (int d = 0, w = 1; d <= last; d += week, w++) {
            int n = sum(all, d, week);
            int k = sum(det, d, week);
            int bar = (int) Math.round(50.0 * n / max);
            out.printf("%4d %10d %9d  %s%n", w, n, k, "#".repeat(bar));
        }
    }

    void reproduction(List<ReproductionCheck.Result> results) {
        out.println("Check 1 - realised reproduction number (fully susceptible mode)");
        out.println("counts only people whose infector is the seed; target 15, tolerance 12-18");
        out.println();
        out.printf("%-22s %6s %5s %8s %6s %15s  %s%n", "board", "p", "runs", "R", "sd", "95% CI", "result");
        for (ReproductionCheck.Result r : results) {
            double[] ci = r.interval95();
            out.printf("%-22s %6.3f %5d %8.2f %6.2f   %5.2f - %5.2f  %s%n",
                    shortName(r.board()), r.p(), r.runs(), r.realisedR(), r.sd(), ci[0], ci[1],
                    r.withinTolerance() ? "inside 12-18" : "OUTSIDE 12-18");
        }
    }

    void error(String message) {
        err.println("Error: " + message);
    }

    void line(String s) {
        out.println(s);
    }

    private static int sum(int[] a, int from, int len) {
        int s = 0;
        for (int i = from; i < Math.min(a.length, from + len); i++) {
            s += a[i];
        }
        return s;
    }

    static String shortName(String board) {
        return board.endsWith(" UHB") ? board.substring(0, board.length() - 4) : board;
    }
}
