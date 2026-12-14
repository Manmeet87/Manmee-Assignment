package measles.data;

/**
 * A data file that is missing, unreadable, malformed, or inconsistent with
 * the other files. Checked, because the user can fix the file. The message
 * always names the file and, where there is one, the line.
 */
public class DataFileException extends Exception {

    private static final long serialVersionUID = 1L;

    private final String fileName;
    private final int line;

    /**
     * @param fileName the file at fault, such as "population.csv"
     * @param line     the 1-based line number, or 0 if the fault is not on one line
     * @param problem  what is wrong
     */
    public DataFileException(String fileName, int line, String problem) {
        super(fileName + (line > 0 ? " line " + line : "") + ": " + problem);
        this.fileName = fileName;
        this.line = line;
    }

    public DataFileException(String fileName, String problem, Throwable cause) {
        super(fileName + ": " + problem, cause);
        this.fileName = fileName;
        this.line = 0;
    }

    public String getFileName() {
        return fileName;
    }

    /** @return the 1-based line number, or 0 if the fault is not on a single line */
    public int getLine() {
        return line;
    }
}
