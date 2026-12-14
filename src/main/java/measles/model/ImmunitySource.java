package measles.model;

/**
 * Where a person's protection would come from, as recorded in vaccination.csv.
 * A source is not the same as being immune: see {@link EffectivenessSet}.
 */
public enum ImmunitySource {
    NONE,
    ONE_DOSE,
    TWO_DOSE,
    NATURAL;

    /**
     * The source after one more vaccine dose, used by the catch-up campaign.
     *
     * @throws IllegalStateException for TWO_DOSE and NATURAL, which are not eligible
     */
    public ImmunitySource plusOneDose() {
        switch (this) {
            case NONE:
                return ONE_DOSE;
            case ONE_DOSE:
                return TWO_DOSE;
            default:
                throw new IllegalStateException(this + " is not eligible for another dose");
        }
    }

    /** @return true if the catch-up campaign may give this source another dose */
    public boolean eligibleForCatchUp() {
        return this == NONE || this == ONE_DOSE;
    }
}
