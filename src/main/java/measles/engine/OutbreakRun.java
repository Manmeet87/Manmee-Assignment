package measles.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import measles.data.HealthBoard;
import measles.model.AgeBand;
import measles.model.ContactMatrix;
import measles.model.DiseaseState;
import measles.model.ImmunityAssigner;
import measles.model.Intervention;
import measles.model.Person;
import measles.model.Population;
import sim.kernel.Simulation;

/**
 * One simulated outbreak in one health board from one random number
 * generator. Builds a fresh population, assigns immunity, applies the
 * interventions, seeds a single case, and drives the kernel until the event
 * queue is empty or the day cap is reached.
 *
 * <p>The run is the receiver of the domain events: each event calls one of
 * the package-private methods below. All randomness comes from the injected
 * {@link Random}, so the same seed always gives the same run.</p>
 */
public final class OutbreakRun {

    private final HealthBoard board;
    private final ContactMatrix matrix;
    private final ScenarioConfig config;
    private final DiseaseParameters disease;
    private final Random rng;
    private final int runIndex;
    private final long seedValue;
    private final List<Intervention> interventions;
    private final List<RunListener> listeners = new ArrayList<>();
    private final RunRecorder recorder;
    private final Simulation simulation;

    private Population population;
    private int susceptibleAtStart = -1;
    private Person seedCase;
    private boolean finished;

    /**
     * @param runIndex  the run's number within its experiment (for reports)
     * @param seedValue the seed that made rng (for reports)
     */
    public OutbreakRun(HealthBoard board, ContactMatrix matrix, ScenarioConfig config,
            Random rng, int runIndex, long seedValue) {
        if (board == null || matrix == null || config == null || rng == null) {
            throw new IllegalArgumentException("board, matrix, config and rng are all required");
        }
        this.board = board;
        this.matrix = matrix;
        this.config = config;
        this.disease = config.disease();
        this.rng = rng;
        this.runIndex = runIndex;
        this.seedValue = seedValue;
        this.interventions = config.createInterventions();
        this.recorder = new RunRecorder(disease.maxDays());
        this.listeners.add(recorder);
        this.simulation = new Simulation(disease.maxDays());
    }

    /** Registers an extra observer (for example a display). */
    public void addListener(RunListener listener) {
        if (listener == null) {
            throw new IllegalArgumentException("listener cannot be null");
        }
        listeners.add(listener);
    }

    /** Builds, prepares, seeds at random and runs: the normal way to use a run. */
    public RunResult execute() {
        prepare();
        seedRandomCase();
        return runToEnd();
    }

    /**
     * Steps 1, 2 and 6: build the population, assign immunity, record the
     * outbreak denominator, then apply any pre-seeding intervention.
     */
    public Population prepare() {
        if (population != null) {
            throw new IllegalStateException("run already prepared");
        }
        population = Population.build(board.population());
        ImmunityAssigner assigner = new ImmunityAssigner(config.effectiveness(), rng);
        assigner.assign(population, board.mixes(), config.fullySusceptible());
        // Denominator first, so catch-up on and off are comparable.
        susceptibleAtStart = population.countSusceptible();
        for (Intervention i : interventions) {
            i.beforeSeeding(population, assigner, rng);
        }
        return population;
    }

    /**
     * Step 3: one SUSCEPTIBLE person chosen uniformly at random becomes EXPOSED at day 0.
     *
     * @return the seed, or null if nobody is susceptible
     */
    public Person seedRandomCase() {
        requirePrepared();
        List<Person> candidates = population.susceptibles();
        if (candidates.isEmpty()) {
            return null;
        }
        Person seed = candidates.get(rng.nextInt(candidates.size()));
        seedCase(seed);
        return seed;
    }

    /** Seeds a chosen person at day 0 (used by tests and the GUI). */
    public void seedCase(Person seed) {
        requirePrepared();
        if (seedCase != null) {
            throw new IllegalStateException("the run already has a seed case");
        }
        if (seed == null || !seed.isSusceptible()) {
            throw new IllegalArgumentException("the seed must be a SUSCEPTIBLE person");
        }
        seedCase = seed;
        recorder.setSeed(seed);
        expose(seed, Person.NO_INFECTOR, 0.0);
    }

