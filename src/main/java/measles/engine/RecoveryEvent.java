package measles.engine;

import measles.model.Person;
import sim.kernel.Simulation;

/** INFECTIOUS_RASH to RECOVERED, 4 days after the rash. */
final class RecoveryEvent extends PersonEvent {

    RecoveryEvent(double time, OutbreakRun run, Person person) {
        super(time, STATE_CHANGE, run, person);
    }

    @Override
    public void execute(Simulation simulation) {
        run.recover(person);
    }
}
