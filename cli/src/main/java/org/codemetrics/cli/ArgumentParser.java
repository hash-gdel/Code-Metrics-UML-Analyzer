package org.codemetrics.cli;

import java.nio.file.Path;
import java.nio.file.Files;

public class ArgumentParser {

    public static Path parse(String[] args) {
        if (args.length != 1 || args[0].isBlank()) {
            throw new IllegalArgumentException(
                    "A project path is required.");
        }

        Path path = Path.of(args[0]);

        if (!Files.isDirectory(path)) {
            throw new IllegalArgumentException(
                    "Invalid project directory.");
        }

        return path;
    }

    public static Options parseOptions(String[] args) {
        if (args.length == 1) {
            return new Options(parse(args), null);
        }

        if (args.length != 3 || !"--html".equals(args[1])) {
            throw new IllegalArgumentException(
                    "Expected a project path and optional --html destination.");
        }

        Path projectPath = parse(new String[]{args[0]});

        if (args[2].isBlank() || args[2].startsWith("--")) {
            throw new IllegalArgumentException(
                    "An HTML destination is required.");
        }

        return new Options(projectPath, Path.of(args[2]));
    }

    public static final class Options {

        private final Path projectPath;
        private final Path htmlDestination;

        private Options(Path projectPath, Path htmlDestination) {
            this.projectPath = projectPath;
            this.htmlDestination = htmlDestination;
        }

        public Path getProjectPath() {
            return projectPath;
        }

        public Path getHtmlDestination() {
            return htmlDestination;
        }
    }
}