package measles.architecture;

import static org.junit.Assert.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.Test;

/**
 * Checks the layering rules by reading the source files:
 * <ol>
 * <li>the kernel imports nothing outside java.*;</li>
 * <li>the kernel never mentions the domain (infection, immunity, age, measles, person, vaccine);</li>
 * <li>kernel and domain classes contain no printing and no interface code;</li>
 * <li>the domain does not depend on the presentation packages.</li>
 * </ol>
 */
public class ArchitectureTest {

    private static final Path MAIN = Paths.get("src", "main", "java");

    private static List<Path> javaFiles(String pkgPath) throws IOException {
        try (Stream<Path> s = Files.walk(MAIN.resolve(pkgPath))) {
            return s.filter(p -> p.toString().endsWith(".java")).sorted().collect(Collectors.toList());
        }
    }

    private static String read(Path p) throws IOException {
        return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
    }

    @Test
    public void kernelImportsOnlyTheJavaLibrary() throws IOException {
        List<String> bad = new ArrayList<>();
        for (Path p : javaFiles("sim/kernel")) {
            for (String line : Files.readAllLines(p)) {
                String t = line.trim();
                if (t.startsWith("import ") && !t.startsWith("import java.")) {
                    bad.add(p.getFileName() + ": " + t);
                }
            }
        }
        assertTrue("kernel depends on: " + bad, bad.isEmpty());
        assertFalse(javaFiles("sim/kernel").isEmpty());
    }

    @Test
    public void kernelNeverMentionsTheDomain() throws IOException {
        String[] words = {"measles", "infect", "immun", "vaccin", "person", "people", "age", "disease", "health"};
        List<String> bad = new ArrayList<>();
        for (Path p : javaFiles("sim/kernel")) {
            String text = read(p).toLowerCase(Locale.ROOT);
            for (String w : words) {
                // whole-word or prefix match, ignoring words such as "package", "message", "stage"
                if (java.util.regex.Pattern.compile("\\b" + w).matcher(text).find()) {
                    bad.add(p.getFileName() + " mentions '" + w + "'");
                }
            }
        }
        assertTrue(bad.toString(), bad.isEmpty());
    }

    @Test
    public void kernelAndDomainDoNoPrintingAndNoInterfaceCode() throws IOException {
        List<Path> files = new ArrayList<>();
        for (String pkg : new String[] {"sim/kernel", "measles/model", "measles/data", "measles/engine", "measles/stats"}) {
            files.addAll(javaFiles(pkg));
        }
        String[] banned = {"System.out", "System.err", "printStackTrace", "javax.swing", "java.awt"};
        List<String> bad = new ArrayList<>();
        for (Path p : files) {
            String text = read(p);
            for (String b : banned) {
                if (text.contains(b)) {
                    bad.add(p.getFileName() + " uses " + b);
                }
            }
        }
        assertTrue(bad.toString(), bad.isEmpty());
    }

    @Test
    public void domainDoesNotDependOnThePresentationLayer() throws IOException {
        List<String> bad = new ArrayList<>();
        for (String pkg : new String[] {"measles/model", "measles/data", "measles/engine", "measles/stats"}) {
            for (Path p : javaFiles(pkg)) {
                String text = read(p);
                if (text.contains("import measles.cli") || text.contains("import measles.gui")) {
                    bad.add(p.getFileName().toString());
                }
            }
        }
        assertTrue(bad.toString(), bad.isEmpty());
    }

    @Test
    public void modelPackageDoesNotDependOnTheEngineOrData() throws IOException {
        for (Path p : javaFiles("measles/model")) {
            String text = read(p);
            assertFalse(p.getFileName().toString(), text.contains("import measles.engine"));
            assertFalse(p.getFileName().toString(), text.contains("import measles.data"));
        }
    }
}
