package sim.kernel;

/**
 * Something that happens at a point in simulated time (Command pattern).
 *
 * <p>Events are ordered by time, then by priority (lower first), then by the
 * order in which they were scheduled. The priority lets a model say that, of
 * two events due at the same moment, one kind must always run first. The
 * sequence number is set by the {@link EventQueue} and makes the order of
 * equal events deterministic, so the same seed always gives the same run.</p>
 *
 * <p>The kernel knows nothing about what an event does: subclasses supply
 * {@link #execute(Simulation)}.</p>
 */
public abstract class Event implements Comparable<Event> {

    private final double time;
    private final int priority;
    private long sequence = -1;

    /**
     * @param time     when the event is due; must be finite
     * @param priority tie-break among events due at the same time; lower runs first
     * @throws SchedulingException if time is NaN or infinite
     */
    protected Event(double time, int priority) {
        if (Double.isNaN(time) || Double.isInfinite(time)) {
            throw new SchedulingException("Event time must be finite, was " + time);
        }
        this.time = time;
        this.priority = priority;
    }

    /** Creates an event with the default priority 0. */
    protected Event(double time) {
        this(time, 0);
    }

    /**
     * Carries out the event. The simulation is passed in so the event can read
     * the time and schedule further events.
     *
     * @param simulation the simulation executing this event
     */
    public abstract void execute(Simulation simulation);

    public final double getTime() {
        return time;
    }

    public final int getPriority() {
        return priority;
    }

    public final long getSequence() {
        return sequence;
    }

    /** Set once by the queue when the event is scheduled. */
    final void assignSequence(long seq) {
        if (sequence >= 0) {
            throw new SchedulingException("Event has already been scheduled: " + this);
        }
        this.sequence = seq;
    }

    @Override
    public final int compareTo(Event other) {
        int byTime = Double.compare(time, other.time);
        if (byTime != 0) {
            return byTime;
        }
        int byPriority = Integer.compare(priority, other.priority);
        if (byPriority != 0) {
            return byPriority;
        }
        return Long.compare(sequence, other.sequence);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "@t=" + time + "/p=" + priority + "/#" + sequence;
    }
}
