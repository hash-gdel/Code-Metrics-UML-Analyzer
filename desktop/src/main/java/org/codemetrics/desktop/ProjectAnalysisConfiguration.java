package org.codemetrics.desktop;

import org.codemetrics.application.configuration.QualityCheckSelection;
import org.codemetrics.model.ArchitectureRule;
import org.codemetrics.quality.ArchitectureRuleParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record ProjectAnalysisConfiguration(
        QualityCheckSelection quality,
        List<Path> classpathEntries,
        List<ArchitectureRule> rules) {

    public ProjectAnalysisConfiguration {

        Objects.requireNonNull(quality);

        classpathEntries = List.copyOf(classpathEntries);

        rules = List.copyOf(rules);
    }

    public static ProjectAnalysisConfiguration parse(
            QualityCheckSelection quality,
            String rulesText,
            String classpathText) {

        return new ProjectAnalysisConfiguration(
                quality,
                parseClasspath(classpathText),
                parseRules(rulesText)
        );
    }

    private static List<Path> parseClasspath(String text) {

        List<Path> entries = new ArrayList<>();

        for (String line : text.lines().toList()) {

            String value = line.trim();

            if (value.isEmpty()) {
                continue;
            }

            Path path = Path.of(value);

            if (!Files.isReadable(path)
                    || (!Files.isDirectory(path)
                    && !Files.isRegularFile(path))) {

                throw new IllegalArgumentException(
                        "Invalid classpath entry: " + path);
            }

            entries.add(path);
        }

        return entries;
    }

    private static List<ArchitectureRule> parseRules(
            String text) {

        String value = text.trim();

        if (value.isEmpty()) {
            return List.of();
        }

        Path file = Path.of(value);

        if (!Files.isRegularFile(file)
                || !Files.isReadable(file)) {

            throw new IllegalArgumentException(
                    "Invalid architecture rules file: "
                            + file);
        }

        try {

            return new ArchitectureRuleParser()
                    .parse(file);

        } catch (IOException e) {

            throw new IllegalArgumentException(
                    "Unable to read architecture rules: "
                            + file, e);
        }
    }
}