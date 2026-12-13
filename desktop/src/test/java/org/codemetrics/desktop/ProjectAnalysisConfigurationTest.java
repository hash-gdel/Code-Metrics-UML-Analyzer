package org.codemetrics.desktop;

import org.codemetrics.application.configuration.QualityCheckSelection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProjectAnalysisConfigurationTest {

    @TempDir
    Path directory;

    private final QualityCheckSelection quality =
            new QualityCheckSelection(
                    Map.of(), Map.of());

    @Test
    void acceptsEmptyConfiguration() {

        ProjectAnalysisConfiguration config =
                ProjectAnalysisConfiguration.parse(
                        quality, "", "");

        assertTrue(config.rules().isEmpty());
        assertTrue(config.classpathEntries().isEmpty());
    }

    @Test
    void loadsArchitectureRules() throws Exception {

        Path rules = directory.resolve("rules.txt");

        Files.writeString(
                rules, "forbid ui -> database");

        ProjectAnalysisConfiguration config =
                ProjectAnalysisConfiguration.parse(
                        quality, rules.toString(), "");

        assertEquals(1, config.rules().size());

        assertEquals("ui",
                config.rules().get(0).getSourcePackage());

        assertEquals("database",
                config.rules().get(0).getTargetPackage());
    }

    @Test
    void rejectsInvalidRules() throws Exception {

        Path rules = directory.resolve("rules.txt");

        Files.writeString(rules, "invalid rule");

        assertThrows(
                IllegalArgumentException.class,
                () -> ProjectAnalysisConfiguration.parse(
                        quality, rules.toString(), ""));
    }

    @Test
    void rejectsMissingRulesFile() {

        assertThrows(
                IllegalArgumentException.class,
                () -> ProjectAnalysisConfiguration.parse(
                        quality,
                        directory.resolve("missing.txt").toString(),
                        ""));
    }

    @Test
    void acceptsMultipleClasspathEntries()
            throws Exception {

        Path first = Files.createDirectory(
                directory.resolve("first"));

        Path second = Files.createDirectory(
                directory.resolve("second"));

        ProjectAnalysisConfiguration config =
                ProjectAnalysisConfiguration.parse(
                        quality,
                        "",
                        first + "\n" + second);

        assertEquals(
                List.of(first, second),
                config.classpathEntries());
    }

    @Test
    void rejectsMissingClasspathEntry() {

        assertThrows(
                IllegalArgumentException.class,
                () -> ProjectAnalysisConfiguration.parse(
                        quality,
                        "",
                        directory.resolve("missing.jar").toString()));
    }

    @Test
    void preservesQualityConfiguration() {

        ProjectAnalysisConfiguration config =
                ProjectAnalysisConfiguration.parse(
                        quality, "", "");

        assertSame(quality, config.quality());
    }
}