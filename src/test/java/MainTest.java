import es.upm.inventorymanagement.Main;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class MainTest {
    @TempDir
    Path tempDir;

    @Test
    void mt01_validFile() throws Exception {
        Result result = runFile("valid input.txt", "help\n");
        assertNormalExit(result);
        assertHelp(result);
    }

    @Test
    void mt02_commandsExecuteSequentially() throws Exception {
        Result result = runFile("sequential.txt", "warehouse W01 Madrid\nitem P01 Milk Dairy\nwarehouse W01 Barcelona\nitem P01 Bread Bakery\nhelp");
        assertNormalExit(result);
        assertHelp(result);
        String output = result.stdout().toLowerCase(Locale.ROOT);
        int warehouseError = output.indexOf("already exists");
        int productError = output.indexOf("already exists", warehouseError + "already exists".length());
        int help = output.indexOf("warehouse <warehouse_id> <name>");
        assertTrue(warehouseError >= 0 && productError > warehouseError && help > productError, result.stdout());
        assertTrue(output.substring(0, warehouseError).contains("w01"), result.stdout());
        assertTrue(output.substring(warehouseError, productError).contains("p01"), result.stdout());
    }

    @Test
    void mt03_emptyFile() throws Exception {
        Result result = runFile("empty.txt", "");
        assertNormalExit(result);
        assertTrue(result.stdout().isBlank(), result.stdout());
    }

    @Test
    void mt04_ignoreEmptyLines() throws Exception {
        Result baseline = runFile("baseline.txt", "help\n");
        Result result = runFile("empty-lines.txt", "\n\nhelp\n\n");
        assertNormalExit(baseline);
        assertNormalExit(result);
        assertHelp(baseline);
        assertEquals(baseline.stdout(), result.stdout());
    }

    @Test
    void mt05_formatErrorDoesNotStopFile() throws Exception {
        Result result = runFile("invalid-spacing.txt", "warehouse  W01 Madrid\nhelp\n");
        assertNormalExit(result);
        assertErrorBeforeHelp(result);
    }

    @Test
    void mt06_businessErrorDoesNotStopFile() throws Exception {
        Result result = runFile("duplicate.txt", "warehouse W01 Madrid\nwarehouse W01 Barcelona\nhelp\n");
        assertNormalExit(result);
        assertHelp(result);
        String output = result.stdout().toLowerCase(Locale.ROOT);
        int error = output.indexOf("already exists");
        assertTrue(error >= 0 && error < output.indexOf("warehouse <warehouse_id> <name>"), result.stdout());
    }

    @Test
    void mt07_missingInputArgument() throws Exception {
        Result result = run();
        assertInvocationError(result);
    }

    @Test
    void mt08_excessInputArguments() throws Exception {
        Path input = Files.writeString(tempDir.resolve("input.txt"), "help\n");
        Result result = run(input.toString(), "extra");
        assertInvocationError(result);
        assertFalse(result.stdout().contains("warehouse <warehouse_id> <name>"));
    }

    @Test
    void mt09_nonexistentInputFile() throws Exception {
        Result result = run(tempDir.resolve("does-not-exist.txt").toString());
        assertInvocationError(result);
    }

    @Test
    void mt10_stateNotPersistedBetweenRuns() throws Exception {
        String content = "warehouse W01 Madrid\nitem P01 Milk Dairy\nhelp\n";
        Result first = runFile("first.txt", content);
        Result second = runFile("second.txt", content);
        assertNormalExit(first);
        assertNormalExit(second);
        assertHelp(first);
        assertHelp(second);
        assertFalse(first.stdout().toLowerCase(Locale.ROOT).contains("already exists"), first.stdout());
        assertFalse(second.stdout().toLowerCase(Locale.ROOT).contains("already exists"), second.stdout());
        assertEquals(first.stdout(), second.stdout());
    }

    @Test
    void mt11_stockReportThroughInputFile() throws Exception {
        Result result = runFile("stock-report.txt", "warehouse WH_A Madrid\nitem SKU_MILK Milk Dairy\nstockin WH_A SKU_MILK 17 20000102\nreport WH_A\n");
        assertNormalExit(result);
        String output = result.stdout();
        assertAll(
                () -> assertTrue(output.contains("WH_A"), output),
                () -> assertTrue(output.contains("SKU_MILK"), output),
                () -> assertTrue(output.contains("Milk"), output),
                () -> assertTrue(output.contains("Dairy"), output),
                () -> assertTrue(Pattern.compile("(?<![0-9])17(?![0-9])").matcher(output).find(), output),
                () -> assertTrue(output.contains("20000102") || output.contains("2000-01-02"), output),
                () -> assertTrue(Pattern.compile("(?<![0-9])1(?![0-9])").matcher(output).find(), output));
    }

    private Result runFile(String fileName, String content) throws Exception {
        Path file = Files.writeString(tempDir.resolve(fileName), content, StandardCharsets.UTF_8);
        return run(file.toString());
    }

    private Result run(String... args) throws Exception {
        String executable = System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java";
        List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", executable).toString());

        // The JVM launched by ProcessBuilder does not inherit the parent's JaCoCo agent.
        // Forward the Maven/Surefire agent so es.upm.inventorymanagement.Main's branches reach the same exec file.
        // Use the normal JaCoCo file output and append=true in the Maven configuration.
        for (String arg : ManagementFactory.getRuntimeMXBean().getInputArguments()) {
            if (arg.startsWith("-javaagent:") && arg.toLowerCase(Locale.ROOT).contains("jacoco")) {
                command.add(arg.replace("append=false", "append=true"));
            }
        }
        command.add("-cp");
        command.add(Path.of(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString());
        command.add(Main.class.getName());
        command.addAll(Arrays.asList(args));

        Path stdout = Files.createTempFile(tempDir, "stdout-", ".txt");
        Path stderr = Files.createTempFile(tempDir, "stderr-", ".txt");
        Process process = new ProcessBuilder(command)
                .redirectOutput(stdout.toFile())
                .redirectError(stderr.toFile())
                .start();
        try {
            process.getOutputStream().close(); // No interactive input is supplied.
            if (!process.waitFor(30, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                fail("Application did not terminate after processing the file");
            }
            return new Result(process.exitValue(), Files.readString(stdout), Files.readString(stderr));
        } finally {
            if (process.isAlive()) process.destroyForcibly();
        }
    }

    private void assertNormalExit(Result result) {
        assertEquals(0, result.exitCode(), result.stdout() + "\n" + result.stderr());
        assertTrue(result.stderr().isBlank(), result.stderr());
    }

    private void assertInvocationError(Result result) {
        assertEquals(1, result.exitCode(), result.stdout() + "\n" + result.stderr());
        assertTrue(result.stdout().toLowerCase(Locale.ROOT).contains("error"), result.stdout());
        assertTrue(result.stderr().isBlank(), result.stderr());
    }

    private void assertHelp(Result result) {
        assertTrue(result.stdout().contains("warehouse <warehouse_id> <name>"), result.stdout());
        assertTrue(result.stdout().contains("report <warehouse_id|ALL>"), result.stdout());
    }

    private void assertErrorBeforeHelp(Result result) {
        assertHelp(result);
        String output = result.stdout().toLowerCase(Locale.ROOT);
        int error = output.indexOf("error");
        assertTrue(error >= 0 && error < output.indexOf("warehouse <warehouse_id> <name>"), result.stdout());
    }

    private record Result(int exitCode, String stdout, String stderr) {}
}
