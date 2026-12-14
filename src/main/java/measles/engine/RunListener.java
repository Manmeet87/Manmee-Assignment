package measles.engine;

import measles.model.DiseaseState;
import measles.model.Person;

/**
 * Observer of one outbreak run. The run tells its listeners what happens;
 * it does not know whether they count, draw or log. All methods have empty
 * defaults so a listener overrides only what it needs.
 */
public interface RunListener {

    /** A person became EXPOSED (a new case) on the given day. */
    default void exposed(Person person, double day) { }

    /** A person entered a new state on the given day. */
    default void stateChanged(Person person, DiseaseState newState, double day) { }

    /** A rash case was detected on the given day. */
    default void detected(Person person, double day) { }
}
