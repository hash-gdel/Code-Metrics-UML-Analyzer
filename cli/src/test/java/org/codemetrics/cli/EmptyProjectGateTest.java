package org.codemetrics.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EmptyProjectGateTest {

    @TempDir
    Path projectDir;

    @Test
    void rejectsEmptyProjectWithMandatoryComplexityCheck() {
        assertEquals(4, run(
                "--threshold", "MAX_CLASS_CC=35",
                "--severity", "MAX_CLASS_CC=ERROR",
                "--allow-skipped"));
    }

    @Test
    void rejectsEmptyProjectWithArchitectureRules()
            throws IOException {

        Path rules = projectDir.resolve("rules.txt");
        Files.writeString(rules, "forbid ui -> database");

        assertEquals(4, run(
                "--rules", rules.toString(),
                "--allow-skipped"));
    }

    @Test
    void allowsEmptyProjectWithoutMandatoryChecks() {
        assertEquals(0, run("--allow-skipped"));
    }

    @Test
    void allowsEmptyProjectWithOptionalComplexityCheck() {
        assertEquals(0, run(
                "--threshold", "MAX_CLASS_CC=35",
                "--severity", "MAX_CLASS_CC=WARNING",
                "--allow-skipped"));
    }

    private int run(String... options) {
        String[] args = new String[options.length + 1];
        args[0] = projectDir.toString();

        System.arraycopy(options, 0, args, 1, options.length);

        return Main.run(args,
                new PrintStream(new ByteArrayOutputStream()));
    }
}