package org.codemetrics.cli;

import java.nio.file.Path;
import java.util.function.Function;

public class CliRunner {
    private final Function<Path, CliResult> analysisService;

    public CliRunner(Function<Path, CliResult> analysisService) {
        this.analysisService = analysisService;
    }

    public int run(String[] args) {
        Path path;
        try {
            path = ArgumentParser.parse(args);
        } catch (IllegalArgumentException e) {
            return ExitCode.INVALID_CONFIGURATION.getCode();
        }
        try {
            CliResult result = analysisService.apply(path);
            return result.getExitCode().getCode();
        } catch (RuntimeException e) {
            return ExitCode.INTERNAL_ERROR.getCode();
        }
    }
}
