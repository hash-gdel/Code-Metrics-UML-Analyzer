
package org.codemetrics.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class GodClassCliTest {

    @TempDir
    Path directory;

    private final ByteArrayOutputStream output =
            new ByteArrayOutputStream();

    @Test
    void helpDocumentsGodClassConfiguration() {

        assertEquals(0, Main.run(
                new String[]{"--help"},
                new PrintStream(output)));

        String help = output.toString();

        assertTrue(help.contains("GOD_CLASS_LOC"));
        assertTrue(help.contains("GOD_CLASS_CC"));
        assertTrue(help.contains("GOD_CLASS_CBO"));
        assertTrue(help.contains("GOD_CLASS"));
    }

    @Test
    void rejectsIncompleteMandatoryGodClass() {

        assertEquals(3, Main.run(
                new String[]{
                        directory.toString(),
                        "--threshold", "GOD_CLASS_LOC=100",
                        "--severity", "GOD_CLASS=ERROR",
                        "--allow-skipped"
                },
                new PrintStream(output)));
    }

    @Test
    void detectsMandatoryGodClassViolation()
            throws Exception {

        Files.writeString(
                directory.resolve("Repository.java"),
                "class Repository {}");

        Files.writeString(
                directory.resolve("Service.java"),
                """
                class Service {

                    Repository repository;

                    int calculate(int value) {

                        if (value > 0) {
                            return value;
                        }

                        return 0;
                    }
                }
                """);

        assertEquals(2, Main.run(
                new String[]{
                        directory.toString(),
                        "--threshold", "LONG_METHOD=50",
                        "--threshold", "LONG_PARAMETER_LIST=5",
                        "--threshold", "GOD_CLASS_LOC=0",
                        "--threshold", "GOD_CLASS_CC=0",
                        "--threshold", "GOD_CLASS_CBO=0",
                        "--severity", "GOD_CLASS=ERROR",
                        "--allow-skipped"
                },
                new PrintStream(output)));
    }
}
