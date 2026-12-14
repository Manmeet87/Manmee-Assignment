package sim.kernel;

/**
 * Holds the current simulation time. Time only moves forward and only when
 * the {@link Simulation} that owns the clock tells it to.
 *
 * <p>The unit of time is whatever the model chooses (seconds, minutes, days);
 * the kernel never interprets it.</p>
 */
public final class Clock {

    private double time;

    /** Creates a clock at time zero. */
    public Clock() {
        this(0.0);
    }

    /**
     * Creates a clock at the given start time.
     *
     * @param start the start time; must be a finite number
     * @throws SchedulingException if start is NaN or infinite
     */
    public Clock(double start) {
        if (Double.isNaN(start) || Double.isInfinite(start)) {
            throw new SchedulingException("Clock start time must be finite, was " + start);
        }
        this.time = start;
    }

    /** @return the current simulation time */
    public double now() {
        return time;
    }

    /**
     * Moves the clock forward. Package-private: only the kernel may advance time.
     *
     * @param newTime the new time, which must not be earlier than the current time
     * @throws SchedulingException if newTime is earlier than now, or not finite
     */
    void advanceTo(double newTime) {
        if (Double.isNaN(newTime) || Double.isInfinite(newTime)) {
            throw new SchedulingException("Cannot advance the clock to " + newTime);
        }
        if (newTime < time) {
            throw new SchedulingException(
                    "Clock cannot go backwards: now " + time + ", asked for " + newTime);
        }
        time = newTime;
    }
}
