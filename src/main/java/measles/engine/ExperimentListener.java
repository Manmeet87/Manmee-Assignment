package measles.engine;

/**
 * Observer of an experiment's progress, so an interface can show progress
 * without the engine knowing about consoles or windows.
 */
@FunctionalInterface
public interface ExperimentListener {

    /**
     * @param completed runs finished so far
     * @param total     runs in the experiment
     * @param latest    the run that has just finished
     */
    void runCompleted(int completed, int total, RunResult latest);

    /** A listener that ignores everything. */
    ExperimentListener NONE = (c, t, r) -> { };
}
