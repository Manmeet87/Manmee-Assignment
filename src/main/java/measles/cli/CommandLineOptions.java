package measles.cli;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import measles.engine.InvalidConfigurationException;
import measles.engine.ScenarioConfig;
import measles.model.EffectivenessSet;

/**
 * Parses the command line into settings. Knows nothing about the data or the
 * simulation beyond building a {@link ScenarioConfig}.
 */
public final class CommandLineOptions {

    /** What the program has been asked to do. */
    public enum Mode { SIMULATE, CHECK_R, CALIBRATE, HELP }

    public static final String ALL_BOARDS = "all";

    private Mode mode = Mode.SIMULATE;
    private String board = ALL_BOARDS;
    private int runs = 100;
    private long seed = 2026;
    private double p = ScenarioConfig.DEFAULT_P;
    private EffectivenessSet set = EffectivenessSet.A;
    private boolean isolation;
    private boolean catchUp;
    private double coverage = 0.5;
    private boolean fullySusceptible;
    private Path dataDir = Paths.get("data");
    private Path csvOut;
    private boolean curve;
    private int threads = Math.max(1, Runtime.getRuntime().availableProcessors());
    private double calFrom = 0.13;
    private double calTo = 0.19;
    private double calStep = 0.01;

    private CommandLineOptions() { }

