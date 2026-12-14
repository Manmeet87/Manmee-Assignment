package measles.engine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import measles.data.HealthBoard;

/** The configuration, the per-run results and their summary. Immutable. */
public final class ExperimentResult {

    private final ScenarioConfig config;
    private final HealthBoard board;
    private final List<RunResult> runs;
    private final Summary summary;

    ExperimentResult(ScenarioConfig config, HealthBoard board, List<RunResult> runs, Summary summary) {
        this.config = config;
        this.board = board;
        this.runs = runs;
        this.summary = summary;
    }

    public ScenarioConfig config() {
        return config;
    }

    public HealthBoard board() {
        return board;
    }

    /** @return the runs in seed order (unmodifiable) */
    public List<RunResult> runs() {
        return runs;
    }

    public Summary summary() {
        return summary;
    }

    /**
     * @return the run whose total is the median of the outbreaks (or of all
     *         runs if none was an outbreak): a typical epidemic curve to plot
     */
    public RunResult representativeRun() {
        List<RunResult> pool = runs.stream().filter(RunResult::isOutbreak).collect(Collectors.toList());
        if (pool.isEmpty()) {
            pool = runs;
        }
        List<RunResult> sorted = new ArrayList<>(pool);
        sorted.sort(Comparator.comparingInt(RunResult::totalCases).thenComparingInt(RunResult::runIndex));
        return sorted.get(sorted.size() / 2);
    }
}
