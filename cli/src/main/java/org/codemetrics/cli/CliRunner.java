package org.codemetrics.cli;

import org.codemetrics.model.AnalysisResult;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.function.Function;

public class CliRunner {
    private final Function<Path, CliResult> analysisService;
    private final PrintStream output;

    public CliRunner(Function<Path, CliResult> analysisService) {
        this(analysisService, System.out);
    }

    public CliRunner(Function<Path, CliResult> analysisService,
                     PrintStream output) {
        this.analysisService = analysisService;
        this.output = output;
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
            result.getResult().ifPresent(this::displaySummary);
            return result.getExitCode().getCode();
        } catch (RuntimeException e) {
            return ExitCode.INTERNAL_ERROR.getCode();
        }
    }

    private void displaySummary(AnalysisResult result) {
        output.println("Analysis summary");
        output.println("Source files: " + result.getProject().getSourceFiles().size());
        output.println("Classes: " + result.getProject().getClasses().size());
        output.println("Metrics: " + result.getMetrics().getValues().size());
        output.println("Quality findings: " + result.getQuality().getFindings().size());
        output.println("Package cycles: " + result.getQuality().getPackageCycles().size());
    }
}