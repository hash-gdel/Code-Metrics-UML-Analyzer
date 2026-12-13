package org.codemetrics.cli;

import org.codemetrics.application.configuration.QualityCheckSelection;
import org.codemetrics.model.FindingSeverity;

import java.nio.file.Files;
import java.nio.file.Path;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ArgumentParser {

    public static Path parse(String[] args) {

        if (args == null
                || args.length != 1
                || args[0] == null
                || args[0].isBlank()
                || args[0].startsWith("--")) {

            throw new IllegalArgumentException(
                    "A project path is required.");
        }

        Path path = Path.of(args[0]);

        if (!Files.isDirectory(path)
                || !Files.isReadable(path)) {

            throw new IllegalArgumentException(
                    "Invalid project directory: " + path);
        }

        return path;
    }

    public static Options parseOptions(String[] args) {

        if (args == null || args.length == 0) {

            throw new IllegalArgumentException(
                    "A project path is required.");
        }

        Path projectPath =
                parse(new String[]{args[0]});

        Path htmlDestination = null;

        Path rulesFile = null;

        boolean allowSkipped = false;

        List<Path> classpathEntries =
                new ArrayList<>();

        Map<String, Double> thresholds =
                new HashMap<>();

        Map<String, FindingSeverity> severities =
                new HashMap<>();

        for (int i = 1; i < args.length; i++) {

            String option = args[i];

            if (option == null) {

                throw new IllegalArgumentException(
                        "Invalid null argument.");
            }

            if ("--allow-skipped".equals(option)) {

                if (allowSkipped) {

                    throw new IllegalArgumentException(
                            "Duplicate --allow-skipped option.");
                }

                allowSkipped = true;

                continue;
            }

            if (!List.of(
                    "--rules",
                    "--classpath",
                    "--threshold",
                    "--severity",
                    "--html").contains(option)) {

                throw new IllegalArgumentException(
                        "Unknown option: " + option);
            }

            if (i + 1 >= args.length
                    || args[i + 1] == null
                    || args[i + 1].isBlank()
                    || args[i + 1].startsWith("--")) {

                throw new IllegalArgumentException(
                        "Missing value for " + option);
            }

            String value = args[++i];

            switch (option) {

                case "--html" -> {

                    if (htmlDestination != null) {

                        throw new IllegalArgumentException(
                                "Multiple HTML destinations provided.");
                    }

                    htmlDestination = Path.of(value);
                }

                case "--rules" -> {

                    if (rulesFile != null) {

                        throw new IllegalArgumentException(
                                "Multiple rules files provided.");
                    }

                    rulesFile = Path.of(value);

                    if (!Files.isRegularFile(rulesFile)
                            || !Files.isReadable(rulesFile)) {

                        throw new IllegalArgumentException(
                                "Invalid rules file: " + rulesFile);
                    }
                }

                case "--classpath" -> {

                    Path entry = Path.of(value);

                    if ((!Files.isRegularFile(entry)
                            && !Files.isDirectory(entry))
                            || !Files.isReadable(entry)) {

                        throw new IllegalArgumentException(
                                "Invalid classpath entry: " + entry);
                    }

                    classpathEntries.add(entry);
                }

                case "--threshold" ->
                        addThreshold(thresholds, value);

                case "--severity" ->
                        addSeverity(severities, value);

                default -> throw new IllegalArgumentException(
                        "Unknown option: " + option);
            }
        }

        QualityCheckSelection qualitySelection =
                new QualityCheckSelection(
                        thresholds,
                        severities);

        return new Options(
                projectPath,
                htmlDestination,
                rulesFile,
                classpathEntries,
                qualitySelection,
                allowSkipped);
    }

    private static void addThreshold(
            Map<String, Double> thresholds,
            String value) {

        String[] parts = parseAssignment(value);

        String check = parts[0];

        if (thresholds.containsKey(check)) {

            throw new IllegalArgumentException(
                    "Duplicate threshold for " + check);
        }

        try {

            thresholds.put(
                    check,
                    Double.parseDouble(parts[1]));

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Invalid threshold for " + check);
        }
    }

    private static void addSeverity(
            Map<String, FindingSeverity> severities,
            String value) {

        String[] parts = parseAssignment(value);

        String check = parts[0];

        if (severities.containsKey(check)) {

            throw new IllegalArgumentException(
                    "Duplicate severity for " + check);
        }

        try {

            FindingSeverity severity =
                    FindingSeverity.valueOf(
                            parts[1].toUpperCase(Locale.ROOT));

            severities.put(check, severity);

        } catch (IllegalArgumentException e) {

            throw new IllegalArgumentException(
                    "Invalid severity for " + check
                            + ". Expected INFO, WARNING or ERROR.");
        }
    }

    private static String[] parseAssignment(String value) {

        String[] parts = value.split("=", -1);

        if (parts.length != 2
                || parts[0].isBlank()
                || parts[1].isBlank()) {

            throw new IllegalArgumentException(
                    "Expected CHECK=VALUE: " + value);
        }

        return new String[]{
                parts[0].trim(),
                parts[1].trim()
        };
    }

    public static final class Options {

        private final Path projectPath;

        private final Path htmlDestination;

        private final Path rulesFile;

        private final List<Path> classpathEntries;

        private final QualityCheckSelection qualitySelection;

        private final boolean allowSkipped;

        private Options(
                Path projectPath,
                Path htmlDestination,
                Path rulesFile,
                List<Path> classpathEntries,
                QualityCheckSelection qualitySelection,
                boolean allowSkipped) {

            this.projectPath = projectPath;

            this.htmlDestination = htmlDestination;

            this.rulesFile = rulesFile;

            this.classpathEntries =
                    List.copyOf(classpathEntries);

            this.qualitySelection = qualitySelection;

            this.allowSkipped = allowSkipped;
        }

        public Path getProjectPath() {
            return projectPath;
        }

        public Path getHtmlDestination() {
            return htmlDestination;
        }

        public Path getRulesFile() {
            return rulesFile;
        }

        public List<Path> getClasspathEntries() {
            return classpathEntries;
        }

        public QualityCheckSelection getQualitySelection() {
            return qualitySelection;
        }

        public boolean isAllowSkipped() {
            return allowSkipped;
        }
    }
}