package org.codemetrics.cli;

import java.nio.file.Path;
import java.nio.file.Files;

public class ArgumentParser {
    public static Path parse(String[] args) {
        if (args.length != 1 || args[0].isBlank()) {
            throw new IllegalArgumentException("A project path is required.");
        }
        Path path = Path.of(args[0]);
        if (!Files.isDirectory(path)) {
            throw new IllegalArgumentException("Invalid project directory.");
        }
        return path;
    }
}
