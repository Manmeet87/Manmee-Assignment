package measles.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import measles.data.DataPack;
import measles.data.HealthBoard;

/**
 * N independent runs of one configuration (Step 9). Run i uses
 * {@code new Random(baseSeed + i)} and a freshly built population, so runs
 * share no state and the whole experiment is reproducible from the base seed.
 */
public final class Experiment {

    private final DataPack data;
    private final HealthBoard board;
    private final ScenarioConfig config;
    private volatile boolean cancelled;

    /**
     * @throws InvalidConfigurationException if the configured board is not in the data pack
     */
    public Experiment(DataPack data, ScenarioConfig config) throws InvalidConfigurationException {
        if (data == null || config == null) {
            throw new IllegalArgumentException("data and config are required");
        }
        this.data = data;
        this.config = config;
        try {
            this.board = data.board(config.healthBoard());
        } catch (IllegalArgumentException e) {
            throw new InvalidConfigurationException(e.getMessage());
        }
    }

    /** Runs all N runs on the calling thread, telling the listener after each. */
    public ExperimentResult run(ExperimentListener listener) {
        ExperimentListener l = listener == null ? ExperimentListener.NONE : listener;
        List<RunResult> results = new ArrayList<>(config.runs());
        for (int i = 0; i < config.runs() && !cancelled; i++) {
            results.add(runOne(i));
            l.runCompleted(i + 1, config.runs(), results.get(i));
        }
        return finish(results);
    }

    /**
     * Runs the N runs on a pool of worker threads. Each run has its own
     * Random(baseSeed + i) and its own population, so runs share nothing and
     * the results are identical to {@link #run(ExperimentListener)}: they are
     * collected by run index, not in the order the threads finish.
     *
     * @param threads number of worker threads, at least 1
     * @throws InterruptedException if the calling thread is interrupted while waiting
     */
    public ExperimentResult runParallel(ExperimentListener listener, int threads) throws InterruptedException {
        if (threads < 1) {
            throw new IllegalArgumentException("threads must be at least 1, was " + threads);
        }
        if (threads == 1) {
            return run(listener);
        }
        ExperimentListener l = listener == null ? ExperimentListener.NONE : listener;
        int n = config.runs();
        RunResult[] slots = new RunResult[n];
        AtomicInteger done = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<?>> futures = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                final int index = i;
                futures.add(pool.submit(() -> {
                    if (cancelled) {
                        return;
                    }
                    RunResult r = runOne(index);
                    slots[index] = r;
                    int completed = done.incrementAndGet();
                    synchronized (l) {
                        l.runCompleted(completed, n, r);
                    }
                }));
            }
            for (Future<?> f : futures) {
                try {
                    f.get();
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    if (cause instanceof RuntimeException) {
                        throw (RuntimeException) cause;
                    }
                    throw new IllegalStateException("a run failed", cause);
                }
            }
        } finally {
            pool.shutdownNow();
        }
        List<RunResult> results = new ArrayList<>(n);
        for (RunResult r : slots) {
            if (r != null) {
                results.add(r);
            }
        }
        return finish(results);
    }

    private ExperimentResult finish(List<RunResult> results) {
        if (results.isEmpty()) {
            throw new IllegalStateException("experiment cancelled before any run finished");
        }
        return new ExperimentResult(config, board, Collections.unmodifiableList(results), Summary.of(results));
    }

    /** Runs a single replicate i with seed baseSeed + i. */
    public RunResult runOne(int i) {
        long seed = config.baseSeed() + i;
        OutbreakRun run = new OutbreakRun(board, data.contactMatrix(), config, new Random(seed), i, seed);
        return run.execute();
    }

    /** Asks a running experiment to stop after the current run. */
    public void cancel() {
        cancelled = true;
    }

    public HealthBoard board() {
        return board;
    }

    public ScenarioConfig config() {
        return config;
    }
}
