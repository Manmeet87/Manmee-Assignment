package measles.cli;

import static org.junit.Assert.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import measles.engine.ScenarioConfig;
import measles.model.EffectivenessSet;
import org.junit.Test;

/** Parsing every option of requirement 10, rejecting bad ones, and the exit codes. */
public class CommandLineTest {

    @Test
    public void defaultsAreSensible() throws Exception {
        CommandLineOptions o = CommandLineOptions.parse(new String[0]);
        assertTrue(o.allBoards());
        assertEquals(100, o.runs());
        assertEquals(0.15, o.p(), 0);
        assertEquals(EffectivenessSet.A, o.set());
        assertFalse(o.isolation());
        assertFalse(o.catchUp());
        assertFalse(o.fullySusceptible());
    }

    @Test
    public void everyRequiredSettingCanBeGiven() throws Exception {
        CommandLineOptions o = CommandLineOptions.parse(new String[] {
            "--board", "Swansea", "--runs", "250", "--seed", "99", "--p", "0.16", "--set", "B",
            "--isolation", "on", "--catchup", "on", "--coverage", "0.8", "--susceptible", "off"});
        ScenarioConfig c = o.toConfig("Swansea Bay UHB");
        assertEquals("Swansea", o.board());
        assertEquals(250, c.runs());
        assertEquals(99, c.baseSeed());
        assertEquals(0.16, c.transmissionProbability(), 0);
        assertEquals(EffectivenessSet.B, c.effectiveness());
        assertTrue(c.caseIsolation());
        assertTrue(c.catchUp());
        assertEquals(0.8, c.catchUpCoverage(), 0);
        assertFalse(c.fullySusceptible());
    }

    @Test
    public void calibrationGridIsParsed() throws Exception {
        CommandLineOptions o = CommandLineOptions.parse(new String[] {"--calibrate", "0.1:0.2:0.05"});
        assertEquals(CommandLineOptions.Mode.CALIBRATE, o.mode());
        assertEquals(0.1, o.calFrom(), 0);
        assertEquals(0.2, o.calTo(), 0);
        assertEquals(0.05, o.calStep(), 0);
    }

    @Test(expected = UsageException.class)
    public void unknownOptionIsRejected() throws Exception {
        CommandLineOptions.parse(new String[] {"--colour", "blue"});
    }

    @Test(expected = UsageException.class)
    public void missingValueIsRejected() throws Exception {
        CommandLineOptions.parse(new String[] {"--runs"});
    }

    @Test(expected = UsageException.class)
    public void wordForANumberIsRejected() throws Exception {
        CommandLineOptions.parse(new String[] {"--runs", "lots"});
    }

    @Test(expected = UsageException.class)
    public void onOffMustBeOnOrOff() throws Exception {
        CommandLineOptions.parse(new String[] {"--isolation", "maybe"});
    }

    @Test(expected = UsageException.class)
    public void setMustBeAOrB() throws Exception {
        CommandLineOptions.parse(new String[] {"--set", "C"});
    }

    @Test(expected = UsageException.class)
    public void badCalibrationGridIsRejected() throws Exception {
        CommandLineOptions.parse(new String[] {"--calibrate", "0.1-0.2"});
    }

    private static int exitCode(String... args) {
        PrintStream sink = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8);
        return Main.run(args, new ConsoleReporter(sink, sink));
    }

    @Test
    public void exitCodesDistinguishTheKindsOfFailure() {
        assertEquals(Main.OK, exitCode("--help"));
        assertEquals(Main.BAD_USAGE, exitCode("--frobnicate"));
        assertEquals(Main.BAD_USAGE, exitCode("--board", "Atlantis", "--runs", "1"));
        assertEquals(Main.BAD_USAGE, exitCode("--board", "Powys", "--p", "2"));
        assertEquals(Main.BAD_DATA, exitCode("--data", "no/such/folder"));
    }

    @Test
    public void smallRunPrintsAResultTable() {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(buf, true, StandardCharsets.UTF_8);
        PrintStream sink = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8);
        int code = Main.run(new String[] {"--board", "Powys", "--runs", "2", "--threads", "1"},
                new ConsoleReporter(out, sink));
        assertEquals(Main.OK, code);
        String text = buf.toString(StandardCharsets.UTF_8);
        assertTrue(text.contains("Powys Teaching"));
        assertTrue(text.contains("P(ob)"));
    }
}
