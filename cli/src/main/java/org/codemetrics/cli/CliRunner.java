package org.codemetrics.cli;

import org.codemetrics.model.AnalysisResult;
import org.codemetrics.api.HtmlReporter;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public class CliRunner {

    private final Function<
            ArgumentParser.Options, CliResult> analysisService;

    private final PrintStream output;

    private final HtmlReporter reporter;

    private final boolean configurationEnabled;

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

        this(
                adapt(analysisService),
                output,
                reporter,
                false);
    }

    private CliRunner(
            Function<ArgumentParser.Options,
                    CliResult> analysisService,
            PrintStream output,
            HtmlReporter reporter,
            boolean configurationEnabled) {

        this.analysisService =
                Objects.requireNonNull(analysisService);

        this.output =
                Objects.requireNonNull(output);

        this.reporter = reporter;

        this.configurationEnabled =
                configurationEnabled;
    }

    public static CliRunner configured(
            Function<ArgumentParser.Options,
                    CliResult> analysisService,
            PrintStream output,
            HtmlReporter reporter) {

        return new CliRunner(
                analysisService,
                output,
                reporter,
                true);
    }

    private static Function<
            ArgumentParser.Options, CliResult> adapt(
                    Function<Path, CliResult> service) {

        Objects.requireNonNull(service);

        return options ->
                service.apply(options.getProjectPath());
    }

    public int run(String[] args) {

        return run(args, null);
    }

    public int run(String[] args, Path destination) {

        if (args != null
                && args.length == 1
                && "--help".equals(args[0])) {

            displayHelp();

            return ExitCode.SUCCESS.getCode();
        }

        ArgumentParser.Options options;

        try {

            options = ArgumentParser.parseOptions(args);

            if (options.getHtmlDestination() != null) {

                if (destination != null) {

                    throw new IllegalArgumentException(
                            "Multiple HTML destinations provided.");
                }

                destination = options.getHtmlDestination();
            }

            if (configurationEnabled
                    && !confirmSkippedChecks(options)) {

                return displayStatus(
                        ExitCode.INVALID_CONFIGURATION);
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

            CliResult result =
                    analysisService.apply(options);

            if (result.getResult().isPresent()) {

                AnalysisResult analysis =
                        result.getResult().get();

                displaySummary(analysis);

                if (reporter != null
                        && destination != null) {

                    reporter.write(
                            analysis,
                            destination);
                }
            }

            return displayStatus(
                    result.getExitCode());

        } catch (IOException | RuntimeException e) {

            output.println("Details: "
                    + (e.getMessage() != null
                            ? e.getMessage()
                            : e.getClass().getSimpleName()));

            return displayStatus(
                    ExitCode.INTERNAL_ERROR);
        }
    }

    private boolean confirmSkippedChecks(
            ArgumentParser.Options options) {

        List<String> missingChecks =
                options.getQualitySelection()
                        .getMissingOptionalChecks();

        if (missingChecks.isEmpty()) {

            return true;
        }

        output.println(
                "WARNING: Missing optional thresholds.");

        output.println(
                "The following checks will be skipped:");

        for (String check : missingChecks) {

            output.println("  - " + check);
        }

        if (!options.isAllowSkipped()) {

            output.println(
                    "Analysis cancelled. Configure the missing "
                            + "thresholds or use --allow-skipped "
                            + "to explicitly accept skipped checks.");

            return false;
        }

        output.println(
                "Skipped checks explicitly accepted.");

        return true;
    }

    private void displayHelp() {

        output.println("""
                Code Metrics & UML Analyzer

                Usage:
                  <project-path> [options]

                Options:

                  --rules <file>
                      Architecture rules file.

                  --classpath <path>
                      External JAR or classes directory.
                      May be repeated.

                  --threshold <CHECK=VALUE>
                      Configure a quality threshold.
                      May be repeated.

                  --severity <CHECK=LEVEL>
                      INFO, WARNING or ERROR.
                      Default: WARNING.

                  --allow-skipped
                      Explicitly accept skipped optional checks.

                  --html <file>
                      Generate an HTML analysis report.

                  --help
                      Display this help message.

                Supported configurable checks:

                  LONG_METHOD
                  LONG_PARAMETER_LIST

                Examples:

                  --threshold LONG_METHOD=50
                  --threshold LONG_PARAMETER_LIST=5
                  --severity LONG_METHOD=ERROR

                Exit codes:

                  0 - Success
                  1 - Architecture violation
                  2 - Quality threshold exceeded
                  3 - Invalid configuration
                  4 - Incomplete analysis
                  5 - Internal error
                """);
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
                + result.getProject()
                        .getSourceFiles().size());

        output.println("Classes: "
                + result.getProject()
                        .getClasses().size());

        output.println("Metrics: "
                + result.getMetrics()
                        .getValues().size());

        output.println("Quality findings: "
                + result.getQuality()
                        .getFindings().size());

        output.println("Package cycles: "
                + result.getQuality()
                        .getPackageCycles().size());

        displaySkippedChecks(
                result.getQuality()
                        .getSkippedChecks());
    }

    private void displaySkippedChecks(
            List<String> skippedChecks) {

        output.println(
                "Skipped checks: " + skippedChecks.size());

        if (skippedChecks.isEmpty()) {

            return;
        }

        for (String check : skippedChecks) {

            output.println(
                    "  - " + check + " (not evaluated)");
        }

        output.println(
                "Skipped checks are not considered "
                        + "successful checks.");
    }
}