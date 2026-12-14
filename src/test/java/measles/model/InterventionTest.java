package measles.model;

import static org.junit.Assert.*;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import org.junit.Test;

/** The two interventions as units: catch-up vaccination and case isolation. */
public class InterventionTest {

    private static Population populationWith(Map<AgeBand, SourceMix> mixes, int perBand, long seed) {
        Map<AgeBand, Integer> c = new EnumMap<>(AgeBand.class);
        for (AgeBand b : AgeBand.values()) {
            c.put(b, perBand);
        }
        Population pop = Population.build(c);
        new ImmunityAssigner(EffectivenessSet.A, new Random(seed)).assign(pop, mixes, false);
        return pop;
    }

    private static Map<AgeBand, SourceMix> all(SourceMix m) {
        Map<AgeBand, SourceMix> mixes = new EnumMap<>(AgeBand.class);
        for (AgeBand b : AgeBand.values()) {
            mixes.put(b, m);
        }
        return mixes;
    }

    @Test
    public void fullCoverageRaisesEveryEligiblePersonOneDoseButSkipsInfants() {
        Population pop = populationWith(all(SourceMix.fromPercentages(50, 50, 0, 0)), 400, 1);
        int infantsNone = pop.countBySource(AgeBand.AGE_0_1).get(ImmunitySource.NONE);
        int teenNone = pop.countBySource(AgeBand.AGE_16_24).get(ImmunitySource.NONE);
        int teenOne = pop.countBySource(AgeBand.AGE_16_24).get(ImmunitySource.ONE_DOSE);
        Random rng = new Random(2);
        CatchUpVaccination cu = new CatchUpVaccination(1.0);
        cu.beforeSeeding(pop, new ImmunityAssigner(EffectivenessSet.A, rng), rng);
        assertEquals(infantsNone, (int) pop.countBySource(AgeBand.AGE_0_1).get(ImmunitySource.NONE));
        assertEquals(0, (int) pop.countBySource(AgeBand.AGE_16_24).get(ImmunitySource.NONE));
        assertEquals(teenNone, (int) pop.countBySource(AgeBand.AGE_16_24).get(ImmunitySource.ONE_DOSE));
        assertEquals(teenOne, (int) pop.countBySource(AgeBand.AGE_16_24).get(ImmunitySource.TWO_DOSE));
        assertEquals(8 * 400, cu.getDosesGiven());
    }

    @Test
    public void zeroCoverageChangesNothing() {
        Population pop = populationWith(all(SourceMix.fromPercentages(50, 50, 0, 0)), 300, 4);
        int before = pop.countSusceptible();
        Random rng = new Random(5);
        new CatchUpVaccination(0.0).beforeSeeding(pop, new ImmunityAssigner(EffectivenessSet.A, rng), rng);
        assertEquals(before, pop.countSusceptible());
    }

    @Test
    public void immunePeopleStayImmuneAndSusceptiblesAreRedrawn() {
        // Everyone NONE -> all susceptible; full catch-up gives one dose (94.7% under set A).
        Population pop = populationWith(all(SourceMix.allNone()), 20_000, 6);
        Random rng = new Random(7);
        new CatchUpVaccination(1.0).beforeSeeding(pop, new ImmunityAssigner(EffectivenessSet.A, rng), rng);
        int eligible = 8 * 20_000;
        int stillSusceptible = pop.countSusceptible() - 20_000; // minus the untouched infants
        assertEquals(1 - 0.947, stillSusceptible / (double) eligible, 0.004);
    }

    @Test
    public void partialCoverageSelectsAboutThatProportion() {
        Population pop = populationWith(all(SourceMix.allNone()), 10_000, 8);
        Random rng = new Random(9);
        CatchUpVaccination cu = new CatchUpVaccination(0.3);
        cu.beforeSeeding(pop, new ImmunityAssigner(EffectivenessSet.A, rng), rng);
        assertEquals(0.3, cu.getDosesGiven() / (8.0 * 10_000), 0.01);
    }

    @Test(expected = IllegalArgumentException.class)
    public void coverageAboveOneIsRejected() {
        new CatchUpVaccination(1.2);
    }

    @Test
    public void isolationBlocksContactsOnlyAfterTheRash() {
        CaseIsolation iso = new CaseIsolation();
        Person p = new Person(0, AgeBand.AGE_5_15);
        p.expose(Person.NO_INFECTOR, 0);
        p.moveTo(DiseaseState.INFECTIOUS_PRERASH);
        assertTrue(iso.allowsContact(p));
        p.moveTo(DiseaseState.INFECTIOUS_RASH);
        assertFalse(iso.allowsContact(p));
    }
}
