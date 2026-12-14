package measles.stats;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Descriptive statistics over a sample. The methods are generic over
 * {@code Collection<? extends Number>}, so the same code serves integer
 * counts and double rates (parametric polymorphism). All arithmetic is in
 * double precision: no integer division.
 */
public final class Statistics {

    /** z for a two-sided 95% interval. */
    public static final double Z95 = 1.959964;

    private Statistics() { }

    public static double mean(Collection<? extends Number> xs) {
        requireNonEmpty(xs);
        double sum = 0;
        for (Number x : xs) {
            sum += x.doubleValue();
        }
        return sum / xs.size();
    }

    /** Median from a sorted copy; the caller's collection is not reordered. */
    public static double median(Collection<? extends Number> xs) {
        requireNonEmpty(xs);
        List<Double> sorted = new ArrayList<>(xs.size());
        for (Number x : xs) {
            sorted.add(x.doubleValue());
        }
        Collections.sort(sorted);
        int n = sorted.size();
        if (n % 2 == 1) {
            return sorted.get(n / 2);
        }
        return (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2.0;
    }

    /**
     * Sample standard deviation with n - 1, in two passes (mean first, then
     * squared deviations). Returns 0 for a single value.
     */
    public static double standardDeviation(Collection<? extends Number> xs) {
        requireNonEmpty(xs);
        if (xs.size() == 1) {
            return 0.0;
        }
        double m = mean(xs);
        double ss = 0;
        for (Number x : xs) {
            double d = x.doubleValue() - m;
            ss += d * d;
        }
        return Math.sqrt(ss / (xs.size() - 1));
    }

    public static double min(Collection<? extends Number> xs) {
        requireNonEmpty(xs);
        double m = Double.POSITIVE_INFINITY;
        for (Number x : xs) {
            m = Math.min(m, x.doubleValue());
        }
        return m;
    }

    public static double max(Collection<? extends Number> xs) {
        requireNonEmpty(xs);
        double m = Double.NEGATIVE_INFINITY;
        for (Number x : xs) {
            m = Math.max(m, x.doubleValue());
        }
        return m;
    }

    /** @return successes / trials as a double */
    public static double proportion(int successes, int trials) {
        if (trials <= 0) {
            throw new IllegalArgumentException("trials must be positive, was " + trials);
        }
        if (successes < 0 || successes > trials) {
            throw new IllegalArgumentException("successes must be in [0, trials], was " + successes);
        }
        return (double) successes / trials;
    }

    /** Wilson score 95% interval for a proportion; well behaved at 0 and 1. */
    public static double[] wilson95(int successes, int trials) {
        double q = proportion(successes, trials);
        double z2 = Z95 * Z95;
        double denom = 1 + z2 / trials;
        double centre = (q + z2 / (2.0 * trials)) / denom;
        double half = Z95 * Math.sqrt(q * (1 - q) / trials + z2 / (4.0 * trials * trials)) / denom;
        return new double[] {Math.max(0, centre - half), Math.min(1, centre + half)};
    }

    /** Normal-approximation 95% interval for a mean: mean +/- z * sd / sqrt(n). */
    public static double[] meanInterval95(Collection<? extends Number> xs) {
        double m = mean(xs);
        double half = Z95 * standardDeviation(xs) / Math.sqrt(xs.size());
        return new double[] {m - half, m + half};
    }

    private static void requireNonEmpty(Collection<? extends Number> xs) {
        if (xs == null || xs.isEmpty()) {
            throw new IllegalArgumentException("statistics need at least one value");
        }
    }
}
