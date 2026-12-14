package measles.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import measles.model.AgeBand;
import measles.stats.Statistics;

/**
 * Summary statistics across the N runs of an experiment (Step 10).
 * Immutable; computed once from the run results.
 */
public final class Summary {

    private final int runs;
    private final double meanCases;
    private final double medianCases;
    private final double sdCases;
    private final double minCases;
    private final double maxCases;
    private final double medianPeakDay;
    private final double meanPeakDaily;
    private final double meanDuration;
    private final double meanAttackRate;
    private final int outbreaks;
    private final int capped;
    private final double[] outbreakInterval;
    private final double meanDetected;
    private final double meanSusceptibleAtStart;
    private final Map<AgeBand, Double> ageShare;

    private Summary(List<RunResult> results) {
        runs = results.size();
        List<Integer> cases = new ArrayList<>(runs);
        List<Integer> peakDays = new ArrayList<>(runs);
        List<Integer> peaks = new ArrayList<>(runs);
        List<Integer> durations = new ArrayList<>(runs);
        List<Double> attack = new ArrayList<>(runs);
        List<Integer> detected = new ArrayList<>(runs);
        List<Integer> susceptible = new ArrayList<>(runs);
        Map<AgeBand, Integer> pooled = new EnumMap<>(AgeBand.class);
        int ob = 0;
        int cap = 0;
        long totalPooled = 0;
        for (RunResult r : results) {
            cases.add(r.totalCases());
            peakDays.add(r.peakDay());
            peaks.add(r.peakDailyCases());
            durations.add(r.duration());
            attack.add(r.attackRate());
            detected.add(r.totalDetected());
            susceptible.add(r.susceptibleAtStart());
            if (r.isOutbreak()) {
                ob++;
            }
            if (r.hitCap()) {
                cap++;
            }
            for (Map.Entry<AgeBand, Integer> e : r.ageDistribution().entrySet()) {
                pooled.merge(e.getKey(), e.getValue(), Integer::sum);
                totalPooled += e.getValue();
            }
        }
        meanCases = Statistics.mean(cases);
        medianCases = Statistics.median(cases);
        sdCases = Statistics.standardDeviation(cases);
        minCases = Statistics.min(cases);
        maxCases = Statistics.max(cases);
        medianPeakDay = Statistics.median(peakDays);
        meanPeakDaily = Statistics.mean(peaks);
        meanDuration = Statistics.mean(durations);
        meanAttackRate = Statistics.mean(attack);
        meanDetected = Statistics.mean(detected);
        meanSusceptibleAtStart = Statistics.mean(susceptible);
        outbreaks = ob;
        capped = cap;
        outbreakInterval = Statistics.wilson95(ob, runs);
        Map<AgeBand, Double> share = new EnumMap<>(AgeBand.class);
        for (AgeBand b : AgeBand.values()) {
            share.put(b, totalPooled == 0 ? 0.0 : pooled.getOrDefault(b, 0) / (double) totalPooled);
        }
        ageShare = Collections.unmodifiableMap(share);
    }

    /**
     * @throws IllegalArgumentException if there are no results
     */
    public static Summary of(List<RunResult> results) {
        if (results == null || results.isEmpty()) {
            throw new IllegalArgumentException("a summary needs at least one run");
        }
        return new Summary(results);
    }

    public int runs() {
        return runs;
    }

    public double meanCases() {
        return meanCases;
    }

    public double medianCases() {
        return medianCases;
    }

    public double sdCases() {
        return sdCases;
    }

    public double minCases() {
        return minCases;
    }

    public double maxCases() {
        return maxCases;
    }

    public double medianPeakDay() {
        return medianPeakDay;
    }

    public double meanPeakDailyCases() {
        return meanPeakDaily;
    }

    public double meanDuration() {
        return meanDuration;
    }

    public double meanAttackRate() {
        return meanAttackRate;
    }

    public int outbreaks() {
        return outbreaks;
    }

    /** @return the proportion of runs that were outbreaks (attack rate >= 5%) */
    public double outbreakProportion() {
        return Statistics.proportion(outbreaks, runs);
    }

    /** @return Wilson 95% interval for the outbreak proportion */
    public double[] outbreakInterval() {
        return outbreakInterval.clone();
    }

    public int cappedRuns() {
        return capped;
    }

    /** @return the proportion of runs that reached the 365-day cap */
    public double capProportion() {
        return Statistics.proportion(capped, runs);
    }

    public double meanDetected() {
        return meanDetected;
    }

    public double meanSusceptibleAtStart() {
        return meanSusceptibleAtStart;
    }

    /** @return the share of all cases (pooled over runs) in each band */
    public Map<AgeBand, Double> ageShare() {
        return ageShare;
    }
}
