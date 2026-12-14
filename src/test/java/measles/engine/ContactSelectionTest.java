package measles.engine;

import static org.junit.Assert.*;

import java.util.Random;
import measles.Fixtures;
import measles.data.HealthBoard;
import measles.model.AgeBand;
import measles.model.ContactMatrix;
import measles.model.Person;
import measles.model.SourceMix;
import org.junit.Test;

/** Step 5: contacts follow the matrix, use Poisson counts, and waste picks without redrawing. */
public class ContactSelectionTest {

    private static RunResult runFromSeed(HealthBoard board, ContactMatrix m, double p, AgeBand seedBand,
            long seed, boolean everyoneElseImmune) {
        ScenarioConfig cfg = Fixtures.build(Fixtures.config().transmissionProbability(p)
                .disease(DiseaseParameters.standard().withMaxDays(18)));
        OutbreakRun run = new OutbreakRun(board, m, cfg, new Random(seed), 0, seed);
        run.prepare();
        Person s = run.getPopulation().inBand(seedBand).get(0);
        if (everyoneElseImmune) {
            for (Person x : run.getPopulation().everyone()) {
                if (x != s) {
                    x.setInitialImmunity(true);
                }
            }
        }
        run.seedCase(s);
        return run.runToEnd();
    }

    @Test
    public void infectionsGoOnlyToTheBandsTheMatrixAllows() {
        HealthBoard board = Fixtures.board(2000, SourceMix.allNone());
        ContactMatrix m = Fixtures.onlyContact(AgeBand.AGE_5_15, AgeBand.AGE_30_44, 3.0);
        for (long s = 0; s < 50; s++) {
            RunResult r = runFromSeed(board, m, 1.0, AgeBand.AGE_5_15, s, false);
            int secondary = r.totalCases() - 1;
            assertEquals(secondary, (int) r.ageDistribution().get(AgeBand.AGE_30_44));
        }
    }

    @Test
    public void meanContactsPerDayIsTheMatrixEntry() {
        // p = 1 in a large susceptible band: secondary cases ~ 8 days x 3 contacts = 24.
        HealthBoard board = Fixtures.board(50_000, SourceMix.allNone());
        ContactMatrix m = Fixtures.onlyContact(AgeBand.AGE_16_24, AgeBand.AGE_16_24, 3.0);
        int runs = 400;
        double total = 0;
        for (long s = 0; s < runs; s++) {
            total += runFromSeed(board, m, 1.0, AgeBand.AGE_16_24, s, false).seedSecondaryCases();
        }
        double mean = total / runs;
        // Poisson(24): sd of the mean = sqrt(24/400) = 0.245
        assertEquals(24.0, mean, 1.0);
    }

    @Test
    public void transmissionProbabilityScalesInfections() {
        HealthBoard board = Fixtures.board(50_000, SourceMix.allNone());
        ContactMatrix m = Fixtures.onlyContact(AgeBand.AGE_16_24, AgeBand.AGE_16_24, 3.0);
        int runs = 400;
        double total = 0;
        for (long s = 0; s < runs; s++) {
            total += runFromSeed(board, m, 0.25, AgeBand.AGE_16_24, s, false).seedSecondaryCases();
        }
        assertEquals(6.0, total / runs, 0.6); // 24 x 0.25
    }

    @Test
    public void personNeverInfectsThemself() {
        HealthBoard board = Fixtures.singleBandBoard(AgeBand.AGE_2_4, 1);
        ContactMatrix m = Fixtures.onlyContact(AgeBand.AGE_2_4, AgeBand.AGE_2_4, 8.0);
        RunResult r = runFromSeed(board, m, 1.0, AgeBand.AGE_2_4, 3, false);
        assertEquals(1, r.totalCases());
        assertEquals(0, r.seedSecondaryCases());
    }

    @Test
    public void nonSusceptiblePeopleAreNeverInfected() {
        HealthBoard board = Fixtures.board(100, SourceMix.allNone());
        RunResult r = runFromSeed(board, ContactMatrix.uniform(5.0), 1.0, AgeBand.AGE_5_15, 9, true);
        assertEquals(1, r.totalCases());
    }

    @Test
    public void zeroProbabilityMeansNoSpread() {
        HealthBoard board = Fixtures.board(500, SourceMix.allNone());
        RunResult r = runFromSeed(board, ContactMatrix.uniform(5.0), 0.0, AgeBand.AGE_5_15, 2, false);
        assertEquals(1, r.totalCases());
    }

    @Test
    public void poissonSamplerHasTheRightMeanAndVariance() {
        Random r = new Random(17);
        int n = 200_000;
        double mean = 8.26404620; // the 5-15y -> 5-15y entry
        double sum = 0;
        double sumSq = 0;
        for (int i = 0; i < n; i++) {
            int k = Poisson.sample(mean, r);
            assertTrue(k >= 0);
            sum += k;
            sumSq += (double) k * k;
        }
        double m = sum / n;
        double var = sumSq / n - m * m;
        assertEquals(mean, m, 0.05);
        assertEquals(mean, var, 0.15);
        assertEquals(0, Poisson.sample(0.0, r));
    }

    @Test(expected = IllegalArgumentException.class)
    public void poissonRejectsNegativeMean() {
        Poisson.sample(-1, new Random(1));
    }
}
