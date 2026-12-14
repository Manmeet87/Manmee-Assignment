package measles.model;

/**
 * The nine age bands used by all three data files, in their fixed order.
 * The enum order is the order used everywhere (population tables, contact
 * matrix rows and columns, reports), which keeps iteration deterministic.
 */
public enum AgeBand {
    AGE_0_1("0-1y"),
    AGE_2_4("2-4y"),
    AGE_5_15("5-15y"),
    AGE_16_24("16-24y"),
    AGE_25_29("25-29y"),
    AGE_30_44("30-44y"),
    AGE_45_56("45-56y"),
    AGE_57_64("57-64y"),
    AGE_65_PLUS("65+y");

    private final String label;

    AgeBand(String label) {
        this.label = label;
    }

    /** @return the label used in the CSV files, such as "5-15y" */
    public String label() {
        return label;
    }

    /**
     * Finds the band for a CSV label.
     *
     * @throws IllegalArgumentException if the label is not one of the nine
     */
    public static AgeBand fromLabel(String label) {
        String trimmed = label == null ? "" : label.trim();
        for (AgeBand b : values()) {
            if (b.label.equals(trimmed)) {
                return b;
            }
        }
        throw new IllegalArgumentException("unknown age band '" + label + "'");
    }

    /** @return true for the 0-1y band, which is too young for the catch-up campaign */
    public boolean isInfant() {
        return this == AGE_0_1;
    }

    @Override
    public String toString() {
        return label;
    }
}
