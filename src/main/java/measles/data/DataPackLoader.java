package measles.data;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import measles.model.AgeBand;
import measles.model.ContactMatrix;
import measles.model.SourceMix;

/**
 * Loads the three CSV files of the data pack, checks each one, and checks
 * that they agree with each other. Fails fast with a {@link DataFileException}
 * that names the file and line.
 *
 * <p>Checks made:</p>
 * <ul>
 * <li>each file exists, is readable text and is not empty;</li>
 * <li>each header is exactly the expected one;</li>
 * <li>every row has the right number of fields, a known age band and numbers in range;</li>
 * <li>no (board, band) pair appears twice and every board has all nine bands;</li>
 * <li>the four vaccination percentages of a row sum to 100 (within 0.5);</li>
 * <li>population.csv and vaccination.csv name the same boards;</li>
 * <li>the contact matrix is 9x9 with its bands in the same order on both axes.</li>
 * </ul>
 */
public final class DataPackLoader {

    public static final String POPULATION_FILE = "population.csv";
    public static final String VACCINATION_FILE = "vaccination.csv";
    public static final String CONTACT_FILE = "contact-matrix.csv";

    static final List<String> POPULATION_HEADER = List.of("health_board", "age_band", "population");
    static final List<String> VACCINATION_HEADER =
            List.of("health_board", "age_band", "none", "one_dose", "two_dose", "natural");

    private static final int BANDS = AgeBand.values().length;

    /**
     * Loads population.csv, vaccination.csv and contact-matrix.csv from a folder.
     *
     * @throws DataFileException on the first problem found
     */
    public DataPack load(Path folder) throws DataFileException {
        if (folder == null) {
            throw new DataFileException("data folder", 0, "no folder given");
        }
        return load(folder.resolve(POPULATION_FILE), folder.resolve(VACCINATION_FILE),
                folder.resolve(CONTACT_FILE));
    }

    /** Loads the three files from explicit paths. */
    public DataPack load(Path populationCsv, Path vaccinationCsv, Path contactCsv) throws DataFileException {
        Map<String, Map<AgeBand, Integer>> population = readPopulation(CsvFile.read(populationCsv));
        Map<String, Map<AgeBand, SourceMix>> vaccination = readVaccination(CsvFile.read(vaccinationCsv));
        ContactMatrix matrix = readMatrix(CsvFile.read(contactCsv));
        crossCheck(population, vaccination, vaccinationCsv.getFileName().toString());

        Map<String, HealthBoard> boards = new LinkedHashMap<>();
        for (Map.Entry<String, Map<AgeBand, Integer>> e : population.entrySet()) {
            String name = e.getKey();
            boards.put(name, new HealthBoard(name, e.getValue(), vaccination.get(name)));
        }
        return new DataPack(boards, matrix);
    }

    private Map<String, Map<AgeBand, Integer>> readPopulation(CsvFile csv) throws DataFileException {
        csv.requireHeader(POPULATION_HEADER);
        Map<String, Map<AgeBand, Integer>> out = new LinkedHashMap<>();
        Map<String, Integer> firstLine = new LinkedHashMap<>();
        for (CsvFile.Row row : csv.rows()) {
            csv.requireFieldCount(row, 3);
            String board = requireBoard(csv, row);
            AgeBand band = requireBand(csv, row, 1);
            int count = csv.parseCount(row, 2, "population");
            Map<AgeBand, Integer> bands = out.computeIfAbsent(board, k -> new EnumMap<>(AgeBand.class));
            firstLine.putIfAbsent(board, row.line);
            if (bands.put(band, count) != null) {
                throw new DataFileException(csv.name(), row.line, board + " " + band + " appears more than once");
            }
        }
        for (Map.Entry<String, Map<AgeBand, Integer>> e : out.entrySet()) {
            requireAllBands(csv.name(), firstLine.get(e.getKey()), e.getKey(), e.getValue().keySet());
            int total = e.getValue().values().stream().mapToInt(Integer::intValue).sum();
            if (total == 0) {
                throw new DataFileException(csv.name(), firstLine.get(e.getKey()), e.getKey() + " has no people");
            }
        }
        return out;
    }

