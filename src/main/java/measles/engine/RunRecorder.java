package measles.engine;

import java.util.EnumMap;
import java.util.Map;
import measles.model.AgeBand;
import measles.model.Person;

/**
 * Observer that turns what happens in a run into counts. Only two facts are
 * needed per case, the day of exposure and the band; everything else (total,
 * peak, duration, age distribution) follows from them. Detected cases are
 * kept as a separate series.
 */
final class RunRecorder implements RunListener {

    private final int[] newCasesPerDay;
    private final int[] detectedPerDay;
    private final Map<AgeBand, Integer> byBand = new EnumMap<>(AgeBand.class);
    private int totalCases;
    private int seedId = Person.NO_INFECTOR;
    private int seedSecondary;

    RunRecorder(int maxDays) {
        newCasesPerDay = new int[maxDays + 1];
        detectedPerDay = new int[maxDays + 1];
        for (AgeBand b : AgeBand.values()) {
            byBand.put(b, 0);
        }
    }

    void setSeed(Person seed) {
        this.seedId = seed.getId();
    }

    @Override
    public void exposed(Person person, double day) {
        newCasesPerDay[(int) day]++;
        byBand.merge(person.getBand(), 1, Integer::sum);
        totalCases++;
        if (seedId != Person.NO_INFECTOR && person.getInfectedBy() == seedId) {
            seedSecondary++;
        }
    }

    @Override
    public void detected(Person person, double day) {
        detectedPerDay[(int) day]++;
    }

    RunResult result(int runIndex, long seed, int susceptibleAtStart, boolean hitCap,
            double threshold, long events) {
        return new RunResult(runIndex, seed, susceptibleAtStart, totalCases, newCasesPerDay,
                detectedPerDay, byBand, seedSecondary, hitCap, threshold, events);
    }
}
