package measles.data;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import measles.model.AgeBand;
import measles.model.ImmunitySource;
import measles.model.SourceMix;

/**
 * One health board's data: people per band and the source mix per band.
 * Immutable once built by the loader.
 */
public final class HealthBoard {

    private final String name;
    private final Map<AgeBand, Integer> population;
    private final Map<AgeBand, SourceMix> mixes;

    public HealthBoard(String name, Map<AgeBand, Integer> population, Map<AgeBand, SourceMix> mixes) {
        if (name == null || population == null || mixes == null) {
            throw new IllegalArgumentException("name, population and mixes are required");
        }
        this.name = name;
        this.population = Collections.unmodifiableMap(new EnumMap<>(population));
        this.mixes = Collections.unmodifiableMap(new EnumMap<>(mixes));
    }

    public String name() {
        return name;
    }

    /** @return people per band, in band order (unmodifiable) */
    public Map<AgeBand, Integer> population() {
        return population;
    }

    /** @return source mix per band, in band order (unmodifiable) */
    public Map<AgeBand, SourceMix> mixes() {
        return mixes;
    }

    public int totalPopulation() {
        int t = 0;
        for (int c : population.values()) {
            t += c;
        }
        return t;
    }

    /**
     * Coverage of at least one dose among 2-24 year olds, weighted by
     * population: a simple summary used to order the boards for the
     * direction check.
     */
    public double childCoverage() {
        double vaccinated = 0;
        double people = 0;
        for (AgeBand b : new AgeBand[] {AgeBand.AGE_2_4, AgeBand.AGE_5_15, AgeBand.AGE_16_24}) {
            SourceMix m = mixes.get(b);
            int n = population.get(b);
            vaccinated += n * (m.proportion(ImmunitySource.ONE_DOSE) + m.proportion(ImmunitySource.TWO_DOSE));
            people += n;
        }
        return people == 0 ? 0 : vaccinated / people;
    }

    @Override
    public String toString() {
        return name;
    }
}
