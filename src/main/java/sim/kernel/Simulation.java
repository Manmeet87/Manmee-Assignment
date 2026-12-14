package sim.kernel;

/**
 * The run loop of a discrete-event simulation: take the earliest event,
 * advance the clock to its time, execute it, repeat.
 *
 * <p>The loop ends when the queue is empty, when {@link #stop()} is called,
 * or when the next event lies beyond the optional time horizon. In the last
 * case the remaining events stay in the queue and {@link #reachedHorizon()}
 * returns true, so the caller can tell a natural end from a cut-off.</p>
 *
 * <p>This class is domain-independent: it is reused unchanged by the
 * post-office example in the test sources.</p>
 */
public final class Simulation {

    private final Clock clock;
    private final EventQueue queue;
    private final double horizon;
    private long eventsExecuted;
    private boolean stopRequested;
    private boolean reachedHorizon;

    /** A simulation with no time horizon. */
    public Simulation() {
        this(Double.POSITIVE_INFINITY);
    }

    /**
     * @param horizon the last time at which an event may run; events due later are not executed
     * @throws SchedulingException if horizon is NaN or negative
     */
    public Simulation(double horizon) {
        if (Double.isNaN(horizon) || horizon < 0) {
            throw new SchedulingException("Horizon must be zero or more, was " + horizon);
        }
        this.clock = new Clock();
        this.queue = new EventQueue();
        this.horizon = horizon;
    }

    /**
     * Schedules an event.
     *
     * @throws SchedulingException if the event is due before the current time
     */
    public void schedule(Event event) {
        if (event == null) {
            throw new SchedulingException("Cannot schedule a null event");
        }
        if (event.getTime() < clock.now()) {
            throw new SchedulingException("Cannot schedule " + event
                    + " in the past; the time is " + clock.now());
        }
        queue.schedule(event);
    }

    /** Runs until the queue is empty, stop() is called, or the horizon is passed. */
    public void run() {
        stopRequested = false;
        while (!queue.isEmpty() && !stopRequested) {
            Event head = queue.peek();
            if (head.getTime() > horizon) {
                reachedHorizon = true;
                return;
            }
            Event e = queue.next();
            clock.advanceTo(e.getTime());
            e.execute(this);
            eventsExecuted++;
        }
    }

    /** Asks the loop to finish after the event currently executing. */
    public void stop() {
        stopRequested = true;
    }

    public double now() {
        return clock.now();
    }

    public double getHorizon() {
        return horizon;
    }

    /** @return true if the run ended because the next event lay beyond the horizon */
    public boolean reachedHorizon() {
        return reachedHorizon;
    }

    public long getEventsExecuted() {
        return eventsExecuted;
    }

    public int pendingEvents() {
        return queue.size();
    }

    public boolean isQueueEmpty() {
        return queue.isEmpty();
    }
}
