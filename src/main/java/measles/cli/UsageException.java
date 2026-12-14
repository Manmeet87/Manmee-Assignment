package measles.cli;

/** A command line the program cannot use: unknown option, missing value, bad number. */
public class UsageException extends Exception {

    private static final long serialVersionUID = 1L;

    public UsageException(String message) {
        super(message);
    }
}
