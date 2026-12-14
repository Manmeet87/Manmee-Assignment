package measles.engine;

import measles.model.Person;
import sim.kernel.Simulation;

/** EXPOSED to INFECTIOUS_PRERASH, 10 days after exposure. */
final class BecomeInfectiousEvent extends PersonEvent {

    BecomeInfectiousEvent(double time, OutbreakRun run, Person person) {
        super(time, STATE_CHANGE, run, person);
    }

    @Override
    public void execute(Simulation simulation) {
        run.becomeInfectious(person);
    }
}
