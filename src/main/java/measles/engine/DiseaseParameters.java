package measles.engine;

/**
 * The fixed disease parameters from the brief's simulation specification.
 * Immutable; the standard instance is shared by every run (Flyweight).
 */
public final class DiseaseParameters {

    private static final DiseaseParameters STANDARD =
            new DiseaseParameters(10, 4, 4, 0.60, 0.05, 365);

    private final int latentDays;
    private final int prerashDays;
    private final int rashDays;
    private final double detectionProbability;
    private final double outbreakThreshold;
    private final int maxDays;

    private DiseaseParameters(int latentDays, int prerashDays, int rashDays,
            double detectionProbability, double outbreakThreshold, int maxDays) {
        this.latentDays = latentDays;
        this.prerashDays = prerashDays;
        this.rashDays = rashDays;
        this.detectionProbability = detectionProbability;
        this.outbreakThreshold = outbreakThreshold;
        this.maxDays = maxDays;
    }

    /** @return latent 10 d, pre-rash 4 d, rash 4 d, detection 60%, threshold 5%, cap 365 d */
    public static DiseaseParameters standard() {
        return STANDARD;
    }

    /**
     * A copy with a different cap. Used by the transmission check, which only
     * needs the seed's own infectious period, and by tests of the cap.
     *
     * @throws IllegalArgumentException if maxDays is less than 1
     */
    public DiseaseParameters withMaxDays(int days) {
        if (days < 1) {
            throw new IllegalArgumentException("maximum simulation length must be at least 1 day, was " + days);
        }
        return new DiseaseParameters(latentDays, prerashDays, rashDays,
                detectionProbability, outbreakThreshold, days);
    }

    public int latentDays() {
        return latentDays;
    }

    public int prerashDays() {
        return prerashDays;
    }

    public int rashDays() {
        return rashDays;
    }

    /** @return days infectious in total (pre-rash plus rash) */
    public int infectiousDays() {
        return prerashDays + rashDays;
    }

    public double detectionProbability() {
        return detectionProbability;
    }

    public double outbreakThreshold() {
        return outbreakThreshold;
    }

    public int maxDays() {
        return maxDays;
    }
}
