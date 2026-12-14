package measles.cli;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import measles.data.DataFileException;
import measles.engine.ExperimentResult;
import measles.engine.RunResult;
import measles.model.AgeBand;

/**
 * Writes one line per run for one or more experiments, so results can be
 * checked in a spreadsheet. Uses try-with-resources so the file is always
 * closed, and reports any failure as a {@link DataFileException}.
 */
public final class ResultsCsvWriter {

    /**
     * @throws DataFileException if the file cannot be created or written
     */
    public void write(Path file, List<ExperimentResult> experiments) throws DataFileException {
        String name = file.getFileName().toString();
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (BufferedWriter bw = Files.newBufferedWriter(file, StandardCharsets.UTF_8);
                 PrintWriter out = new PrintWriter(bw)) {
                StringBuilder header = new StringBuilder(
                        "health_board,run,seed,p,set,isolation,catch_up,coverage,susceptible_at_start,"
                        + "total_cases,attack_rate,outbreak,peak_daily_cases,peak_day,duration,hit_cap,"
                        + "detected,seed_secondary_cases");
                for (AgeBand b : AgeBand.values()) {
                    header.append(",cases_").append(b.label());
                }
                out.println(header);
                for (ExperimentResult e : experiments) {
                    for (RunResult r : e.runs()) {
                        StringBuilder line = new StringBuilder();
                        line.append(e.board().name()).append(',')
                            .append(r.runIndex()).append(',')
                            .append(r.seed()).append(',')
                            .append(fmt(e.config().transmissionProbability())).append(',')
                            .append(e.config().effectiveness().displayName().charAt(0)).append(',')
                            .append(e.config().caseIsolation()).append(',')
                            .append(e.config().catchUp()).append(',')
                            .append(fmt(e.config().catchUpCoverage())).append(',')
                            .append(r.susceptibleAtStart()).append(',')
                            .append(r.totalCases()).append(',')
                            .append(fmt(r.attackRate())).append(',')
                            .append(r.isOutbreak()).append(',')
                            .append(r.peakDailyCases()).append(',')
                            .append(r.peakDay()).append(',')
                            .append(r.duration()).append(',')
                            .append(r.hitCap()).append(',')
                            .append(r.totalDetected()).append(',')
                            .append(r.seedSecondaryCases());
                        for (AgeBand b : AgeBand.values()) {
                            line.append(',').append(r.ageDistribution().get(b));
                        }
                        out.println(line);
                    }
                }
                if (out.checkError()) {
                    throw new IOException("write failed");
                }
            }
        } catch (IOException e) {
            throw new DataFileException(name, "could not be written (" + e.getMessage() + ")", e);
        }
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.6f", v);
    }
}
