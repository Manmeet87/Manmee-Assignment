package measles;

import java.util.EnumMap;
import java.util.Map;
import measles.data.HealthBoard;
import measles.engine.DiseaseParameters;
import measles.engine.InvalidConfigurationException;
import measles.engine.ScenarioConfig;
import measles.model.AgeBand;
import measles.model.ContactMatrix;
import measles.model.SourceMix;

/** Small, hand-made inputs shared by the tests. */
public final class Fixtures {

    private Fixtures() { }

    /** A board with the same number of people in every band and one mix for all bands. */
    public static HealthBoard board(int perBand, SourceMix mix) {
        Map<AgeBand, Integer> pop = new EnumMap<>(AgeBand.class);
        Map<AgeBand, SourceMix> mixes = new EnumMap<>(AgeBand.class);
        for (AgeBand b : AgeBand.values()) {
            pop.put(b, perBand);
            mixes.put(b, mix);
        }
        return new HealthBoard("Testshire", pop, mixes);
    }

    /** A board where only one band has people. */
    public static HealthBoard singleBandBoard(AgeBand band, int people) {
        Map<AgeBand, Integer> pop = new EnumMap<>(AgeBand.class);
        Map<AgeBand, SourceMix> mixes = new EnumMap<>(AgeBand.class);
        for (AgeBand b : AgeBand.values()) {
            pop.put(b, b == band ? people : 0);
            mixes.put(b, SourceMix.allNone());
        }
        return new HealthBoard("Onebandshire", pop, mixes);
    }

    /** A matrix whose only non-zero entry is [from][to] = rate. */
    public static ContactMatrix onlyContact(AgeBand from, AgeBand to, double rate) {
        int n = AgeBand.values().length;
        double[][] r = new double[n][n];
        r[from.ordinal()][to.ordinal()] = rate;
        return new ContactMatrix(r);
    }

    public static ScenarioConfig.Builder config() {
        return ScenarioConfig.builder().healthBoard("Testshire").runs(1).baseSeed(1);
    }

    public static ScenarioConfig build(ScenarioConfig.Builder b) {
        try {
            return b.build();
        } catch (InvalidConfigurationException e) {
            throw new AssertionError(e);
        }
    }

    public static DiseaseParameters standard() {
        return DiseaseParameters.standard();
    }
}
