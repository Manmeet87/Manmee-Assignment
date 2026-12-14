package sim.kernel;

/**
 * Thrown when an event cannot be scheduled or time cannot be advanced:
 * an event in the past, a time that is not a finite number, or a null event.
 * These are programming errors in the model, so the exception is unchecked.
 */
public class SchedulingException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SchedulingException(String message) {
        super(message);
    }
}
