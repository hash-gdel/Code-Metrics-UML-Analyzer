package org.codemetrics.reporting;

import org.codemetrics.model.*;
import org.codemetrics.api.HtmlReporter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class HtmlReportGenerator implements HtmlReporter {

    @Override
    public void write(AnalysisResult result, Path output)
            throws IOException {

        Files.writeString(
                output,
                generate(result),
                StandardCharsets.UTF_8);
    }

    public String generate(AnalysisResult result) {
        StringBuilder html = new StringBuilder();

        html.append("""
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <title>Design Report</title>
                    <style>
                        body {
                            font-family: Arial, sans-serif;
                            max-width: 1100px;
                            margin: 40px auto;
                            padding: 20px;
                            background: #f8fafc;
                            color: #1e293b;
                        }
                        h1 {
                            color: #1e3a8a;
                            border-bottom: 3px solid #2563eb;
                            padding-bottom: 15px;
                        }
                        h2 {
                            background: #e2e8f0;
                            padding: 12px;
                            border-radius: 5px;
                        }
                        table {
                            width: 100%;
                            border-collapse: collapse;
                            background: white;
                        }
                        th, td {
                            padding: 12px;
                            border: 1px solid #cbd5e1;
                            text-align: left;
                        }
                        th {
                            background: #1e3a8a;
                            color: white;
                        }
                        li {
                            padding: 6px;
                        }
                    </style>
                </head>
                <body>
                    <h1>Design Report</h1>
                """);

        html.append("<p>Project: ")
                .append(escape(
                        result.getProject()
                                .getRootPath().toString()))
                .append("</p>");

        appendClasses(html, result);
        appendMetrics(html, result);
        appendCycles(html, result);
        appendFindings(html, result);
        appendSkippedChecks(html, result);

        html.append("<h2>Diagnostics</h2><ul>");

        appendDiagnostics(
                html, result.getProject().getDiagnostics());

        appendDiagnostics(
                html, result.getQuality().getDiagnostics());

        html.append("</ul></body></html>");

        return html.toString();
    }

    private void appendClasses(
            StringBuilder html, AnalysisResult result) {

        html.append("<h2>Classes</h2><ul>");

        for (ClassInfo info : result.getProject().getClasses()) {
            html.append("<li>")
                    .append(escape(info.getQualifiedName()))
                    .append("</li>");
        }

        html.append("</ul>");
    }

    private void appendMetrics(
            StringBuilder html, AnalysisResult result) {

        html.append("""
                <h2>Metrics</h2>
                <table>
                    <tr>
                        <th>Element</th>
                        <th>Metric</th>
                        <th>Value</th>
                        <th>Status</th>
                    </tr>
                """);

        for (MetricValue metric : result.getMetrics().getValues()) {

            String value = metric.getValue().isPresent()
                    ? String.valueOf(metric.getValue().getAsInt())
                    : "Unavailable";

            String status = metric.getValue().isEmpty()
                    ? "Unavailable"
                    : metric.isComplete() ? "Complete" : "Partial";

            html.append("<tr><td>")
                    .append(escape(metric.getElementId()))
                    .append("</td><td>")
                    .append(metric.getKind())
                    .append("</td><td>")
                    .append(value)
                    .append("</td><td>")
                    .append(status)
                    .append("</td></tr>");
        }

        html.append("</table>");
    }

    private void appendCycles(
            StringBuilder html, AnalysisResult result) {

        html.append("<h2>Package Cycles</h2><ul>");

        for (List<String> cycle :
                result.getQuality().getPackageCycles()) {

            html.append("<li>")
                    .append(escape(String.join(", ", cycle)))
                    .append("</li>");
        }

        html.append("</ul>");
    }

    private void appendFindings(
            StringBuilder html, AnalysisResult result) {

        html.append(
                "<h2>Quality and Architecture Findings</h2><ul>");

        for (QualityFinding finding :
                result.getQuality().getFindings()) {

            html.append("<li>")
                    .append(finding.getSeverity())
                    .append(" - ")
                    .append(escape(finding.getFindingId()))
                    .append(": ")
                    .append(escape(finding.getMessage()))
                    .append("</li>");
        }

        html.append("</ul>");
    }

    private void appendSkippedChecks(
            StringBuilder html, AnalysisResult result) {

        List<String> skippedChecks =
                result.getQuality().getSkippedChecks();

        html.append("<h2>Skipped Checks</h2>");

        if (skippedChecks.isEmpty()) {
            html.append("<p>No skipped checks reported.</p>");
            return;
        }

        html.append("""
                <p>The following quality checks were not performed
                because their thresholds were not configured.
                Skipped checks are not considered successful checks.</p>
                <ul>
                """);

        for (String check : skippedChecks) {

            html.append("<li>")
                    .append(escape(check))
                    .append(" - Skipped</li>");
        }

        html.append("</ul>");
    }

    private void appendDiagnostics(
            StringBuilder html,
            List<AnalysisDiagnostic> diagnostics) {

        for (AnalysisDiagnostic diagnostic : diagnostics) {

            html.append("<li>")
                    .append(diagnostic.getSeverity())
                    .append(" - ")
                    .append(escape(diagnostic.getCode()))
                    .append(": ")
                    .append(escape(diagnostic.getMessage()))
                    .append("</li>");
        }
    }

    private String escape(String text) {

        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}