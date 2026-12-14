package measles.engine;

import measles.model.Person;
import sim.kernel.Simulation;

/** INFECTIOUS_PRERASH to INFECTIOUS_RASH, 4 days later; the detection draw happens here. */
final class RashOnsetEvent extends PersonEvent {

    RashOnsetEvent(double time, OutbreakRun run, Person person) {
        super(time, STATE_CHANGE, run, person);
    }

    @Override
    public void execute(Simulation simulation) {
        run.rashOnset(person);
    }
}
