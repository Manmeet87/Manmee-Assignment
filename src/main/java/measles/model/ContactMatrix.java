package measles.model;

/**
 * Mean daily contacts between age bands. Entry [i][j] is the mean number of
 * contacts per day that one person in band i has with people in band j.
 * It is already a per-person rate. Immutable.
 */
public final class ContactMatrix {

    private static final int N = AgeBand.values().length;
    private final double[][] rates = new double[N][N];

    /**
     * @param rates a 9x9 array of finite, non-negative rates (copied)
     * @throws IllegalArgumentException if the shape or any value is wrong
     */
    public ContactMatrix(double[][] rates) {
        if (rates == null || rates.length != N) {
            throw new IllegalArgumentException("contact matrix must have " + N + " rows");
        }
        for (int i = 0; i < N; i++) {
            if (rates[i] == null || rates[i].length != N) {
                throw new IllegalArgumentException("contact matrix row " + i + " must have " + N + " columns");
            }
            for (int j = 0; j < N; j++) {
                double r = rates[i][j];
                if (Double.isNaN(r) || Double.isInfinite(r) || r < 0) {
                    throw new IllegalArgumentException(
                            "contact rate [" + i + "][" + j + "] must be finite and >= 0, was " + r);
                }
                this.rates[i][j] = r;
            }
        }
    }

    /** @return mean daily contacts of one person in band from with people in band to */
    public double rate(AgeBand from, AgeBand to) {
        return rates[from.ordinal()][to.ordinal()];
    }

    /** @return mean total daily contacts of one person in the band */
    public double rowSum(AgeBand from) {
        double s = 0;
        for (double r : rates[from.ordinal()]) {
            s += r;
        }
        return s;
    }

    /** A matrix with every entry equal, for tests. */
    public static ContactMatrix uniform(double rate) {
        double[][] r = new double[N][N];
        for (double[] row : r) {
            java.util.Arrays.fill(row, rate);
        }
        return new ContactMatrix(r);
    }
}
