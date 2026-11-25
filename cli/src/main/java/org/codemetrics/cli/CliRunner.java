package org.codemetrics.cli;

import org.codemetrics.model.AnalysisResult;
import org.codemetrics.api.HtmlReporter;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.function.Function;

public class CliRunner {
    private final Function<Path, CliResult> analysisService;
    private final PrintStream output;
    private final HtmlReporter reporter;

    public CliRunner(Function<Path, CliResult> analysisService) {
        this(analysisService, System.out, null);
    }

    public CliRunner(Function<Path, CliResult> analysisService,
                     PrintStream output) {
        this(analysisService, output, null);
    }

    public CliRunner(Function<Path, CliResult> analysisService,
                     PrintStream output, HtmlReporter reporter) {
        this.analysisService = analysisService;
        this.output = output;
        this.reporter = reporter;
    }

    public int run(String[] args) {
        return run(args, null);
    }

    public int run(String[] args, Path destination) {
        Path path;
        try {
            path = ArgumentParser.parse(args);
        } catch (IllegalArgumentException e) {
            return ExitCode.INVALID_CONFIGURATION.getCode();
        }
        try {
            CliResult result = analysisService.apply(path);
            if (result.getResult().isPresent()) {
                AnalysisResult analysis = result.getResult().get();
                displaySummary(analysis);
                if (reporter != null && destination != null) {
                    reporter.write(analysis, destination);
                }
            }
            return result.getExitCode().getCode();
        } catch (IOException | RuntimeException e) {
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