    private Map<String, Map<AgeBand, SourceMix>> readVaccination(CsvFile csv) throws DataFileException {
        csv.requireHeader(VACCINATION_HEADER);
        Map<String, Map<AgeBand, SourceMix>> out = new LinkedHashMap<>();
        Map<String, Integer> firstLine = new LinkedHashMap<>();
        for (CsvFile.Row row : csv.rows()) {
            csv.requireFieldCount(row, 6);
            String board = requireBoard(csv, row);
            AgeBand band = requireBand(csv, row, 1);
            double none = csv.parseDecimal(row, 2, "none", 0, 100);
            double one = csv.parseDecimal(row, 3, "one_dose", 0, 100);
            double two = csv.parseDecimal(row, 4, "two_dose", 0, 100);
            double nat = csv.parseDecimal(row, 5, "natural", 0, 100);
            double sum = none + one + two + nat;
            if (Math.abs(sum - 100.0) > 100.0 * SourceMix.SUM_TOLERANCE) {
                throw new DataFileException(csv.name(), row.line,
                        String.format("the four percentages must sum to 100, but sum to %.2f", sum));
            }
            Map<AgeBand, SourceMix> bands = out.computeIfAbsent(board, k -> new EnumMap<>(AgeBand.class));
            firstLine.putIfAbsent(board, row.line);
            if (bands.put(band, SourceMix.fromPercentages(none, one, two, nat)) != null) {
                throw new DataFileException(csv.name(), row.line, board + " " + band + " appears more than once");
            }
        }
        for (Map.Entry<String, Map<AgeBand, SourceMix>> e : out.entrySet()) {
            requireAllBands(csv.name(), firstLine.get(e.getKey()), e.getKey(), e.getValue().keySet());
        }
        return out;
    }

    private ContactMatrix readMatrix(CsvFile csv) throws DataFileException {
        List<String> expected = new ArrayList<>();
        expected.add("band");
        for (AgeBand b : AgeBand.values()) {
            expected.add(b.label());
        }
        csv.requireHeader(expected);
        if (csv.rows().size() != BANDS) {
            throw new DataFileException(csv.name(), 0,
                    "must have " + BANDS + " data rows, one per age band, but has " + csv.rows().size());
        }
        double[][] rates = new double[BANDS][BANDS];
        for (int i = 0; i < BANDS; i++) {
            CsvFile.Row row = csv.rows().get(i);
            csv.requireFieldCount(row, BANDS + 1);
            AgeBand band = requireBand(csv, row, 0);
            if (band.ordinal() != i) {
                throw new DataFileException(csv.name(), row.line, "row " + (i + 1) + " should be band "
                        + AgeBand.values()[i] + " (same order as the columns) but is " + band);
            }
            for (int j = 0; j < BANDS; j++) {
                rates[i][j] = csv.parseDecimal(row, j + 1,
                        "contact rate " + band + "->" + AgeBand.values()[j], 0, 1000);
            }
        }
        return new ContactMatrix(rates);
    }

    private void crossCheck(Map<String, Map<AgeBand, Integer>> population,
            Map<String, Map<AgeBand, SourceMix>> vaccination, String vaccinationName) throws DataFileException {
        Set<String> missing = new LinkedHashSet<>(population.keySet());
        missing.removeAll(vaccination.keySet());
        if (!missing.isEmpty()) {
            throw new DataFileException(vaccinationName, 0,
                    "has no rows for " + missing + ", which " + POPULATION_FILE + " contains");
        }
        Set<String> extra = new LinkedHashSet<>(vaccination.keySet());
        extra.removeAll(population.keySet());
        if (!extra.isEmpty()) {
            throw new DataFileException(vaccinationName, 0,
                    "has rows for " + extra + ", which " + POPULATION_FILE + " does not contain");
        }
    }

    private static String requireBoard(CsvFile csv, CsvFile.Row row) throws DataFileException {
        String board = row.get(0);
        if (board.isEmpty()) {
            throw new DataFileException(csv.name(), row.line, "health board name is empty");
        }
        return board;
    }

    private static AgeBand requireBand(CsvFile csv, CsvFile.Row row, int column) throws DataFileException {
        try {
            return AgeBand.fromLabel(row.get(column));
        } catch (IllegalArgumentException e) {
            throw new DataFileException(csv.name(), row.line, e.getMessage());
        }
    }

    private static void requireAllBands(String file, int line, String board, Set<AgeBand> present)
            throws DataFileException {
        if (present.size() != BANDS) {
            List<String> missing = new ArrayList<>();
            for (AgeBand b : AgeBand.values()) {
                if (!present.contains(b)) {
                    missing.add(b.label());
                }
            }
            throw new DataFileException(file, line, board + " is missing age band(s) " + missing);
        }
    }
}
