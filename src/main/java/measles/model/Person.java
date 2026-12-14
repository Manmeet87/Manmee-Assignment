package measles.model;

/**
 * One member of the synthetic population.
 *
 * <p>A person's state changes only through {@link #moveTo(DiseaseState)},
 * which enforces the transition table in {@link DiseaseState}. The infector
 * and the day of exposure are recorded on exposure; the transmission check
 * counts the people whose infector is the seed.</p>
 */
public final class Person {

    /** Marks "no infector": the seed, or anyone never infected. */
    public static final int NO_INFECTOR = -1;

    private final int id;
    private final AgeBand band;
    private ImmunitySource source = ImmunitySource.NONE;
    private DiseaseState state = DiseaseState.SUSCEPTIBLE;
    private int infectedBy = NO_INFECTOR;
    private double dayExposed = Double.NaN;
    private boolean detected;

    public Person(int id, AgeBand band) {
        if (band == null) {
            throw new IllegalArgumentException("a person needs an age band");
        }
        this.id = id;
        this.band = band;
    }

    /**
     * Moves to the next state.
     *
     * @throws IllegalTransitionException if the move is not in the transition table
     */
    public void moveTo(DiseaseState next) {
        if (!state.canMoveTo(next)) {
            throw new IllegalTransitionException(
                    "person " + id + " cannot move from " + state + " to " + next);
        }
        state = next;
    }

    /**
     * Records exposure: SUSCEPTIBLE to EXPOSED, with the infector and day.
     *
     * @param infectorId the id of the infector, or {@link #NO_INFECTOR} for the seed
     */
    public void expose(int infectorId, double day) {
        moveTo(DiseaseState.EXPOSED);
        this.infectedBy = infectorId;
        this.dayExposed = day;
    }

    /**
     * Sets the immunity status before the run starts. Only allowed while the
     * person has never been infected.
     *
     * @param immune true to start RECOVERED (protected), false for SUSCEPTIBLE
     */
    public void setInitialImmunity(boolean immune) {
        if (state.isActive() || !Double.isNaN(dayExposed)) {
            throw new IllegalTransitionException(
                    "immunity can only be set before person " + id + " is infected");
        }
        state = immune ? DiseaseState.RECOVERED : DiseaseState.SUSCEPTIBLE;
    }

    /**
     * Marks the case as detected. Detection needs a visible rash.
     *
     * @throws IllegalTransitionException if the person is not in INFECTIOUS_RASH
     */
    public void markDetected() {
        if (state != DiseaseState.INFECTIOUS_RASH) {
            throw new IllegalTransitionException(
                    "person " + id + " cannot be detected in state " + state);
        }
        detected = true;
    }

    public void setSource(ImmunitySource source) {
        if (source == null) {
            throw new IllegalArgumentException("source cannot be null");
        }
        this.source = source;
    }

    public int getId() {
        return id;
    }

    public AgeBand getBand() {
        return band;
    }

    public ImmunitySource getSource() {
        return source;
    }

    public DiseaseState getState() {
        return state;
    }

    public boolean isSusceptible() {
        return state == DiseaseState.SUSCEPTIBLE;
    }

    public int getInfectedBy() {
        return infectedBy;
    }

    public double getDayExposed() {
        return dayExposed;
    }

    public boolean isDetected() {
        return detected;
    }

    @Override
    public String toString() {
        return "Person#" + id + "[" + band + ", " + source + ", " + state + "]";
    }
}
