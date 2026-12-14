package measles.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.SwingWorker;
import measles.data.DataPack;
import measles.engine.Experiment;
import measles.engine.ExperimentResult;
import measles.engine.ScenarioConfig;

/**
 * Runs the experiments for the chosen boards on a background thread so the
 * window stays responsive (Week 10). Progress is published as a percentage;
 * process() and done() run on the event dispatch thread.
 */
final class SimulationWorker extends SwingWorker<List<ExperimentResult>, Integer> {

    private final DataPack data;
    private final List<ScenarioConfig> configs;
    private final int threads;
    private final Consumer<Integer> onProgress;
    private final Consumer<List<ExperimentResult>> onDone;
    private final Consumer<Throwable> onError;
    private volatile Experiment current;

    SimulationWorker(DataPack data, List<ScenarioConfig> configs, int threads,
            Consumer<Integer> onProgress, Consumer<List<ExperimentResult>> onDone, Consumer<Throwable> onError) {
        this.data = data;
        this.configs = configs;
        this.threads = threads;
        this.onProgress = onProgress;
        this.onDone = onDone;
        this.onError = onError;
    }

    @Override
    protected List<ExperimentResult> doInBackground() throws Exception {
        List<ExperimentResult> out = new ArrayList<>();
        int totalRuns = configs.stream().mapToInt(ScenarioConfig::runs).sum();
        int before = 0;
        for (ScenarioConfig c : configs) {
            if (isCancelled()) {
                break;
            }
            final int offset = before;
            current = new Experiment(data, c);
            out.add(current.runParallel((done, total, r) ->
                    publish((int) Math.round(100.0 * (offset + done) / totalRuns)), threads));
            before += c.runs();
        }
        return out;
    }

    @Override
    protected void process(List<Integer> chunks) {
        onProgress.accept(chunks.get(chunks.size() - 1));
    }

    @Override
    protected void done() {
        if (isCancelled()) {
            onError.accept(new InterruptedException("cancelled"));
            return;
        }
        try {
            onDone.accept(get());
        } catch (java.util.concurrent.ExecutionException e) {
            onError.accept(e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            onError.accept(e);
        }
    }

    /** Stops after the current run. */
    void stop() {
        Experiment e = current;
        if (e != null) {
            e.cancel();
        }
        cancel(false);
    }
}
