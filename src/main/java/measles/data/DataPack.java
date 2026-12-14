package measles.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import measles.model.ContactMatrix;

/**
 * The validated contents of the three data files. Immutable and shared by
 * every run (Flyweight): runs read it but never change it.
 */
public final class DataPack {

    private final Map<String, HealthBoard> boards; // file order
    private final ContactMatrix matrix;

    DataPack(Map<String, HealthBoard> boards, ContactMatrix matrix) {
        this.boards = Collections.unmodifiableMap(new LinkedHashMap<>(boards));
        this.matrix = matrix;
    }

    /** @return the boards in the order they appear in population.csv */
    public List<HealthBoard> boards() {
        return Collections.unmodifiableList(new ArrayList<>(boards.values()));
    }

    public List<String> boardNames() {
        return Collections.unmodifiableList(new ArrayList<>(boards.keySet()));
    }

    public ContactMatrix contactMatrix() {
        return matrix;
    }

    /**
     * Finds a board from what a user typed: the full name, a unique part of
     * the name ("Swansea", "cardiff"), or its number in the list (1-7).
     * Matching ignores case.
     *
     * @throws IllegalArgumentException if nothing, or more than one board, matches
     */
    public HealthBoard board(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("no health board given; choose one of " + boardNames());
        }
        String t = text.trim();
        if (t.matches("\\d+")) {
            int i = Integer.parseInt(t);
            if (i >= 1 && i <= boards.size()) {
                return boards().get(i - 1);
            }
            throw new IllegalArgumentException("board number must be 1 to " + boards.size() + ", was " + i);
        }
        String lower = t.toLowerCase(Locale.ROOT);
        for (HealthBoard b : boards.values()) {
            if (b.name().toLowerCase(Locale.ROOT).equals(lower)) {
                return b;
            }
        }
        List<HealthBoard> matches = new ArrayList<>();
        for (HealthBoard b : boards.values()) {
            if (b.name().toLowerCase(Locale.ROOT).contains(lower)) {
                matches.add(b);
            }
        }
        if (matches.size() == 1) {
            return matches.get(0);
        }
        if (matches.isEmpty()) {
            throw new IllegalArgumentException("no health board matches '" + text + "'; choose one of " + boardNames());
        }
        throw new IllegalArgumentException("'" + text + "' matches more than one board: " + matches);
    }
}
