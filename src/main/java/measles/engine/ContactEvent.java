package measles.engine;

import measles.model.Person;
import sim.kernel.Simulation;

/** One infectious day of contacts for one person (8 per case). */
final class ContactEvent extends PersonEvent {

    ContactEvent(double time, OutbreakRun run, Person person) {
        super(time, CONTACT, run, person);
    }

    @Override
    public void execute(Simulation simulation) {
        run.makeContacts(person);
    }
}
