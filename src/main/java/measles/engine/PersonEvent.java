package measles.engine;

import measles.model.Person;
import sim.kernel.Event;

/**
 * Base class of the domain events (Command pattern): each concrete event is
 * about one person and calls back into the {@link OutbreakRun} that owns it.
 * This is where the domain meets the kernel: the kernel sees only
 * {@link Event}, never a person.
 */
abstract class PersonEvent extends Event {

    /** State changes run before contacts due at the same time (isolation must start first). */
    static final int STATE_CHANGE = 0;
    static final int CONTACT = 1;

    protected final OutbreakRun run;
    protected final Person person;

    PersonEvent(double time, int priority, OutbreakRun run, Person person) {
        super(time, priority);
        this.run = run;
        this.person = person;
    }

    public Person getPerson() {
        return person;
    }
}
