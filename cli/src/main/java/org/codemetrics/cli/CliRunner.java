package org.codemetrics.cli;

import org.codemetrics.model.AnalysisResult;
import org.codemetrics.api.HtmlReporter;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;

public class CliRunner {

    private final Function<Path, CliResult> analysisService;
    private final PrintStream output;
    private final HtmlReporter reporter;

    public CliRunner(Function<Path, CliResult> analysisService) {
        this(analysisService, System.out, null);
    }

    public CliRunner(
            Function<Path, CliResult> analysisService,
            PrintStream output) {

        this(analysisService, output, null);
    }

    public CliRunner(
            Function<Path, CliResult> analysisService,
            PrintStream output,
            HtmlReporter reporter) {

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
            ArgumentParser.Options options =
                    ArgumentParser.parseOptions(args);

            path = options.getProjectPath();

            if (options.getHtmlDestination() != null) {

                if (destination != null) {
                    throw new IllegalArgumentException(
                            "Multiple HTML destinations provided.");
                }

                destination = options.getHtmlDestination();
            }

        } catch (IllegalArgumentException e) {

            output.println(e.getMessage());

            return displayStatus(
                    ExitCode.INVALID_CONFIGURATION);
        }

        if (destination != null && reporter == null) {

            output.println("No HTML reporter configured.");

            return displayStatus(
                    ExitCode.INVALID_CONFIGURATION);
        }

        try {
            CliResult result = analysisService.apply(path);

            if (result.getResult().isPresent()) {

                AnalysisResult analysis =
                        result.getResult().get();

                displaySummary(analysis);

                if (reporter != null && destination != null) {
                    reporter.write(analysis, destination);
                }
            }

            return displayStatus(result.getExitCode());

        } catch (IOException | RuntimeException e) {

            output.println("Details: " +
                    (e.getMessage() != null
                            ? e.getMessage()
                            : e.getClass().getSimpleName()));

            return displayStatus(ExitCode.INTERNAL_ERROR);
        }
    }

    private int displayStatus(ExitCode exitCode) {

        String message = switch (exitCode) {

            case SUCCESS ->
                    "Analysis completed successfully.";

            case ARCHITECTURE_VIOLATION ->
                    "Architecture rules violated.";

            case QUALITY_LIMIT_EXCEEDED ->
                    "Quality thresholds exceeded.";

            case INVALID_CONFIGURATION ->
                    "Invalid arguments or configuration.";

            case INCOMPLETE_ANALYSIS ->
                    "Analysis incomplete or unavailable.";

            case INTERNAL_ERROR ->
                    "Internal error.";
        };

        output.println(message);

        return exitCode.getCode();
    }

    private void displaySummary(AnalysisResult result) {

        output.println("Analysis summary");

        output.println("Source files: "
                + result.getProject().getSourceFiles().size());

        output.println("Classes: "
                + result.getProject().getClasses().size());

        output.println("Metrics: "
                + result.getMetrics().getValues().size());

        output.println("Quality findings: "
                + result.getQuality().getFindings().size());

        output.println("Package cycles: "
                + result.getQuality().getPackageCycles().size());

        displaySkippedChecks(
                result.getQuality().getSkippedChecks());
    }

    private void displaySkippedChecks(List<String> skippedChecks) {

        output.println("Skipped checks: " + skippedChecks.size());

        if (skippedChecks.isEmpty()) {
            return;
        }

        for (String check : skippedChecks) {
            output.println("  - " + check + " (not evaluated)");
        }

        output.println(
                "Skipped checks are not considered successful checks.");
    }
}