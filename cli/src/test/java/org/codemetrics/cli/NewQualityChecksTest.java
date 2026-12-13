
package org.codemetrics.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class NewQualityChecksTest {

    @TempDir
    Path projectDir;

    private final ByteArrayOutputStream output =
            new ByteArrayOutputStream();

    @Test
    void detectsFeatureEnvy() throws IOException {

        writeSource("Example.java", """
                class Target {
                    int value;
                    void update() {}
                }

                class Example {
                    void work(Target target) {
                        target.value = 1;
                        target.update();
                    }
                }
                """);

        assertEquals(2, run(
                "--threshold", "FEATURE_ENVY=1",
                "--severity", "FEATURE_ENVY=ERROR",
                "--allow-skipped"));

        assertTrue(output.toString()
                .contains("Quality findings: 1"));
    }

    @Test
    void detectsUnusedPrivateMembers() throws IOException {

        writeSource("Example.java", """
                class Example {
                    private int unused;
                }
                """);

        assertEquals(2, run(
                "--severity", "UNUSED_PRIVATE_MEMBERS=ERROR",
                "--allow-skipped"));

        assertTrue(output.toString()
                .contains("Quality findings: 1"));
    }

    @Test
    void respectsDisabledUnusedPrivateMembers()
            throws IOException {

        writeSource("Example.java", """
                class Example {
                    private int unused;
                }
                """);

        assertEquals(0, run("--allow-skipped"));

        assertTrue(output.toString()
                .contains("Quality findings: 0"));
    }

    @Test
    void rejectsExcessiveClassComplexity()
            throws IOException {

        writeSource("Example.java", """
                class Example {
                    void work(int n) {
                        if (n > 0) {
                            n--;
                        }
                    }
                }
                """);

        assertEquals(2, run(
                "--threshold", "MAX_CLASS_CC=1",
                "--severity", "MAX_CLASS_CC=ERROR",
                "--allow-skipped"));
    }

    @Test
    void acceptsComplexityEqualToThreshold()
            throws IOException {

        writeSource("Example.java", """
                class Example {
                    void work(int n) {
                        if (n > 0) {
                            n--;
                        }
                    }
                }
                """);

        assertEquals(0, run(
                "--threshold", "MAX_CLASS_CC=2",
                "--severity", "MAX_CLASS_CC=ERROR",
                "--allow-skipped"));
    }

    @Test
    void rejectsIncompleteMandatoryAnalysis()
            throws IOException {

        writeSource("Broken.java", """
                class Broken {
                    void work() {
                        int x = ;
                    }
                }
                """);

        assertEquals(4, run(
                "--threshold", "MAX_CLASS_CC=10",
                "--severity", "MAX_CLASS_CC=ERROR",
                "--allow-skipped"));
    }

    private int run(String... options) {

        String[] args = new String[options.length + 1];

        args[0] = projectDir.toString();

        System.arraycopy(
                options, 0,
                args, 1,
                options.length);

        return Main.run(args, new PrintStream(output));
    }

    private void writeSource(String name, String content)
            throws IOException {

        Files.writeString(
                projectDir.resolve(name), content);
    }
}
