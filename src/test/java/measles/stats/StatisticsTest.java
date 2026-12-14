package measles.stats;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/** Hand-worked values for the summary statistics, including the three common traps. */
public class StatisticsTest {

    private static final List<Integer> FIVE = List.of(2, 4, 4, 5, 10);
    private static final List<Integer> SIX = List.of(7, 1, 3, 9, 5, 11);

    @Test
    public void meanUsesFloatingPoint() {
        assertEquals(5.0, Statistics.mean(FIVE), 1e-12);
        assertEquals(1.5, Statistics.mean(List.of(1, 2)), 1e-12); // not 1
    }

    @Test
    public void medianOfOddAndEvenSamples() {
        assertEquals(4.0, Statistics.median(FIVE), 1e-12);
        assertEquals(6.0, Statistics.median(SIX), 1e-12); // (5 + 7) / 2
    }

    @Test
    public void medianDoesNotReorderTheCallersList() {
        List<Integer> data = new ArrayList<>(SIX);
        Statistics.median(data);
        assertEquals(SIX, data);
    }

    @Test
    public void standardDeviationUsesNMinusOne() {
        // mean 5; squared deviations 9,1,1,0,25 = 36; 36 / 4 = 9; sd = 3
        assertEquals(3.0, Statistics.standardDeviation(FIVE), 1e-12);
        assertEquals(0.0, Statistics.standardDeviation(List.of(42)), 0.0);
    }

    @Test
    public void standardDeviationIsStableForLargeOffsets() {
        List<Double> xs = List.of(1e9 + 4, 1e9 + 7, 1e9 + 13, 1e9 + 16);
        assertEquals(Math.sqrt(30.0), Statistics.standardDeviation(xs), 1e-6);
    }

    @Test
    public void minAndMax() {
        assertEquals(1.0, Statistics.min(SIX), 0);
        assertEquals(11.0, Statistics.max(SIX), 0);
    }

    @Test
    public void proportionIsNotIntegerDivision() {
        assertEquals(1.0 / 3, Statistics.proportion(1, 3), 1e-12);
    }

    @Test
    public void wilsonIntervalAtTheEdges() {
        double[] zero = Statistics.wilson95(0, 100);
        assertEquals(0.0, zero[0], 1e-12);
        assertEquals(0.0370, zero[1], 0.0005);
        double[] half = Statistics.wilson95(50, 100);
        assertEquals(0.4038, half[0], 0.0005);
        assertEquals(0.5962, half[1], 0.0005);
    }

    @Test(expected = IllegalArgumentException.class)
    public void emptySampleIsRejected() {
        Statistics.mean(new ArrayList<Integer>());
    }

    @Test(expected = IllegalArgumentException.class)
    public void impossibleProportionIsRejected() {
        Statistics.proportion(5, 4);
    }
}
