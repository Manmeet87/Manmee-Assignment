package measles.engine;

/**
 * A simulation configuration that cannot be run: a probability outside
 * [0, 1], too few runs, an unknown health board, and so on. Checked, because
 * the user can correct it and the interface must report it.
 */
public class InvalidConfigurationException extends Exception {

    private static final long serialVersionUID = 1L;

    public InvalidConfigurationException(String message) {
        super(message);
    }
}
