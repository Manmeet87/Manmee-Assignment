package measles.model;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/**
 * The distribution of immunity sources in one age band of one health board,
 * as proportions in [0, 1] that sum to 1. Immutable.
 */
public final class SourceMix {

    /** Allowed rounding error in the CSV percentages (they should sum to 100). */
    public static final double SUM_TOLERANCE = 0.005;

    /** The fixed order in which the cumulative thresholds are walked. */
    private static final ImmunitySource[] ORDER = {
        ImmunitySource.NONE, ImmunitySource.ONE_DOSE, ImmunitySource.TWO_DOSE, ImmunitySource.NATURAL
    };

    private final double[] proportions = new double[ORDER.length];

    /**
     * @param none     proportion with no dose, in [0, 1]
     * @param oneDose  proportion with one dose
     * @param twoDose  proportion with two doses
     * @param natural  proportion with natural immunity
     * @throws IllegalArgumentException if any value is outside [0, 1] or they do not sum to 1
     */
    public SourceMix(double none, double oneDose, double twoDose, double natural) {
        double[] p = {none, oneDose, twoDose, natural};
        double sum = 0;
        for (int i = 0; i < p.length; i++) {
            if (Double.isNaN(p[i]) || p[i] < 0 || p[i] > 1) {
                throw new IllegalArgumentException(
                        ORDER[i] + " proportion must be between 0 and 1, was " + p[i]);
            }
            sum += p[i];
        }
        if (Math.abs(sum - 1.0) > SUM_TOLERANCE) {
            throw new IllegalArgumentException(
                    String.format("proportions must sum to 1 (100%%), sum was %.4f", sum));
        }
        // Normalise away any rounding so the walk below always ends.
        for (int i = 0; i < p.length; i++) {
            proportions[i] = p[i] / sum;
        }
    }

    /** Builds a mix from percentages, as they appear in vaccination.csv. */
    public static SourceMix fromPercentages(double none, double one, double two, double natural) {
        return new SourceMix(none / 100.0, one / 100.0, two / 100.0, natural / 100.0);
    }

    /** A mix in which everyone has NONE (fully susceptible mode). */
    public static SourceMix allNone() {
        return new SourceMix(1, 0, 0, 0);
    }

    /**
     * Draws one source: a value in [0, 1) compared with the cumulative
     * thresholds in the order NONE, ONE_DOSE, TWO_DOSE, NATURAL.
     */
    public ImmunitySource draw(Random rng) {
        double u = rng.nextDouble();
        double cumulative = 0;
        for (int i = 0; i < ORDER.length; i++) {
            cumulative += proportions[i];
            if (u < cumulative) {
                return ORDER[i];
            }
        }
        // u is just below 1 and rounding left the sum a hair under 1:
        // return the last source with a non-zero share.
        for (int i = ORDER.length - 1; i >= 0; i--) {
            if (proportions[i] > 0) {
                return ORDER[i];
            }
        }
        throw new IllegalStateException("empty mix");
    }

    public double proportion(ImmunitySource source) {
        return proportions[source.ordinal()];
    }

    /** @return the proportions as a map, in enum order */
    public Map<ImmunitySource, Double> asMap() {
        Map<ImmunitySource, Double> m = new EnumMap<>(ImmunitySource.class);
        for (ImmunitySource s : ORDER) {
            m.put(s, proportions[s.ordinal()]);
        }
        return m;
    }
}
