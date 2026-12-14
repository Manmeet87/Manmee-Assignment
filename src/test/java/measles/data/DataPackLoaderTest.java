package measles.data;

import static org.junit.Assert.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import measles.model.AgeBand;
import measles.model.ImmunitySource;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * Data-file validation. Each test copies the real data pack into a temporary
 * folder, breaks one thing, and checks the loader refuses it with a message
 * naming the file and, where there is one, the line.
 */
public class DataPackLoaderTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private Path dir;

    @Before
    public void copyRealData() throws IOException {
        dir = tmp.newFolder("pack").toPath();
        for (String f : new String[] {"population.csv", "vaccination.csv", "contact-matrix.csv"}) {
            Files.copy(Paths.get("data", f), dir.resolve(f));
        }
    }

    private DataFileException loadExpectingFailure() {
        try {
            new DataPackLoader().load(dir);
            fail("the loader accepted a broken data pack");
            return null;
        } catch (DataFileException e) {
            return e;
        }
    }

    private void replaceLine(String file, int lineNo, String text) throws IOException {
        Path p = dir.resolve(file);
        List<String> lines = Files.readAllLines(p, StandardCharsets.UTF_8);
        lines.set(lineNo - 1, text);
        Files.write(p, lines, StandardCharsets.UTF_8);
    }

    private void deleteLine(String file, int lineNo) throws IOException {
        Path p = dir.resolve(file);
        List<String> lines = Files.readAllLines(p, StandardCharsets.UTF_8);
        lines.remove(lineNo - 1);
        Files.write(p, lines, StandardCharsets.UTF_8);
    }

    @Test
    public void realDataPackLoads() throws Exception {
        DataPack d = new DataPackLoader().load(dir);
        assertEquals(7, d.boardNames().size());
        assertEquals("Aneurin Bevan UHB", d.boardNames().get(0));
        HealthBoard cv = d.board("Cardiff and Vale UHB");
        assertEquals(Integer.valueOf(9536), cv.population().get(AgeBand.AGE_0_1));
        assertEquals(0.068, cv.mixes().get(AgeBand.AGE_5_15).proportion(ImmunitySource.NONE), 1e-12);
        assertEquals(8.26404620, d.contactMatrix().rate(AgeBand.AGE_5_15, AgeBand.AGE_5_15), 1e-12);
        assertEquals(0.30362710, d.contactMatrix().rate(AgeBand.AGE_0_1, AgeBand.AGE_57_64), 1e-12);
    }

    @Test
    public void boardsCanBeChosenByNamePartOrNumber() throws Exception {
        DataPack d = new DataPackLoader().load(dir);
        assertEquals("Swansea Bay UHB", d.board("swansea").name());
        assertEquals("Powys Teaching UHB", d.board("6").name());
        assertEquals("Cardiff and Vale UHB", d.board("CARDIFF AND VALE UHB").name());
    }

    @Test(expected = IllegalArgumentException.class)
    public void ambiguousBoardNameIsRejected() throws Exception {
        new DataPackLoader().load(dir).board("UHB");
    }

    @Test
    public void missingFileIsReported() throws IOException {
        Files.delete(dir.resolve("vaccination.csv"));
        DataFileException e = loadExpectingFailure();
        assertEquals("vaccination.csv", e.getFileName());
        assertTrue(e.getMessage(), e.getMessage().contains("not found"));
    }

    @Test
    public void emptyFileIsReported() throws IOException {
        Files.write(dir.resolve("population.csv"), new byte[0]);
        assertTrue(loadExpectingFailure().getMessage().contains("empty"));
    }

    @Test
    public void headerOnlyFileIsReported() throws IOException {
        Files.write(dir.resolve("population.csv"), List.of("health_board,age_band,population"));
        assertTrue(loadExpectingFailure().getMessage().contains("no data rows"));
    }

    @Test
    public void wrongHeaderIsReported() throws IOException {
        replaceLine("population.csv", 1, "board,band,people");
        DataFileException e = loadExpectingFailure();
        assertEquals(1, e.getLine());
        assertTrue(e.getMessage().contains("header should be"));
    }

    @Test
    public void wrongNumberOfFieldsIsReported() throws IOException {
        replaceLine("population.csv", 5, "Aneurin Bevan UHB,16-24y");
        DataFileException e = loadExpectingFailure();
        assertEquals(5, e.getLine());
        assertTrue(e.getMessage().contains("expected 3"));
    }

    @Test
    public void wordWhereANumberShouldBeIsReported() throws IOException {
        replaceLine("population.csv", 3, "Aneurin Bevan UHB,2-4y,lots");
        DataFileException e = loadExpectingFailure();
        assertEquals(3, e.getLine());
        assertTrue(e.getMessage().contains("whole number"));
    }

    @Test
    public void negativePopulationIsReported() throws IOException {
        replaceLine("population.csv", 4, "Aneurin Bevan UHB,5-15y,-5");
        assertTrue(loadExpectingFailure().getMessage().contains("negative"));
    }

    @Test
    public void unknownAgeBandIsReported() throws IOException {
        replaceLine("population.csv", 2, "Aneurin Bevan UHB,0-2y,11330");
        DataFileException e = loadExpectingFailure();
        assertEquals(2, e.getLine());
        assertTrue(e.getMessage().contains("unknown age band"));
    }

    @Test
    public void duplicateRowIsReported() throws IOException {
        replaceLine("population.csv", 3, "Aneurin Bevan UHB,0-1y,11330");
        assertTrue(loadExpectingFailure().getMessage().contains("more than once"));
    }

    @Test
    public void missingBandIsReported() throws IOException {
        deleteLine("population.csv", 10); // Aneurin Bevan 65+y
        assertTrue(loadExpectingFailure().getMessage().contains("missing age band"));
    }

    @Test
    public void percentagesThatDoNotSumTo100AreReported() throws IOException {
        replaceLine("vaccination.csv", 3, "Aneurin Bevan UHB,2-4y,8.9,81.1,0.0,0.0");
        DataFileException e = loadExpectingFailure();
        assertEquals("vaccination.csv", e.getFileName());
        assertEquals(3, e.getLine());
        assertTrue(e.getMessage().contains("sum to 100"));
    }

    @Test
    public void percentageAbove100IsReported() throws IOException {
        replaceLine("vaccination.csv", 2, "Aneurin Bevan UHB,0-1y,120.0,0.0,0.0,0.0");
        assertTrue(loadExpectingFailure().getMessage().contains("between"));
    }

    @Test
    public void boardMissingFromVaccinationIsReported() throws IOException {
        Path p = dir.resolve("vaccination.csv");
        List<String> lines = Files.readAllLines(p);
        lines.removeIf(l -> l.startsWith("Powys"));
        Files.write(p, lines);
        DataFileException e = loadExpectingFailure();
        assertTrue(e.getMessage(), e.getMessage().contains("Powys Teaching UHB"));
    }

    @Test
    public void extraBoardInVaccinationIsReported() throws IOException {
        Path p = dir.resolve("vaccination.csv");
        List<String> lines = Files.readAllLines(p);
        for (AgeBand b : AgeBand.values()) {
            lines.add("Atlantis UHB," + b.label() + ",100,0,0,0");
        }
        Files.write(p, lines);
        assertTrue(loadExpectingFailure().getMessage().contains("Atlantis"));
    }

    @Test
    public void contactMatrixWithAMissingRowIsReported() throws IOException {
        deleteLine("contact-matrix.csv", 10);
        DataFileException e = loadExpectingFailure();
        assertEquals("contact-matrix.csv", e.getFileName());
        assertTrue(e.getMessage().contains("9 data rows"));
    }

    @Test
    public void contactMatrixRowsOutOfOrderAreReported() throws IOException {
        Path p = dir.resolve("contact-matrix.csv");
        List<String> lines = Files.readAllLines(p);
        String row2 = lines.get(1);
        lines.set(1, lines.get(2));
        lines.set(2, row2);
        Files.write(p, lines);
        assertTrue(loadExpectingFailure().getMessage().contains("same order"));
    }

    @Test
    public void contactMatrixWithBadNumberIsReported() throws IOException {
        replaceLine("contact-matrix.csv", 4,
                "5-15y,0.13738624,0.37834526,eight,1.32302640,0.55818340,2.97397800,1.00737010,0.51065070,0.85798860");
        DataFileException e = loadExpectingFailure();
        assertEquals(4, e.getLine());
        assertTrue(e.getMessage().contains("must be a number"));
    }

    @Test
    public void folderThatIsAFileIsReported() throws IOException {
        Files.delete(dir.resolve("population.csv"));
        Files.createDirectory(dir.resolve("population.csv"));
        assertTrue(loadExpectingFailure().getMessage().contains("directory"));
    }

    @Test
    public void byteOrderMarkAndBlankLinesAreTolerated() throws Exception {
        Path p = dir.resolve("population.csv");
        String text = "﻿" + new String(Files.readAllBytes(p), StandardCharsets.UTF_8) + "\n\n";
        Files.write(p, text.getBytes(StandardCharsets.UTF_8));
        assertEquals(7, new DataPackLoader().load(dir).boardNames().size());
    }
}
