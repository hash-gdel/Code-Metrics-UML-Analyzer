package org.codemetrics.model;

import java.util.List;
import java.util.Objects;

public final class QualityReport {

    private final List<QualityFinding> findings;
    private final List<List<String>> packageCycles;
    private final List<AnalysisDiagnostic> diagnostics;
    private final List<String> skippedChecks;

    public QualityReport(
            List<QualityFinding> findings,
            List<List<String>> packageCycles,
            List<AnalysisDiagnostic> diagnostics) {

        this(findings, packageCycles, diagnostics, List.of());
    }

    public QualityReport(
            List<QualityFinding> findings,
            List<List<String>> packageCycles,
            List<AnalysisDiagnostic> diagnostics,
            List<String> skippedChecks) {

        this.findings = List.copyOf(findings);

        this.packageCycles = Objects.requireNonNull(packageCycles)
                .stream()
                .map(List::copyOf)
                .toList();

        this.diagnostics = List.copyOf(diagnostics);

        this.skippedChecks = List.copyOf(skippedChecks);
    }

    public List<QualityFinding> getFindings() {
        return findings;
    }

    public List<List<String>> getPackageCycles() {
        return packageCycles;
    }

    public List<AnalysisDiagnostic> getDiagnostics() {
        return diagnostics;
    }

    public List<String> getSkippedChecks() {
        return skippedChecks;
    }
}