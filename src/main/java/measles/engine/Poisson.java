package measles.engine;

import java.util.Random;

/**
 * Poisson random numbers by Knuth's multiplication method, as given in the
 * coding guidance. Suitable for the small means in the contact matrix
 * (at most about 8.3); the number of uniform draws grows with the mean.
 */
public final class Poisson {

    /** Above this mean exp(-mean) underflows towards zero and the method degrades. */
    public static final double MAX_MEAN = 700;

    private Poisson() { }

    /**
     * @param mean the mean, zero or more
     * @param rng  the run's random number generator
     * @return a Poisson-distributed count
     * @throws IllegalArgumentException if the mean is negative, NaN or too large
     */
    public static int sample(double mean, Random rng) {
        if (Double.isNaN(mean) || mean < 0 || mean > MAX_MEAN) {
            throw new IllegalArgumentException("Poisson mean must be in [0, " + MAX_MEAN + "], was " + mean);
        }
        if (mean == 0) {
            return 0;
        }
        double limit = Math.exp(-mean);
        double product = 1.0;
        int count = 0;
        do {
            count++;
            product *= rng.nextDouble();
        } while (product > limit);
        return count - 1;
    }
}
