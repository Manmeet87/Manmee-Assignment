package measles.engine;

import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.Random;
import measles.Fixtures;
import measles.data.HealthBoard;
import measles.model.AgeBand;
import measles.model.ContactMatrix;
import measles.model.Person;
import measles.model.SourceMix;
import org.junit.Test;

/** Whole runs: reproducibility, consistent records, stopping rule, cap, interventions. */
public class OutbreakRunTest {

    private static final HealthBoard BOARD = Fixtures.board(3000, SourceMix.fromPercentages(30, 20, 30, 20));
    private static final ContactMatrix M = ContactMatrix.uniform(1.2);

    private static RunResult run(ScenarioConfig cfg, long seed) {
        return new OutbreakRun(BOARD, M, cfg, new Random(seed), 0, seed).execute();
    }

    private static ScenarioConfig cfg(double p) {
        return Fixtures.build(Fixtures.config().transmissionProbability(p));
    }

    @Test
    public void sameSeedGivesAnIdenticalRun() {
        RunResult a = run(cfg(0.2), 77);
        RunResult b = run(cfg(0.2), 77);
        assertEquals(a.totalCases(), b.totalCases());
        assertArrayEquals(a.newCasesPerDay(), b.newCasesPerDay());
        assertArrayEquals(a.detectedPerDay(), b.detectedPerDay());
        assertEquals(a.ageDistribution(), b.ageDistribution());
    }

    @Test
    public void differentSeedsGiveDifferentRuns() {
        int distinct = (int) java.util.stream.LongStream.range(0, 10)
                .map(s -> run(cfg(0.2), s).totalCases()).distinct().count();
        assertTrue("only " + distinct + " distinct totals in 10 runs", distinct > 3);
    }

    @Test
    public void recordsAreConsistent() {
        for (long s = 0; s < 20; s++) {
            RunResult r = run(cfg(0.2), s);
            assertEquals(r.totalCases(), Arrays.stream(r.newCasesPerDay()).sum());
            assertEquals(r.totalCases(), r.ageDistribution().values().stream().mapToInt(Integer::intValue).sum());
            assertTrue(r.totalDetected() <= r.totalCases());
            assertTrue(r.peakDailyCases() >= 1);
            assertEquals(r.peakDailyCases(), r.newCasesPerDay()[r.peakDay()]);
            assertEquals((double) r.totalCases() / r.susceptibleAtStart(), r.attackRate(), 1e-12);
        }
    }

    @Test
    public void runEndsWhenTheQueueIsEmptyNotWhenNobodyIsInfectious() {
        // With p = 0 the seed is the only case: it is not infectious for the first
        // ten days, yet the run must continue until it recovers on day 18.
        OutbreakRun run = new OutbreakRun(BOARD, M, cfg(0.0), new Random(1), 0, 1);
        run.prepare();
        run.seedRandomCase();
        RunResult r = run.runToEnd();
        assertEquals(measles.model.DiseaseState.RECOVERED, run.getSeedCase().getState());
        assertFalse(r.hitCap());
        assertEquals(11, r.eventsExecuted()); // 3 state changes + 8 contact days
        assertEquals(0, r.duration());
    }

    @Test
    public void runStopsAtTheCapAndSaysSo() {
        ScenarioConfig capped = Fixtures.build(Fixtures.config().transmissionProbability(0.3)
                .disease(DiseaseParameters.standard().withMaxDays(25)));
        boolean anyCapped = false;
        for (long s = 0; s < 10 && !anyCapped; s++) {
            RunResult r = run(capped, s);
            assertTrue(r.duration() <= 25);
            anyCapped = r.hitCap();
        }
        assertTrue("a spreading run should reach a 25-day cap", anyCapped);
    }

    @Test
    public void isolationStopsTransmissionAfterTheRash() {
        // Seed's direct infections are dated 10-13 (pre-rash) or 14-17 (rash).
        ScenarioConfig iso = Fixtures.build(Fixtures.config().transmissionProbability(0.3).caseIsolation(true));
        ScenarioConfig noIso = Fixtures.build(Fixtures.config().transmissionProbability(0.3));
        int rashDayInfectionsWithIsolation = 0;
        int rashDayInfectionsWithout = 0;
        for (long s = 0; s < 60; s++) {
            rashDayInfectionsWithIsolation += seedInfectionsOnRashDays(iso, s);
            rashDayInfectionsWithout += seedInfectionsOnRashDays(noIso, s);
        }
        assertEquals(0, rashDayInfectionsWithIsolation);
        assertTrue(rashDayInfectionsWithout > 0);
    }

    private static int seedInfectionsOnRashDays(ScenarioConfig cfg, long seed) {
        OutbreakRun run = new OutbreakRun(BOARD, M, cfg, new Random(seed), 0, seed);
        run.prepare();
        Person s = run.seedRandomCase();
        run.runToEnd();
        int n = 0;
        for (Person p : run.getPopulation().everyone()) {
            if (p.getInfectedBy() == s.getId() && p.getDayExposed() >= 14) {
                n++;
            }
        }
        return n;
    }

    @Test
    public void outbreakDenominatorIsRecordedBeforeCatchUp() {
        ScenarioConfig off = cfg(0.2);
        ScenarioConfig on = Fixtures.build(Fixtures.config().transmissionProbability(0.2)
                .catchUp(true).catchUpCoverage(1.0));
        OutbreakRun a = new OutbreakRun(BOARD, M, off, new Random(5), 0, 5);
        OutbreakRun b = new OutbreakRun(BOARD, M, on, new Random(5), 0, 5);
        a.prepare();
        b.prepare();
        assertEquals(a.getSusceptibleAtStart(), b.getSusceptibleAtStart());
        assertTrue(b.getPopulation().countSusceptible() < a.getPopulation().countSusceptible());
    }

    @Test
    public void seedSecondaryCasesCountOnlyDirectInfections() {
        ScenarioConfig full = Fixtures.build(Fixtures.config().transmissionProbability(0.3).fullySusceptible(true));
        OutbreakRun run = new OutbreakRun(BOARD, M, full, new Random(8), 0, 8);
        run.prepare();
        Person s = run.seedRandomCase();
        RunResult r = run.runToEnd();
        int direct = 0;
        for (Person p : run.getPopulation().everyone()) {
            if (p.getInfectedBy() == s.getId()) {
                direct++;
            }
        }
        assertEquals(direct, r.seedSecondaryCases());
        assertTrue("downstream chain should be larger", r.totalCases() > direct + 1);
    }

    @Test
    public void truncatingAtTheSeedsRecoveryDoesNotChangeTheDirectCount() {
        ScenarioConfig full = Fixtures.build(Fixtures.config().transmissionProbability(0.15).fullySusceptible(true));
        ScenarioConfig cut = Fixtures.build(full.toBuilder().disease(DiseaseParameters.standard().withMaxDays(18)));
        for (long s = 0; s < 25; s++) {
            assertEquals("seed " + s, run(full, s).seedSecondaryCases(), run(cut, s).seedSecondaryCases());
        }
    }

    @Test
    public void bandsWithNobodyInThemAreSkipped() {
        HealthBoard one = Fixtures.singleBandBoard(AgeBand.AGE_5_15, 2000);
        ScenarioConfig c = cfg(0.2);
        RunResult r = new OutbreakRun(one, ContactMatrix.uniform(1.0), c, new Random(3), 0, 3).execute();
        assertEquals(r.totalCases(), (int) r.ageDistribution().get(AgeBand.AGE_5_15));
    }
}
