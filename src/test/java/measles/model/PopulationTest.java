package measles.model;

import static org.junit.Assert.*;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import org.junit.Test;

/** Building the population and choosing contacts uniformly within a band. */
public class PopulationTest {

    private static Map<AgeBand, Integer> counts() {
        Map<AgeBand, Integer> c = new EnumMap<>(AgeBand.class);
        int k = 1;
        for (AgeBand b : AgeBand.values()) {
            c.put(b, 10 * k++);
        }
        return c;
    }

    @Test
    public void buildsOnePersonPerHeadInEachBand() {
        Population pop = Population.build(counts());
        assertEquals(450, pop.size());
        assertEquals(10, pop.sizeOf(AgeBand.AGE_0_1));
        assertEquals(90, pop.sizeOf(AgeBand.AGE_65_PLUS));
        for (AgeBand b : AgeBand.values()) {
            for (Person p : pop.inBand(b)) {
                assertEquals(b, p.getBand());
                assertSame(p, pop.byId(p.getId()));
            }
        }
    }

    @Test
    public void everyoneStartsSusceptibleWithNoSource() {
        Population pop = Population.build(counts());
        assertEquals(pop.size(), pop.countSusceptible());
    }

    @Test
    public void randomMemberIsUniformWithinTheBand() {
        Population pop = Population.build(counts());
        Random r = new Random(4);
        int[] hits = new int[pop.size()];
        int draws = 200_000;
        for (int i = 0; i < draws; i++) {
            Person p = pop.randomMember(AgeBand.AGE_5_15, r);
            assertEquals(AgeBand.AGE_5_15, p.getBand());
            hits[p.getId()]++;
        }
        double expected = draws / 30.0;
        for (Person p : pop.inBand(AgeBand.AGE_5_15)) {
            assertEquals(expected, hits[p.getId()], 5 * Math.sqrt(expected));
        }
    }

    @Test
    public void emptyBandGivesNoMember() {
        Map<AgeBand, Integer> c = counts();
        c.put(AgeBand.AGE_2_4, 0);
        assertNull(Population.build(c).randomMember(AgeBand.AGE_2_4, new Random(1)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void missingBandIsRejected() {
        Map<AgeBand, Integer> c = counts();
        c.remove(AgeBand.AGE_25_29);
        Population.build(c);
    }

    @Test(expected = UnsupportedOperationException.class)
    public void listsAreReadOnly() {
        Population.build(counts()).everyone().clear();
    }
}