    /**
     * @throws UsageException naming the option at fault
     */
    public static CommandLineOptions parse(String[] args) throws UsageException {
        CommandLineOptions o = new CommandLineOptions();
        for (int i = 0; i < args.length; i++) {
            String a = args[i];
            switch (a) {
                case "--help":
                case "-h":
                    o.mode = Mode.HELP;
                    break;
                case "--board":
                    o.board = value(args, ++i, a);
                    break;
                case "--runs":
                    o.runs = parseInt(value(args, ++i, a), a);
                    break;
                case "--seed":
                    o.seed = parseLong(value(args, ++i, a), a);
                    break;
                case "--p":
                    o.p = parseDouble(value(args, ++i, a), a);
                    break;
                case "--set":
                    try {
                        o.set = EffectivenessSet.parse(value(args, ++i, a));
                    } catch (IllegalArgumentException e) {
                        throw new UsageException("--set " + e.getMessage());
                    }
                    break;
                case "--isolation":
                    o.isolation = onOff(value(args, ++i, a), a);
                    break;
                case "--catchup":
                    o.catchUp = onOff(value(args, ++i, a), a);
                    break;
                case "--coverage":
                    o.coverage = parseDouble(value(args, ++i, a), a);
                    break;
                case "--susceptible":
                    o.fullySusceptible = onOff(value(args, ++i, a), a);
                    break;
                case "--data":
                    o.dataDir = Paths.get(value(args, ++i, a));
                    break;
                case "--csv":
                    o.csvOut = Paths.get(value(args, ++i, a));
                    break;
                case "--curve":
                    o.curve = true;
                    break;
                case "--threads":
                    o.threads = parseInt(value(args, ++i, a), a);
                    if (o.threads < 1) {
                        throw new UsageException("--threads must be at least 1, was " + o.threads);
                    }
                    break;
                case "--check-r":
                    o.mode = Mode.CHECK_R;
                    break;
                case "--calibrate":
                    o.mode = Mode.CALIBRATE;
                    if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
                        o.parseGrid(args[++i]);
                    }
                    break;
                default:
                    throw new UsageException("unknown option '" + a + "' (try --help)");
            }
        }
        return o;
    }

    private void parseGrid(String text) throws UsageException {
        String[] parts = text.split(":");
        if (parts.length != 3) {
            throw new UsageException("--calibrate takes FROM:TO:STEP, such as 0.13:0.19:0.01, not '" + text + "'");
        }
        calFrom = parseDouble(parts[0], "--calibrate");
        calTo = parseDouble(parts[1], "--calibrate");
        calStep = parseDouble(parts[2], "--calibrate");
    }

    /**
     * Builds the configuration for one board.
     *
     * @throws InvalidConfigurationException if a value is out of range
     */
    public ScenarioConfig toConfig(String boardName) throws InvalidConfigurationException {
        return ScenarioConfig.builder()
                .healthBoard(boardName)
                .runs(runs)
                .baseSeed(seed)
                .transmissionProbability(p)
                .effectiveness(set)
                .caseIsolation(isolation)
                .catchUp(catchUp)
                .catchUpCoverage(coverage)
                .fullySusceptible(fullySusceptible)
                .build();
    }

    private static String value(String[] args, int i, String option) throws UsageException {
        if (i >= args.length || args[i].startsWith("--")) {
            throw new UsageException(option + " needs a value");
        }
        return args[i];
    }

    private static int parseInt(String s, String option) throws UsageException {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            throw new UsageException(option + " needs a whole number, not '" + s + "'");
        }
    }

    private static long parseLong(String s, String option) throws UsageException {
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            throw new UsageException(option + " needs a whole number, not '" + s + "'");
        }
    }

    private static double parseDouble(String s, String option) throws UsageException {
        try {
            double v = Double.parseDouble(s.trim());
            if (Double.isNaN(v) || Double.isInfinite(v)) {
                throw new NumberFormatException();
            }
            return v;
        } catch (NumberFormatException e) {
            throw new UsageException(option + " needs a number, not '" + s + "'");
        }
    }

    private static boolean onOff(String s, String option) throws UsageException {
        switch (s.trim().toLowerCase(Locale.ROOT)) {
            case "on":
            case "true":
            case "yes":
                return true;
            case "off":
            case "false":
            case "no":
                return false;
            default:
                throw new UsageException(option + " takes on or off, not '" + s + "'");
        }
    }

    public static String usage() {
        return String.join(System.lineSeparator(),
                "Measles outbreak simulator (CMP7001 PRAC1)",
                "",
                "usage: java -cp out/main measles.cli.Main [options]",
                "",
                "  --board NAME|N|all   health board: full name, unique part, number 1-7, or all (default all)",
                "  --runs N             runs per board (default 100)",
                "  --seed S             base seed; run i uses S + i (default 2026)",
                "  --p P                transmission probability per contact (default 0.15)",
                "  --set A|B            immunity effectiveness set: A (Perry) or B (Uzicanin) (default A)",
                "  --isolation on|off   case isolation once the rash appears (default off)",
                "  --catchup on|off     catch-up vaccination campaign at the start (default off)",
                "  --coverage C         catch-up coverage, 0 to 1, used when --catchup on (default 0.5)",
                "  --susceptible on|off fully susceptible mode, everyone NONE (default off)",
                "  --data DIR           folder with the three CSV files (default ./data)",
                "  --csv FILE           also write one line per run to FILE",
                "  --curve              print the epidemic curve of a typical run (one board only)",
                "  --threads K          worker threads (default: number of processors)",
                "  --check-r            Check 1: realised reproduction number in fully susceptible mode",
                "  --calibrate F:T:S    run Check 1 for p = F, F+S, ..., T (default 0.13:0.19:0.01)",
                "  --help               show this message");
    }

    public Mode mode() {
        return mode;
    }

    public String board() {
        return board;
    }

    public boolean allBoards() {
        return ALL_BOARDS.equalsIgnoreCase(board.trim());
    }

    public int runs() {
        return runs;
    }

    public long seed() {
        return seed;
    }

    public double p() {
        return p;
    }

    public EffectivenessSet set() {
        return set;
    }

    public boolean isolation() {
        return isolation;
    }

    public boolean catchUp() {
        return catchUp;
    }

    public double coverage() {
        return coverage;
    }

    public boolean fullySusceptible() {
        return fullySusceptible;
    }

    public Path dataDir() {
        return dataDir;
    }

    public Path csvOut() {
        return csvOut;
    }

    public boolean curve() {
        return curve;
    }

    public int threads() {
        return threads;
    }

    public double calFrom() {
        return calFrom;
    }

    public double calTo() {
        return calTo;
    }

    public double calStep() {
        return calStep;
    }
}
