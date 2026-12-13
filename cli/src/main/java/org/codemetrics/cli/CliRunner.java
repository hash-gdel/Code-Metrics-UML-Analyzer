
package org.codemetrics.cli;

import org.codemetrics.api.HtmlReporter;
import org.codemetrics.application.configuration.QualityCheckSelection;
import org.codemetrics.model.AnalysisResult;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public class CliRunner {

    private final Function<ArgumentParser.Options, CliResult>
            analysisService;

    private final PrintStream output;

    private final HtmlReporter reporter;

    private final boolean configurationEnabled;

    public CliRunner(
            Function<Path, CliResult> analysisService) {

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
            Function<ArgumentParser.Options, CliResult>
                    analysisService,
            PrintStream output,
            HtmlReporter reporter,
            boolean configurationEnabled) {

        this.analysisService =
                Objects.requireNonNull(analysisService);

        this.output = Objects.requireNonNull(output);

        this.reporter = reporter;

        this.configurationEnabled =
                configurationEnabled;
    }

    public static CliRunner configured(
            Function<ArgumentParser.Options, CliResult>
                    analysisService,
            PrintStream output,
            HtmlReporter reporter) {

        return new CliRunner(
                analysisService,
                output,
                reporter,
                true);
    }

    private static Function<ArgumentParser.Options, CliResult>
            adapt(Function<Path, CliResult> service) {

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

            return 0;
        }

        ArgumentParser.Options options;

        try {

            options = ArgumentParser.parseOptions(args);

            if (options.getHtmlDestination() != null) {

                if (destination != null) {

                    throw new IllegalArgumentException(
                            "Multiple HTML destinations provided.");
                }

                destination =
                        options.getHtmlDestination();
            }

        } catch (IllegalArgumentException e) {

            output.println(e.getMessage());

            return displayStatus(
                    ExitCode.INVALID_CONFIGURATION);
        }

        if (configurationEnabled
                && !confirmSkippedChecks(options)) {

            return displayStatus(
                    ExitCode.INVALID_CONFIGURATION);
        }

        if (destination != null && reporter == null) {

            output.println(
                    "No HTML reporter configured.");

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
                            analysis, destination);
                }
            }

            return displayStatus(
                    result.getExitCode());

        } catch (IOException | RuntimeException e) {

            output.println(
                    "Details: "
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
                "Warning: Missing optional configuration.");

        for (String check : missingChecks) {

            output.println(" - " + check);
        }

        output.println(
                "These checks will not be evaluated.");

        if (!options.isAllowSkipped()) {

            output.println(
                    "Configure the missing checks "
                            + "or use --allow-skipped "
                            + "to explicitly continue.");

            return false;
        }

        output.println(
                "Continuing with explicitly permitted "
                        + "skipped checks.");

        return true;
    }

    private void displayHelp() {

        output.println(
                "Code Metrics & UML Analyzer");

        output.println();

        output.println(
                "Usage: <project-directory> [options]");

        output.println();

        output.println("Options:");

        output.println(
                "  --classpath <path>       "
                        + "External JAR or directory");

        output.println(
                "  --rules <file>           "
                        + "Architecture rules file");

        output.println(
                "  --html <file>            "
                        + "Export HTML report");

        output.println(
                "  --threshold KEY=VALUE    "
                        + "Configure a numerical threshold");

        output.println(
                "  --severity CHECK=LEVEL   "
                        + "Configure finding severity");

        output.println(
                "  --allow-skipped          "
                        + "Permit skipping optional checks");

        output.println(
                "  --help                   "
                        + "Display this help");

        output.println();

        output.println("Supported quality checks:");

        for (QualityCheckSelection.CheckDefinition check :
                QualityCheckSelection.supportedChecks()) {

            output.println();

            output.println("  " + check.id());

            if (check.thresholdKeys().isEmpty()) {

                output.println(
                        "    No numerical threshold required.");

                output.println(
                        "    Explicit severity enables this check.");

            } else {

                output.println(
                        "    Required thresholds:");

                for (String key : check.thresholdKeys()) {

                    output.println(
                            "      --threshold "
                                    + key + "=VALUE");
                }
            }

            output.println(
                    "    --severity "
                            + check.id()
                            + "=INFO|WARNING|ERROR");
        }

        output.println();

        output.println(
                "Default severity: WARNING for "
                        + "threshold-based checks.");

        output.println(
                "All required thresholds must be configured "
                        + "to enable a threshold-based check.");

        output.println(
                "Checks without thresholds require "
                        + "explicit severity configuration.");

        output.println(
                "Mandatory ERROR checks cannot be skipped.");

        output.println();

        output.println("Exit codes:");

        output.println("  0 - Successful analysis");
        output.println("  1 - Architecture violation");
        output.println("  2 - Quality limit exceeded");
        output.println("  3 - Invalid configuration");
        output.println("  4 - Incomplete analysis");
        output.println("  5 - Internal error");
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

        List<String> skipped =
                result.getQuality().getSkippedChecks();

        output.println("Skipped checks: " + skipped.size());

        for (String check : skipped) {

            output.println(" - " + check);
        }

        if (!skipped.isEmpty()) {

            output.println(
                    "Warning: Skipped checks were not evaluated.");
        }
    }
}
