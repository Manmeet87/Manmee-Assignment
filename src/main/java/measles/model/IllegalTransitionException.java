package measles.model;

/**
 * Thrown when code tries to move a person between two states that the
 * disease does not allow, such as skipping INFECTIOUS_PRERASH, or tries to
 * detect a case that has no rash. Always a bug, so unchecked.
 */
public class IllegalTransitionException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public IllegalTransitionException(String message) {
        super(message);
    }
}
