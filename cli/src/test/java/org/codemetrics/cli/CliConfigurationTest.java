
package org.codemetrics.cli;

import org.codemetrics.model.FindingSeverity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CliConfigurationTest {

    @TempDir
    Path projectDir;

    @Test
    void acceptsCompleteConfiguration() throws IOException {

        Path rules = Files.writeString(
                projectDir.resolve("rules.txt"),
                "forbid ui -> database");

        Path classpath = Files.createDirectory(
                projectDir.resolve("classes"));

        Path report = projectDir.resolve("report.html");

        var options = ArgumentParser.parseOptions(
                new String[]{
                        projectDir.toString(),
                        "--rules", rules.toString(),
                        "--classpath", classpath.toString(),
                        "--threshold", "LONG_METHOD=50",
                        "--threshold", "LONG_PARAMETER_LIST=5",
                        "--threshold", "GOD_CLASS_LOC=100",
                        "--threshold", "GOD_CLASS_CC=20",
                        "--threshold", "GOD_CLASS_CBO=5",
                        "--threshold", "FEATURE_ENVY=3",
                        "--threshold", "MAX_CLASS_CC=30",
                        "--severity", "GOD_CLASS=ERROR",
                        "--severity", "LONG_METHOD=ERROR",
                        "--severity", "MAX_CLASS_CC=ERROR",
                        "--severity", "UNUSED_PRIVATE_MEMBERS=WARNING",
                        "--html", report.toString()
                });

        assertEquals(projectDir, options.getProjectPath());
        assertEquals(rules, options.getRulesFile());
        assertEquals(List.of(classpath),
                options.getClasspathEntries());

        assertEquals(report, options.getHtmlDestination());

        assertEquals(
                Map.of(
                        "LONG_METHOD", 50.0,
                        "LONG_PARAMETER_LIST", 5.0,
                        "GOD_CLASS_LOC", 100.0,
                        "GOD_CLASS_CC", 20.0,
                        "GOD_CLASS_CBO", 5.0,
                        "FEATURE_ENVY", 3.0,
                        "MAX_CLASS_CC", 30.0),
                options.getQualitySelection().getThresholds());

        var severities = options.getQualitySelection()
                .getSeverities();

        assertEquals(FindingSeverity.ERROR,
                severities.get("LONG_METHOD"));

        assertEquals(FindingSeverity.ERROR,
                severities.get("GOD_CLASS"));

        assertEquals(FindingSeverity.ERROR,
                severities.get("MAX_CLASS_CC"));

        assertEquals(FindingSeverity.WARNING,
                severities.get("UNUSED_PRIVATE_MEMBERS"));

        assertTrue(options.getQualitySelection()
                .getMissingOptionalChecks().isEmpty());
    }

    @Test
    void acceptsExplicitPermissionToSkipChecks() {

        var options = ArgumentParser.parseOptions(
                new String[]{
                        projectDir.toString(),
                        "--allow-skipped"
                });

        assertTrue(options.isAllowSkipped());

        assertEquals(
                List.of(
                        "LONG_METHOD",
                        "LONG_PARAMETER_LIST",
                        "GOD_CLASS",
                        "FEATURE_ENVY",
                        "UNUSED_PRIVATE_MEMBERS",
                        "MAX_CLASS_CC"),
                options.getQualitySelection()
                        .getMissingOptionalChecks());
    }

    @Test
    void doesNotAllowSkippedChecksByDefault() {

        var options = ArgumentParser.parseOptions(
                new String[]{projectDir.toString()});

        assertFalse(options.isAllowSkipped());
    }

    @Test
    void acceptsMultipleClasspathEntries() throws IOException {

        Path first = Files.createDirectory(
                projectDir.resolve("classes1"));

        Path second = Files.createDirectory(
                projectDir.resolve("classes2"));

        var options = ArgumentParser.parseOptions(
                new String[]{
                        projectDir.toString(),
                        "--classpath", first.toString(),
                        "--classpath", second.toString()
                });

        assertEquals(List.of(first, second),
                options.getClasspathEntries());
    }

    @Test
    void enablesUnusedPrivateMembersWithoutThreshold() {

        var options = ArgumentParser.parseOptions(
                new String[]{
                        projectDir.toString(),
                        "--severity", "UNUSED_PRIVATE_MEMBERS=ERROR",
                        "--allow-skipped"
                });

        assertEquals(FindingSeverity.ERROR,
                options.getQualitySelection()
                        .getSeverities()
                        .get("UNUSED_PRIVATE_MEMBERS"));

        assertFalse(options.getQualitySelection()
                .getMissingOptionalChecks()
                .contains("UNUSED_PRIVATE_MEMBERS"));
    }

    @Test
    void leavesUnusedPrivateMembersDisabledByDefault() {

        var options = ArgumentParser.parseOptions(
                new String[]{projectDir.toString()});

        assertFalse(options.getQualitySelection()
                .getSeverities()
                .containsKey("UNUSED_PRIVATE_MEMBERS"));
    }

    @Test
    void rejectsInvalidThresholds() {

        for (String value : List.of(
                "LONG_METHOD=-1",
                "LONG_METHOD=2.5",
                "LONG_METHOD=invalid",
                "UNKNOWN=10",
                "LONG_METHOD=NaN",
                "LONG_METHOD",
                "FEATURE_ENVY=-1",
                "MAX_CLASS_CC=2.5",
                "UNUSED_PRIVATE_MEMBERS=10")) {

            assertInvalid("--threshold", value);
        }
    }

    @Test
    void rejectsInvalidSeverity() {

        assertInvalid(
                "--severity", "LONG_METHOD=INVALID");
    }

    @Test
    void rejectsMissingMandatoryThreshold() {

        assertInvalid(
                "--severity", "LONG_METHOD=ERROR",
                "--allow-skipped");
    }

    @Test
    void rejectsMissingMandatoryComplexityThreshold() {

        assertInvalid(
                "--severity", "MAX_CLASS_CC=ERROR",
                "--allow-skipped");
    }

    @Test
    void rejectsMissingMandatoryFeatureEnvyThreshold() {

        assertInvalid(
                "--severity", "FEATURE_ENVY=ERROR",
                "--allow-skipped");
    }

    @Test
    void rejectsMissingRulesFile() {

        assertInvalid(
                "--rules",
                projectDir.resolve("missing.txt").toString());
    }

    @Test
    void rejectsMissingClasspathEntry() {

        assertInvalid(
                "--classpath",
                projectDir.resolve("missing.jar").toString());
    }

    @Test
    void rejectsUnknownOptions() {

        assertInvalid("--unknown", "value");
    }

    @Test
    void rejectsMissingOptionValue() {

        assertInvalid("--html");
    }

    @Test
    void rejectsDuplicateThresholds() {

        assertInvalid(
                "--threshold", "LONG_METHOD=50",
                "--threshold", "LONG_METHOD=100");
    }

    private void assertInvalid(String... arguments) {

        String[] args = new String[arguments.length + 1];

        args[0] = projectDir.toString();

        System.arraycopy(
                arguments, 0,
                args, 1,
                arguments.length);

        assertThrows(
                IllegalArgumentException.class,
                () -> ArgumentParser.parseOptions(args));
    }
}
