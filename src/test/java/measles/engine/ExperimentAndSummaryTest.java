package measles.engine;

import static org.junit.Assert.*;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import measles.data.DataPack;
import measles.data.DataPackLoader;
import measles.model.AgeBand;
import measles.model.EffectivenessSet;
import org.junit.BeforeClass;
import org.junit.Test;

/** Step 9 and 10: repeated runs, seeds, parallel runs, summary statistics, configuration checks. */
public class ExperimentAndSummaryTest {

    private static DataPack data;

    @BeforeClass
    public static void loadData() throws Exception {
        data = new DataPackLoader().load(Paths.get("data"));
    }

    private static ScenarioConfig powys(int runs) throws InvalidConfigurationException {
        return ScenarioConfig.builder().healthBoard("Powys").runs(runs).baseSeed(500).build();
    }

    @Test
    public void runIUsesSeedBasePlusI() throws Exception {
        ExperimentResult r = new Experiment(data, powys(4)).run(null);
        for (int i = 0; i < 4; i++) {
            assertEquals(500 + i, r.runs().get(i).seed());
            assertEquals(i, r.runs().get(i).runIndex());
        }
    }

    @Test
    public void parallelRunsGiveExactlyTheSequentialResults() throws Exception {
        ExperimentResult seq = new Experiment(data, powys(6)).run(null);
        ExperimentResult par = new Experiment(data, powys(6)).runParallel(null, 3);
        for (int i = 0; i < 6; i++) {
            assertArrayEquals(seq.runs().get(i).newCasesPerDay(), par.runs().get(i).newCasesPerDay());
        }
        assertEquals(seq.summary().meanCases(), par.summary().meanCases(), 0.0);
    }

    @Test
    public void listenerHearsEveryRun() throws Exception {
        List<Integer> seen = new ArrayList<>();
        new Experiment(data, powys(5)).run((done, total, r) -> {
            assertEquals(5, total);
            seen.add(done);
        });
        assertEquals(List.of(1, 2, 3, 4, 5), seen);
    }

    @Test(expected = InvalidConfigurationException.class)
    public void unknownBoardIsRejected() throws Exception {
        new Experiment(data, ScenarioConfig.builder().healthBoard("Atlantis").build());
    }

    @Test(expected = InvalidConfigurationException.class)
    public void pAboveOneIsRejected() throws Exception {
        ScenarioConfig.builder().healthBoard("Powys").transmissionProbability(1.5).build();
    }

    @Test(expected = InvalidConfigurationException.class)
    public void pNaNIsRejected() throws Exception {
        ScenarioConfig.builder().healthBoard("Powys").transmissionProbability(Double.NaN).build();
    }

    @Test(expected = InvalidConfigurationException.class)
    public void zeroRunsIsRejected() throws Exception {
        ScenarioConfig.builder().healthBoard("Powys").runs(0).build();
    }

    @Test(expected = InvalidConfigurationException.class)
    public void negativeCoverageIsRejected() throws Exception {
        ScenarioConfig.builder().healthBoard("Powys").catchUp(true).catchUpCoverage(-0.1).build();
    }

    @Test(expected = InvalidConfigurationException.class)
    public void missingBoardIsRejected() throws Exception {
        ScenarioConfig.builder().build();
    }

    @Test
    public void configCreatesFreshInterventionsEachTime() throws Exception {
        ScenarioConfig c = ScenarioConfig.builder().healthBoard("Powys").catchUp(true).caseIsolation(true)
                .effectiveness(EffectivenessSet.B).build();
        assertEquals(2, c.createInterventions().size());
        assertNotSame(c.createInterventions().get(0), c.createInterventions().get(0));
    }

    // ----- Summary, with hand-worked values ----------------------------------

    private static RunResult result(int index, int susceptible, int[] daily, boolean cap) {
        Map<AgeBand, Integer> ages = new EnumMap<>(AgeBand.class);
        int total = 0;
        for (int d : daily) {
            total += d;
        }
        for (AgeBand b : AgeBand.values()) {
            ages.put(b, 0);
        }
        ages.put(AgeBand.AGE_5_15, total);
        return new RunResult(index, index, susceptible, total, daily, new int[daily.length], ages, 0, cap, 0.05, 0);
    }

    @Test
    public void summaryStatisticsMatchHandCalculation() {
        // Totals 1, 3, 10, 50 of 100 susceptibles: outbreaks are the runs with >= 5 cases.
        List<RunResult> rs = List.of(
                result(0, 100, new int[] {1, 0, 0}, false),
                result(1, 100, new int[] {1, 2, 0}, false),
                result(2, 100, new int[] {1, 4, 5}, false),
                result(3, 100, new int[] {1, 9, 40}, true));
        Summary s = Summary.of(rs);
        assertEquals(16.0, s.meanCases(), 1e-12);
        assertEquals(6.5, s.medianCases(), 1e-12);               // (3 + 10) / 2
        assertEquals(Math.sqrt(1586.0 / 3), s.sdCases(), 1e-9);  // squared deviations 225+169+36+1156
        assertEquals(1.0, s.minCases(), 0);
        assertEquals(50.0, s.maxCases(), 0);
        assertEquals(0.5, s.outbreakProportion(), 1e-12);
        assertEquals(0.25, s.capProportion(), 1e-12);
        assertEquals(1.5, s.medianPeakDay(), 1e-12);             // peak days 0, 1, 2, 2
        assertEquals(1.0, s.ageShare().get(AgeBand.AGE_5_15), 1e-12);
    }

    @Test
    public void attackRateThresholdIsInclusiveAndUsesDoubles() {
        assertTrue(result(0, 100, new int[] {5}, false).isOutbreak());   // 5/100 = 0.05
        assertFalse(result(0, 100, new int[] {4}, false).isOutbreak());
        assertEquals(0.04, result(0, 100, new int[] {4}, false).attackRate(), 1e-12);
        assertEquals(0.0, result(0, 0, new int[] {1}, false).attackRate(), 0);
    }

    @Test
    public void peakDayIsTheFirstDayOfTheMaximum() {
        RunResult r = result(0, 100, new int[] {1, 0, 3, 2, 3, 0}, false);
        assertEquals(3, r.peakDailyCases());
        assertEquals(2, r.peakDay());
        assertEquals(4, r.duration());
    }

    @Test(expected = IllegalArgumentException.class)
    public void summaryNeedsAtLeastOneRun() {
        Summary.of(new ArrayList<>());
    }

    @Test
    public void resultsAreImmutable() {
        int[] daily = {1, 2};
        RunResult r = result(0, 10, daily, false);
        daily[0] = 99;
        r.newCasesPerDay()[1] = 99;
        assertArrayEquals(new int[] {1, 2}, r.newCasesPerDay());
    }
}
