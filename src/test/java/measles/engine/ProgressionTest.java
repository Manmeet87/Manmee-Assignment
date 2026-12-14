package measles.engine;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import measles.Fixtures;
import measles.data.HealthBoard;
import measles.model.AgeBand;
import measles.model.ContactMatrix;
import measles.model.DiseaseState;
import measles.model.Person;
import measles.model.SourceMix;
import org.junit.Test;

/**
 * Step 4: each of the four transitions happens, in order, on the exact day,
 * none is skipped, and detection happens only on entering INFECTIOUS_RASH.
 */
public class ProgressionTest {

    /** Records every state change and detection of one person. */
    static final class Trace implements RunListener {
        final int id;
        final List<String> steps = new ArrayList<>();

        Trace(int id) {
            this.id = id;
        }

        @Override
        public void stateChanged(Person p, DiseaseState s, double day) {
            if (p.getId() == id) {
                steps.add(s + "@" + (int) day);
            }
        }

        @Override
        public void detected(Person p, double day) {
            if (p.getId() == id) {
                assertEquals("detected outside the rash state", DiseaseState.INFECTIOUS_RASH, p.getState());
                steps.add("DETECTED@" + (int) day);
            }
        }
    }

    private static OutbreakRun isolatedRun(long seed, ScenarioConfig cfg) {
        HealthBoard board = Fixtures.board(20, SourceMix.allNone());
        ContactMatrix none = ContactMatrix.uniform(0.0); // nobody meets anybody
        return new OutbreakRun(board, none, cfg, new Random(seed), 0, seed);
    }

    @Test
    public void transitionsHappenInOrderOnTheExactDays() {
        ScenarioConfig cfg = Fixtures.build(Fixtures.config());
        OutbreakRun run = isolatedRun(1, cfg);
        run.prepare();
        Person seed = run.getPopulation().inBand(AgeBand.AGE_5_15).get(0);
        Trace t = new Trace(seed.getId());
        run.addListener(t);
        run.seedCase(seed);
        RunResult r = run.runToEnd();
        List<String> withoutDetection = new ArrayList<>(t.steps);
        withoutDetection.removeIf(s -> s.startsWith("DETECTED"));
        assertEquals(List.of("EXPOSED@0", "INFECTIOUS_PRERASH@10", "INFECTIOUS_RASH@14", "RECOVERED@18"),
                withoutDetection);
        assertEquals(DiseaseState.RECOVERED, seed.getState());
        assertEquals(1, r.totalCases());
        assertFalse(r.hitCap());
    }

    @Test
    public void detectionIsOnlyEverOnTheRashDayAndAtAbout60Percent() {
        ScenarioConfig cfg = Fixtures.build(Fixtures.config());
        int runs = 3000;
        int detected = 0;
        for (int s = 0; s < runs; s++) {
            OutbreakRun run = isolatedRun(s, cfg);
            run.prepare();
            Person seed = run.getPopulation().byId(0);
            Trace t = new Trace(seed.getId());
            run.addListener(t);
            run.seedCase(seed);
            RunResult r = run.runToEnd();
            int[] perDay = r.detectedPerDay();
            for (int d = 0; d < perDay.length; d++) {
                if (d != 14) {
                    assertEquals("detection on day " + d, 0, perDay[d]);
                }
            }
            detected += perDay[14];
            if (perDay[14] == 1) {
                int rash = t.steps.indexOf("INFECTIOUS_RASH@14");
                int det = t.steps.indexOf("DETECTED@14");
                assertTrue("detection before rash", rash >= 0 && det > rash);
            }
        }
        double se = Math.sqrt(0.6 * 0.4 / runs);
        assertEquals(0.60, detected / (double) runs, 4 * se);
    }

    @Test(expected = IllegalArgumentException.class)
    public void immunePersonCannotBeTheSeed() {
        OutbreakRun run = isolatedRun(1, Fixtures.build(Fixtures.config()));
        run.prepare();
        Person p = run.getPopulation().byId(3);
        p.setInitialImmunity(true);
        run.seedCase(p);
    }

    @Test(expected = IllegalStateException.class)
    public void cannotSeedBeforePreparing() {
        isolatedRun(1, Fixtures.build(Fixtures.config())).seedRandomCase();
    }
}
