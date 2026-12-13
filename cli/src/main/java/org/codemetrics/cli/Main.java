package org.codemetrics.cli;

import org.codemetrics.analysis.JavaProjectAnalyzer;
import org.codemetrics.analysis.JavaMetricsEngine;
import org.codemetrics.application.AnalysisService;
import org.codemetrics.model.AnalysisResult;
import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ArchitectureRule;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.FindingSeverity;
import org.codemetrics.quality.ArchitectureRuleParser;
import org.codemetrics.quality.DefaultQualityEngine;
import org.codemetrics.reporting.HtmlReportGenerator;

import java.io.IOException;
import java.io.PrintStream;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public class Main {

    public static void main(String[] args) {
        System.exit(run(args, System.out));
    }

    public static int run(String[] args, PrintStream output) {

        AnalysisService service = new AnalysisService(
                new JavaProjectAnalyzer(),
                new JavaMetricsEngine(),
                new DefaultQualityEngine()
        );

        CliRunner runner = CliRunner.configured(
                options -> analyze(service, options, output),
                output,
                new HtmlReportGenerator()
        );

        return runner.run(args);
    }

    private static CliResult analyze(
            AnalysisService service,
            ArgumentParser.Options options,
            PrintStream output) {

        List<ArchitectureRule> rules;

        try {
            rules = options.getRulesFile() == null
                    ? List.of()
                    : new ArchitectureRuleParser()
                            .parse(options.getRulesFile());

        } catch (IOException | IllegalArgumentException e) {

            output.println(
                    "Invalid architecture configuration: "
                            + e.getMessage());

            return new CliResult(
                    Optional.empty(),
                    ExitCode.INVALID_CONFIGURATION);
        }

        AnalysisResult result = service.analyze(
                options.getProjectPath(),
                options.getClasspathEntries(),
                rules,
                options.getQualitySelection().getThresholds(),
                options.getQualitySelection().getSeverities()
        );

        boolean mandatoryChecks = !rules.isEmpty()
                || options.getQualitySelection()
                        .getSeverities()
                        .containsValue(FindingSeverity.ERROR);

        if (mandatoryChecks
                && result.getProject().getSourceFiles().isEmpty()) {

            output.println(
                    "Mandatory checks require Java source files.");

            return new CliResult(
                    Optional.of(result),
                    ExitCode.INCOMPLETE_ANALYSIS);
        }

        return new CliResult(
                Optional.of(result),
                resolveExitCode(result)
        );
    }

    private static ExitCode resolveExitCode(
            AnalysisResult result) {

        boolean incomplete = Stream.concat(
                result.getProject().getDiagnostics().stream(),
                result.getQuality().getDiagnostics().stream()
        ).anyMatch(Main::isBlockingDiagnostic);

        boolean architectureViolation =
                result.getQuality().getFindings().stream()
                        .anyMatch(finding ->
                                finding.getSeverity()
                                        == FindingSeverity.ERROR
                                && "FORBIDDEN_DEPENDENCY"
                                        .equals(finding.getFindingId()));

        boolean qualityViolation =
                result.getQuality().getFindings().stream()
                        .anyMatch(finding ->
                                finding.getSeverity()
                                        == FindingSeverity.ERROR
                                && !"FORBIDDEN_DEPENDENCY"
                                        .equals(finding.getFindingId()));

        return ExitCode.resolve(
                incomplete
                        ? ExitCode.INCOMPLETE_ANALYSIS
                        : ExitCode.SUCCESS,

                architectureViolation
                        ? ExitCode.ARCHITECTURE_VIOLATION
                        : ExitCode.SUCCESS,

                qualityViolation
                        ? ExitCode.QUALITY_LIMIT_EXCEEDED
                        : ExitCode.SUCCESS
        );
    }

    private static boolean isBlockingDiagnostic(
            AnalysisDiagnostic diagnostic) {

        return diagnostic.getSeverity()
                        == DiagnosticSeverity.ERROR
                || "INCOMPLETE_ARCHITECTURE_CHECK"
                        .equals(diagnostic.getCode());
    }
}