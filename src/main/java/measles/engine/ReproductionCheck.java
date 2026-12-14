package measles.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import measles.data.DataPack;
import measles.data.HealthBoard;
import measles.stats.Statistics;

/**
 * Check 1 of the brief: the realised reproduction number. In fully
 * susceptible mode, seed one case and count only the people whose infector
 * is the seed (not the downstream chain), averaged over N runs.
 *
 * <p>Each run is cut off when the seed recovers (day latent + infectious =
 * 18). Nobody else can become infectious before day latent + latent = 20, so
 * no other case can use up a susceptible the seed might have met, and the
 * random numbers drawn up to day 18 are the same as in a full run. The count
 * is therefore identical to a full 365-day run (this is tested), but a run
 * takes milliseconds instead of simulating the whole population being
 * infected.</p>
 */
public final class ReproductionCheck {

    public static final double TARGET = 15.0;
    public static final double LOWER = 12.0;
    public static final double UPPER = 18.0;

    private final DataPack data;
    private final HealthBoard board;
    private final ScenarioConfig config;

    /**
     * @param config settings to check; fully susceptible mode is forced on
     * @throws InvalidConfigurationException if the board is unknown
     */
    public ReproductionCheck(DataPack data, ScenarioConfig config) throws InvalidConfigurationException {
        this.data = data;
        try {
            this.board = data.board(config.healthBoard());
        } catch (IllegalArgumentException e) {
            throw new InvalidConfigurationException(e.getMessage());
        }
        DiseaseParameters d = config.disease();
        int seedRecovers = d.latentDays() + d.infectiousDays();
        this.config = config.toBuilder()
                .fullySusceptible(true)
                .caseIsolation(false)
                .catchUp(false)
                .disease(d.withMaxDays(seedRecovers))
                .build();
    }

    /** Runs the check and returns the realised R with its spread. */
    public Result run(ExperimentListener listener) {
        ExperimentListener l = listener == null ? ExperimentListener.NONE : listener;
        List<Integer> secondary = new ArrayList<>(config.runs());
        for (int i = 0; i < config.runs(); i++) {
            long seed = config.baseSeed() + i;
            OutbreakRun run = new OutbreakRun(board, data.contactMatrix(), config, new Random(seed), i, seed);
            RunResult r = run.execute();
            secondary.add(r.seedSecondaryCases());
            l.runCompleted(i + 1, config.runs(), r);
        }
        return new Result(config.transmissionProbability(), board.name(), secondary);
    }

    /** The realised reproduction number for one value of p. Immutable. */
    public static final class Result {
        private final double p;
        private final String board;
        private final List<Integer> secondary;
        private final double mean;
        private final double sd;
        private final double[] interval;

        Result(double p, String board, List<Integer> secondary) {
            this.p = p;
            this.board = board;
            this.secondary = Collections.unmodifiableList(new ArrayList<>(secondary));
            this.mean = Statistics.mean(secondary);
            this.sd = Statistics.standardDeviation(secondary);
            this.interval = Statistics.meanInterval95(secondary);
        }

        public double p() {
            return p;
        }

        public String board() {
            return board;
        }

        public List<Integer> secondaryCases() {
            return secondary;
        }

        /** @return mean direct infections by the seed: the realised R */
        public double realisedR() {
            return mean;
        }

        public double sd() {
            return sd;
        }

        public double[] interval95() {
            return interval.clone();
        }

        public boolean withinTolerance() {
            return mean >= LOWER && mean <= UPPER;
        }

        public int runs() {
            return secondary.size();
        }
    }
}
