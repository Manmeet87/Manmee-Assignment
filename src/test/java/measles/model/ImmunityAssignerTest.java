package measles.model;

import static org.junit.Assert.*;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import org.junit.Test;

/**
 * Sources are assigned in the proportions of vaccination.csv, and immunity is
 * conferred at the stated effectiveness. With n draws a proportion q has a
 * standard error sqrt(q(1-q)/n); tolerances are about 4 standard errors, so a
 * correct implementation fails less than once in ten thousand runs.
 */
public class ImmunityAssignerTest {

    private static final int N = 200_000;

    private static Population population(int perBand) {
        Map<AgeBand, Integer> c = new EnumMap<>(AgeBand.class);
        for (AgeBand b : AgeBand.values()) {
            c.put(b, perBand);
        }
        return Population.build(c);
    }

    private static Map<AgeBand, SourceMix> sameMix(SourceMix m) {
        Map<AgeBand, SourceMix> mixes = new EnumMap<>(AgeBand.class);
        for (AgeBand b : AgeBand.values()) {
            mixes.put(b, m);
        }
        return mixes;
    }

    @Test
    public void sourcesFollowTheCsvProportions() {
        // Cardiff and Vale 5-15y: 6.8 / 6.1 / 87.1 / 0
        SourceMix mix = SourceMix.fromPercentages(6.8, 6.1, 87.1, 0.0);
        Population pop = population(N / 9);
        new ImmunityAssigner(EffectivenessSet.A, new Random(11)).assign(pop, sameMix(mix), false);
        int[] count = new int[4];
        for (Person p : pop.everyone()) {
            count[p.getSource().ordinal()]++;
        }
        double n = pop.size();
        assertEquals(0.068, count[0] / n, 0.003);
        assertEquals(0.061, count[1] / n, 0.003);
        assertEquals(0.871, count[2] / n, 0.003);
        assertEquals(0, count[3]);
    }

    @Test
    public void eachBandUsesItsOwnMix() {
        Map<AgeBand, SourceMix> mixes = sameMix(SourceMix.fromPercentages(0, 0, 0, 100));
        mixes.put(AgeBand.AGE_0_1, SourceMix.fromPercentages(100, 0, 0, 0));
        Population pop = population(1000);
        new ImmunityAssigner(EffectivenessSet.A, new Random(3)).assign(pop, mixes, false);
        assertEquals(Integer.valueOf(1000), pop.countBySource(AgeBand.AGE_0_1).get(ImmunitySource.NONE));
        assertEquals(Integer.valueOf(1000), pop.countBySource(AgeBand.AGE_65_PLUS).get(ImmunitySource.NATURAL));
    }

    @Test
    public void twoDosesProtectAtSetAEffectiveness() {
        assertProtectedShare(EffectivenessSet.A, SourceMix.fromPercentages(0, 0, 100, 0), AgeBand.AGE_5_15, 0.995);
    }

    @Test
    public void oneDoseProtectsAtSetBEffectiveness() {
        assertProtectedShare(EffectivenessSet.B, SourceMix.fromPercentages(0, 100, 0, 0), AgeBand.AGE_2_4, 0.920);
    }

    @Test
    public void twoDosesProtectAtSetBEffectiveness() {
        assertProtectedShare(EffectivenessSet.B, SourceMix.fromPercentages(0, 0, 100, 0), AgeBand.AGE_16_24, 0.941);
    }

    @Test
    public void naturalImmunityDependsOnAge() {
        assertProtectedShare(EffectivenessSet.A, SourceMix.fromPercentages(0, 0, 0, 100), AgeBand.AGE_30_44, 0.90);
        assertProtectedShare(EffectivenessSet.A, SourceMix.fromPercentages(0, 0, 0, 100), AgeBand.AGE_65_PLUS, 0.99);
    }

    @Test
    public void noneNeverProtects() {
        assertProtectedShare(EffectivenessSet.A, SourceMix.allNone(), AgeBand.AGE_25_29, 0.0);
    }

    private void assertProtectedShare(ImmunityEffectiveness set, SourceMix mix, AgeBand band, double expected) {
        Map<AgeBand, Integer> c = new EnumMap<>(AgeBand.class);
        for (AgeBand b : AgeBand.values()) {
            c.put(b, b == band ? N : 0);
        }
        Population pop = Population.build(c);
        new ImmunityAssigner(set, new Random(99)).assign(pop, sameMix(mix), false);
        int immune = 0;
        for (Person p : pop.everyone()) {
            if (p.getState() == DiseaseState.RECOVERED) {
                immune++;
            }
        }
        double se = Math.sqrt(expected * (1 - expected) / N);
        assertEquals(set.displayName() + " " + band, expected, immune / (double) N, Math.max(4 * se, 1e-9));
    }

    @Test
    public void fullySusceptibleModeForcesEveryoneToNone() {
        Population pop = population(500);
        new ImmunityAssigner(EffectivenessSet.A, new Random(5))
                .assign(pop, sameMix(SourceMix.fromPercentages(0, 0, 0, 100)), true);
        for (Person p : pop.everyone()) {
            assertEquals(ImmunitySource.NONE, p.getSource());
            assertTrue(p.isSusceptible());
        }
    }

    @Test
    public void sameSeedSameAssignment() {
        SourceMix mix = SourceMix.fromPercentages(10, 20, 60, 10);
        Population a = population(300);
        Population b = population(300);
        new ImmunityAssigner(EffectivenessSet.B, new Random(42)).assign(a, sameMix(mix), false);
        new ImmunityAssigner(EffectivenessSet.B, new Random(42)).assign(b, sameMix(mix), false);
        for (int i = 0; i < a.size(); i++) {
            assertEquals(a.byId(i).getSource(), b.byId(i).getSource());
            assertEquals(a.byId(i).getState(), b.byId(i).getState());
        }
    }
}
