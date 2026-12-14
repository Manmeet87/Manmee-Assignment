package measles.model;

/**
 * The five disease states and the only transitions allowed between them
 * (Figure 1 of the brief). The transition table is written once, here.
 *
 * <pre>
 * SUSCEPTIBLE -> EXPOSED -> INFECTIOUS_PRERASH -> INFECTIOUS_RASH -> RECOVERED
 * </pre>
 *
 * A person who starts the run immune is placed directly in RECOVERED; that is
 * an initial state, not a transition, so it is not in the table.
 */
public enum DiseaseState {
    SUSCEPTIBLE,
    EXPOSED,
    INFECTIOUS_PRERASH,
    INFECTIOUS_RASH,
    RECOVERED;

    /** @return true if a move from this state to next is allowed */
    public boolean canMoveTo(DiseaseState next) {
        switch (this) {
            case SUSCEPTIBLE:
                return next == EXPOSED;
            case EXPOSED:
                return next == INFECTIOUS_PRERASH;
            case INFECTIOUS_PRERASH:
                return next == INFECTIOUS_RASH;
            case INFECTIOUS_RASH:
                return next == RECOVERED;
            default:
                return false; // RECOVERED is final: protected for life
        }
    }

    /** @return true for the two states in which the person can pass the disease on */
    public boolean isInfectious() {
        return this == INFECTIOUS_PRERASH || this == INFECTIOUS_RASH;
    }

    /** @return true while the person is infected but not yet recovered */
    public boolean isActive() {
        return this == EXPOSED || isInfectious();
    }

    public boolean isFinal() {
        return this == RECOVERED;
    }
}
