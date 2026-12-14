package measles.engine;

import static org.junit.Assert.*;

import java.nio.file.Paths;
import measles.data.DataPack;
import measles.data.DataPackLoader;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * The two model checks of the brief, as automated tests on the real data.
 * These are slower (several seconds) because they run the full model.
 */
public class ModelCheckTest {

    private static DataPack data;

    @BeforeClass
    public static void loadData() throws Exception {
        data = new DataPackLoader().load(Paths.get("data"));
    }

    @Test
    public void check1RealisedRAtTheCalibratedPIsInsideTolerance() throws Exception {
        ScenarioConfig c = ScenarioConfig.builder().healthBoard("Cardiff and Vale UHB").runs(200)
                .baseSeed(7000).transmissionProbability(0.162).build();
        ReproductionCheck.Result r = new ReproductionCheck(data, c).run(null);
        assertTrue("R = " + r.realisedR(), r.withinTolerance());
        assertEquals(200, r.runs());
    }

    @Test
    public void check1ForcesFullySusceptibleModeAndNoInterventions() throws Exception {
        ScenarioConfig c = ScenarioConfig.builder().healthBoard("Powys").runs(20).transmissionProbability(0.0)
                .caseIsolation(true).catchUp(true).build();
        ReproductionCheck.Result r = new ReproductionCheck(data, c).run(null);
        assertEquals(0.0, r.realisedR(), 0.0); // p = 0: the seed infects nobody
    }

    @Test
    public void check1RIsProportionalToP() throws Exception {
        double r1 = rAt(0.10);
        double r2 = rAt(0.20);
        assertEquals(2.0, r2 / r1, 0.25);
    }

    private static double rAt(double p) throws Exception {
        ScenarioConfig c = ScenarioConfig.builder().healthBoard("Powys").runs(300).baseSeed(1)
                .transmissionProbability(p).build();
        return new ReproductionCheck(data, c).run(null).realisedR();
    }

    @Test
    public void check2NoTransmissionMeansNoOutbreaks() throws Exception {
        ScenarioConfig c = ScenarioConfig.builder().healthBoard("Powys").runs(10).transmissionProbability(0.0).build();
        Summary s = new Experiment(data, c).run(null).summary();
        assertEquals(0.0, s.outbreakProportion(), 0.0);
        assertEquals(1.0, s.meanCases(), 0.0);
    }

    @Test
    public void check2FullySusceptiblePopulationAlwaysHasAnOutbreak() throws Exception {
        ScenarioConfig c = ScenarioConfig.builder().healthBoard("Powys").runs(3).transmissionProbability(0.16)
                .fullySusceptible(true).disease(DiseaseParameters.standard().withMaxDays(60)).build();
        Summary s = new Experiment(data, c).run(null).summary();
        assertEquals(1.0, s.outbreakProportion(), 0.0);
    }
}
