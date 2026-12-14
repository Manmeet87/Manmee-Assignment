package measles.model;

/**
 * The two published effectiveness parameter sets from the brief.
 * Selected once at the start of a simulation (toggle A/B).
 *
 * <table>
 * <caption>Effectiveness by source</caption>
 * <tr><th>Source</th><th>A (Perry)</th><th>B (Uzicanin)</th></tr>
 * <tr><td>NONE</td><td>0</td><td>0</td></tr>
 * <tr><td>ONE_DOSE</td><td>0.947</td><td>0.920</td></tr>
 * <tr><td>TWO_DOSE</td><td>0.995</td><td>0.941</td></tr>
 * <tr><td>NATURAL 30-56y</td><td>0.90</td><td>0.90</td></tr>
 * <tr><td>NATURAL 57y+</td><td>0.99</td><td>0.99</td></tr>
 * </table>
 */
public enum EffectivenessSet implements ImmunityEffectiveness {

    A("A (Perry)", 0.947, 0.995),
    B("B (Uzicanin)", 0.920, 0.941);

    /** Natural immunity for the 30-44y and 45-56y bands (both sets). */
    public static final double NATURAL_YOUNGER = 0.90;
    /** Natural immunity for the 57-64y and 65+y bands (both sets). */
    public static final double NATURAL_OLDER = 0.99;

    private final String displayName;
    private final double oneDose;
    private final double twoDose;

    EffectivenessSet(String displayName, double oneDose, double twoDose) {
        this.displayName = displayName;
        this.oneDose = oneDose;
        this.twoDose = twoDose;
    }

    @Override
    public double protection(ImmunitySource source, AgeBand band) {
        switch (source) {
            case NONE:
                return 0.0;
            case ONE_DOSE:
                return oneDose;
            case TWO_DOSE:
                return twoDose;
            case NATURAL:
                // The brief gives values for 30y and over. A data file that put
                // natural immunity in a younger band gets the lower of the two
                // values, which is the cautious choice (see report, A5).
                return band == AgeBand.AGE_57_64 || band == AgeBand.AGE_65_PLUS
                        ? NATURAL_OLDER : NATURAL_YOUNGER;
            default:
                throw new IllegalArgumentException("unknown source " + source);
        }
    }

    @Override
    public String displayName() {
        return displayName;
    }

    /**
     * Parses "A" or "B" (case-insensitive).
     *
     * @throws IllegalArgumentException for anything else
     */
    public static EffectivenessSet parse(String text) {
        if (text != null) {
            String t = text.trim().toUpperCase();
            if (t.equals("A")) {
                return A;
            }
            if (t.equals("B")) {
                return B;
            }
        }
        throw new IllegalArgumentException("effectiveness set must be A or B, not '" + text + "'");
    }
}