    /** Step 8: runs until the queue is empty or the cap, then returns the result. */
    public RunResult runToEnd() {
        requirePrepared();
        if (finished) {
            throw new IllegalStateException("run already finished");
        }
        simulation.run();
        finished = true;
        return recorder.result(runIndex, seedValue, susceptibleAtStart,
                simulation.reachedHorizon(), disease.outbreakThreshold(), simulation.getEventsExecuted());
    }

    // ----- called by the domain events -------------------------------------

    /** SUSCEPTIBLE to EXPOSED; schedules the whole illness at once (Step 4). */
    void expose(Person p, int infectorId, double day) {
        p.expose(infectorId, day);
        for (RunListener l : listeners) {
            l.exposed(p, day);
            l.stateChanged(p, DiseaseState.EXPOSED, day);
        }
        double infectious = day + disease.latentDays();
        double rash = infectious + disease.prerashDays();
        double recovery = rash + disease.rashDays();
        simulation.schedule(new BecomeInfectiousEvent(infectious, this, p));
        simulation.schedule(new RashOnsetEvent(rash, this, p));
        simulation.schedule(new RecoveryEvent(recovery, this, p));
    }

    /** EXPOSED to INFECTIOUS_PRERASH; schedules one contact event per infectious day (Step 5). */
    void becomeInfectious(Person p) {
        p.moveTo(DiseaseState.INFECTIOUS_PRERASH);
        notifyState(p, DiseaseState.INFECTIOUS_PRERASH);
        double now = simulation.now();
        for (int d = 0; d < disease.infectiousDays(); d++) {
            simulation.schedule(new ContactEvent(now + d, this, p));
        }
    }

    /** INFECTIOUS_PRERASH to INFECTIOUS_RASH; one detection draw (Step 7). */
    void rashOnset(Person p) {
        p.moveTo(DiseaseState.INFECTIOUS_RASH);
        notifyState(p, DiseaseState.INFECTIOUS_RASH);
        if (rng.nextDouble() < disease.detectionProbability()) {
            p.markDetected();
            for (RunListener l : listeners) {
                l.detected(p, simulation.now());
            }
        }
    }

    /** INFECTIOUS_RASH to RECOVERED. */
    void recover(Person p) {
        p.moveTo(DiseaseState.RECOVERED);
        notifyState(p, DiseaseState.RECOVERED);
    }

    /**
     * One day of contacts for person a. For each band j, draw n ~ Poisson(m[a][j])
     * and pick n people uniformly from band j. A SUSCEPTIBLE pick is infected with
     * probability p. Picking a itself, or someone not susceptible, wastes the
     * contact: no redraw, which would bias the result.
     */
    void makeContacts(Person a) {
        for (Intervention i : interventions) {
            if (!i.allowsContact(a)) {
                return;
            }
        }
        double p = config.transmissionProbability();
        double now = simulation.now();
        for (AgeBand j : AgeBand.values()) {
            int n = Poisson.sample(matrix.rate(a.getBand(), j), rng);
            for (int k = 0; k < n; k++) {
                Person b = population.randomMember(j, rng);
                if (b == null) {
                    break; // empty band: nobody to meet
                }
                if (b == a || !b.isSusceptible()) {
                    continue;
                }
                if (rng.nextDouble() < p) {
                    expose(b, a.getId(), now);
                }
            }
        }
    }

    private void notifyState(Person p, DiseaseState s) {
        for (RunListener l : listeners) {
            l.stateChanged(p, s, simulation.now());
        }
    }

    private void requirePrepared() {
        if (population == null) {
            throw new IllegalStateException("call prepare() first");
        }
    }

    public Population getPopulation() {
        return population;
    }

    public Person getSeedCase() {
        return seedCase;
    }

    public int getSusceptibleAtStart() {
        return susceptibleAtStart;
    }

    public List<Intervention> getInterventions() {
        return interventions;
    }
}
