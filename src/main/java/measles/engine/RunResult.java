package measles.engine;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import measles.model.AgeBand;

/**
 * What one run produced. Immutable: arrays are copied in and out.
 */
public final class RunResult {

    private final int runIndex;
    private final long seed;
    private final int susceptibleAtStart;
    private final int totalCases;
    private final int[] newCasesPerDay;
    private final int[] detectedPerDay;
    private final Map<AgeBand, Integer> ageDistribution;
    private final int seedSecondaryCases;
    private final boolean hitCap;
    private final double outbreakThreshold;
    private final long eventsExecuted;

    RunResult(int runIndex, long seed, int susceptibleAtStart, int totalCases, int[] newCasesPerDay,
            int[] detectedPerDay, Map<AgeBand, Integer> ageDistribution, int seedSecondaryCases,
            boolean hitCap, double outbreakThreshold, long eventsExecuted) {
        this.runIndex = runIndex;
        this.seed = seed;
        this.susceptibleAtStart = susceptibleAtStart;
        this.totalCases = totalCases;
        this.newCasesPerDay = newCasesPerDay.clone();
        this.detectedPerDay = detectedPerDay.clone();
        this.ageDistribution = Collections.unmodifiableMap(new EnumMap<>(ageDistribution));
        this.seedSecondaryCases = seedSecondaryCases;
        this.hitCap = hitCap;
        this.outbreakThreshold = outbreakThreshold;
        this.eventsExecuted = eventsExecuted;
    }

    public int runIndex() {
        return runIndex;
    }

    public long seed() {
        return seed;
    }

    /** @return the SUSCEPTIBLE count recorded before any intervention or seeding */
    public int susceptibleAtStart() {
        return susceptibleAtStart;
    }

    /** @return people who became EXPOSED during the run, including the seed */
    public int totalCases() {
        return totalCases;
    }

    /** @return max(newCasesPerDay) */
    public int peakDailyCases() {
        int max = 0;
        for (int c : newCasesPerDay) {
            max = Math.max(max, c);
        }
        return max;
    }

    /** @return the first day on which the peak was reached */
    public int peakDay() {
        int peak = peakDailyCases();
        for (int d = 0; d < newCasesPerDay.length; d++) {
            if (newCasesPerDay[d] == peak) {
                return d;
            }
        }
        return 0;
    }

    /** @return the day of the last new case (outbreak duration in days) */
    public int duration() {
        for (int d = newCasesPerDay.length - 1; d >= 0; d--) {
            if (newCasesPerDay[d] > 0) {
                return d;
            }
        }
        return 0;
    }

    /** @return totalCases / susceptibleAtStart, as a double (never integer division) */
    public double attackRate() {
        return susceptibleAtStart == 0 ? 0.0 : (double) totalCases / susceptibleAtStart;
    }

    /** @return true when the attack rate is at least the outbreak threshold (5%) */
    public boolean isOutbreak() {
        return susceptibleAtStart > 0 && attackRate() >= outbreakThreshold;
    }

    public boolean hitCap() {
        return hitCap;
    }

    /** @return new cases per day, index = day (a copy) */
    public int[] newCasesPerDay() {
        return newCasesPerDay.clone();
    }

    /** @return detected cases per day, index = day (a copy) */
    public int[] detectedPerDay() {
        return detectedPerDay.clone();
    }

    public int totalDetected() {
        return Arrays.stream(detectedPerDay).sum();
    }

    /** @return cases per age band (unmodifiable, band order) */
    public Map<AgeBand, Integer> ageDistribution() {
        return ageDistribution;
    }

    /** @return people infected directly by the seed (their infectedBy is the seed) */
    public int seedSecondaryCases() {
        return seedSecondaryCases;
    }

    public long eventsExecuted() {
        return eventsExecuted;
    }
}
