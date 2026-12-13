package org.codemetrics.cli;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class CliConfiguredRunnerTest {

    @TempDir
    Path projectDir;

    private final ByteArrayOutputStream output =
            new ByteArrayOutputStream();

    private CliResult successfulResult() {

        ProjectModel project = new ProjectModel(
                projectDir,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of());

        AnalysisResult result = new AnalysisResult(
                project,
                new MetricsReport(List.of()),
                new QualityReport(
                        List.of(),
                        List.of(),
                        List.of()));

        return new CliResult(
                Optional.of(result),
                ExitCode.SUCCESS);
    }

    @Test
    void forwardsCompleteConfiguration() {

        AtomicReference<ArgumentParser.Options> received =
                new AtomicReference<>();

        CliRunner runner = CliRunner.configured(
                options -> {

                    received.set(options);

                    return successfulResult();
                },
                new PrintStream(output),
                null);

        int code = runner.run(new String[]{
                projectDir.toString(),
                "--threshold", "LONG_METHOD=50",
                "--threshold", "LONG_PARAMETER_LIST=5",
                "--threshold", "GOD_CLASS_LOC=100",
                "--threshold", "GOD_CLASS_CC=20",
                "--threshold", "GOD_CLASS_CBO=5",
                "--severity", "GOD_CLASS=ERROR",
                "--severity", "LONG_METHOD=ERROR"
        });

        assertEquals(0, code);

        assertNotNull(received.get());

        assertEquals(
                projectDir,
                received.get().getProjectPath());

        assertEquals(
                Map.of(
                        "LONG_METHOD", 50.0,
                        "LONG_PARAMETER_LIST", 5.0,
                        "GOD_CLASS_LOC", 100.0,
                        "GOD_CLASS_CC", 20.0,
                        "GOD_CLASS_CBO", 5.0),
                received.get().getQualitySelection()
                        .getThresholds());

        assertEquals(
                FindingSeverity.ERROR,
                received.get().getQualitySelection()
                        .getSeverities().get("LONG_METHOD"));

        assertEquals(
                FindingSeverity.ERROR,
                received.get().getQualitySelection()
                        .getSeverities().get("GOD_CLASS"));
    }

    @Test
    void refusesUnconfirmedSkippedChecks() {

        CliRunner runner = CliRunner.configured(
                options -> fail("Analysis must not run"),
                new PrintStream(output),
                null);

        int code = runner.run(new String[]{
                projectDir.toString()
        });

        assertEquals(3, code);

        assertTrue(output.toString().contains(
                "Missing optional thresholds"));

        assertTrue(output.toString().contains(
                "--allow-skipped"));
    }

    @Test
    void respectsExplicitPermissionToSkip() {

        CliRunner runner = CliRunner.configured(
                options -> {

                    assertTrue(options.isAllowSkipped());

                    assertTrue(output.toString().contains(
                            "Missing optional thresholds"));

                    assertEquals(
                            List.of(
                                    "LONG_METHOD",
                                    "LONG_PARAMETER_LIST",
                                    "GOD_CLASS"),
                            options.getQualitySelection()
                                    .getMissingOptionalChecks());

                    return successfulResult();
                },
                new PrintStream(output),
                null);

        int code = runner.run(new String[]{
                projectDir.toString(),
                "--allow-skipped"
        });

        assertEquals(0, code);
    }

    @Test
    void cannotSkipMandatoryChecks() {

        CliRunner runner = CliRunner.configured(
                options -> fail("Analysis must not run"),
                new PrintStream(output),
                null);

        int code = runner.run(new String[]{
                projectDir.toString(),
                "--severity", "LONG_METHOD=ERROR",
                "--allow-skipped"
        });

        assertEquals(3, code);

        assertTrue(output.toString().contains(
                "Missing threshold for mandatory check"));
    }

    @Test
    void displaysHelpWithoutRunningAnalysis() {

        CliRunner runner = CliRunner.configured(
                options -> fail("Analysis must not run"),
                new PrintStream(output),
                null);

        assertEquals(0,
                runner.run(new String[]{"--help"}));

        String text = output.toString();

        assertTrue(text.contains("Usage:"));
        assertTrue(text.contains("--threshold"));
        assertTrue(text.contains("--severity"));
        assertTrue(text.contains("--allow-skipped"));
        assertTrue(text.contains("--classpath"));
        assertTrue(text.contains("--rules"));
        assertTrue(text.contains("--html"));
    }
}
