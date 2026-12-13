package org.codemetrics.reporting;

import org.codemetrics.model.*;
import org.codemetrics.api.HtmlReporter;
import org.codemetrics.application.MostComplexClass;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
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

        List<AnalysisDiagnostic> diagnostics =
                new ArrayList<>(result.getProject().getDiagnostics());

        diagnostics.addAll(
                result.getQuality().getDiagnostics());

        long packages = result.getProject().getClasses()
                .stream()
                .map(ClassInfo::getPackageName)
                .distinct()
                .count();

        html.append("""
                <!DOCTYPE html>
                <html lang="en">
                <head>
                <meta charset="UTF-8">
                <meta name="viewport"
                      content="width=device-width, initial-scale=1">
                <title>Design Report</title>
                <style>

                :root {
                    --dark: #13262B;
                    --background: #D7D9D3;
                    --surface: #EAEBE7;
                    --lime: #E2FA91;
                    --mint: #B5DFD0;
                    --muted: #526B62;
                    --border: #C8CEC4;
                }

                * {
                    box-sizing: border-box;
                }

                html {
                    scroll-behavior: smooth;
                }

                body {
                    margin: 0;
                    padding: 20px;
                    background: var(--background);
                    color: var(--dark);
                    font-family: "Segoe UI", Arial, sans-serif;
                    font-size: 14px;
                    line-height: 1.6;
                }

                header {
                    display: flex;
                    align-items: center;
                    gap: 16px;
                    padding: 18px;
                    border-radius: 16px;
                    background: var(--surface);
                    border: 1px solid var(--border);
                    margin-bottom: 18px;
                }

                .logo {
                    width: 56px;
                    height: 56px;
                    flex-shrink: 0;
                    display: grid;
                    place-items: center;
                    border-radius: 13px;
                    background: var(--dark);
                }

                .brand {
                    flex: 1;
                }

                .brand h1 {
                    margin: 0;
                    font-size: 23px;
                    line-height: 1.3;
                }

                .eyebrow {
                    color: var(--muted);
                    font-size: 11px;
                    font-weight: 750;
                    letter-spacing: 1.1px;
                }

                .export-label {
                    background: #DFE9D6;
                    color: #345747;
                    padding: 9px 13px;
                    border-radius: 7px;
                    font-weight: bold;
                    font-size: 11px;
                }

                .layout {
                    display: grid;
                    grid-template-columns: 195px minmax(0, 1fr);
                    gap: 18px;
                    max-width: 1600px;
                    margin: auto;
                    align-items: start;
                }

                nav {
                    position: sticky;
                    top: 20px;
                    background: var(--dark);
                    padding: 18px 12px;
                    border-radius: 15px;
                }

                nav small {
                    display: block;
                    color: var(--mint);
                    padding: 8px 12px 18px;
                    font-size: 10px;
                    letter-spacing: 1px;
                    font-weight: bold;
                }

                nav a {
                    display: block;
                    color: #D8E8E1;
                    text-decoration: none;
                    padding: 12px;
                    margin-bottom: 5px;
                    border-radius: 8px;
                    font-weight: 600;
                    transition: 0.2s;
                }

                nav a:hover,
                nav a:focus {
                    background: var(--lime);
                    color: var(--dark);
                }

                nav a:first-of-type {
                    background: var(--lime);
                    color: var(--dark);
                }

                h2 {
                    font-size: 19px;
                    margin: 0 0 15px;
                }

                .hero h2 {
                    font-size: 34px;
                    margin: 3px 0;
                    letter-spacing: -1px;
                }

                .hero p {
                    color: var(--muted);
                    margin-top: 5px;
                }

                .project-path {
                    padding: 12px 16px;
                    background: var(--surface);
                    border-radius: 8px;
                    overflow-wrap: anywhere;
                    font-family: Consolas, monospace;
                    font-size: 12px;
                }

                .cards {
                    display: grid;
                    grid-template-columns: repeat(4, 1fr);
                    gap: 12px;
                    margin: 18px 0;
                }

                .metric-card {
                    display: flex;
                    align-items: center;
                    gap: 14px;
                    padding: 20px;
                    background: var(--surface);
                    border: 1px solid var(--border);
                    border-radius: 13px;
                }

                .metric-icon {
                    width: 42px;
                    height: 42px;
                    flex-shrink: 0;
                    display: grid;
                    place-items: center;
                    border-radius: 10px;
                    font-size: 18px;
                    font-weight: bold;
                    background: var(--lime);
                }

                .mint { background: var(--mint); }
                .sage { background: #DBE9D0; }
                .amber { background: #F3BA8A; }

                .card-value {
                    flex: 1;
                    text-align: center;
                }

                .card-value span {
                    display: block;
                    color: var(--muted);
                    font-size: 12px;
                    font-weight: 600;
                }

                .card-value strong {
                    display: block;
                    font-size: 32px;
                    line-height: 1.3;
                }

                section {
                    padding: 22px;
                    margin-bottom: 16px;
                    border: 1px solid var(--border);
                    border-radius: 14px;
                    background: var(--surface);
                    scroll-margin-top: 20px;
                }

                .table-wrap {
                    overflow-x: auto;
                    border: 1px solid var(--border);
                    border-radius: 9px;
                }

                table {
                    width: 100%;
                    border-collapse: collapse;
                }

                th {
                    padding: 14px;
                    background: var(--dark);
                    color: var(--lime);
                    text-align: left;
                    font-size: 12px;
                }

                td {
                    padding: 12px 14px;
                    border-bottom: 1px solid var(--border);
                    overflow-wrap: anywhere;
                }

                tr:nth-child(even) td {
                    background: #E0E4DD;
                }

                tr:last-child td {
                    border-bottom: none;
                }

                tr:hover td {
                    background: #DCE9D3;
                }

                .element {
                    font-family: Consolas, monospace;
                    font-size: 12px;
                }

                .number {
                    font-weight: 750;
                    text-align: center;
                }

                .pill {
                    display: inline-block;
                    padding: 4px 10px;
                    border-radius: 6px;
                    font-size: 11px;
                    font-weight: 750;
                    white-space: nowrap;
                }

                .complete, .info {
                    background: #D8E9DF;
                    color: #245C48;
                }

                .partial, .warning {
                    background: #F5E6CB;
                    color: #895322;
                }

                .unavailable {
                    background: #D9DEDA;
                    color: #52615A;
                }

                .error {
                    background: #F5DFD6;
                    color: #982F28;
                }

                .entry {
                    padding: 13px;
                    margin: 8px 0;
                    border: 1px solid var(--border);
                    border-radius: 9px;
                }

                .entry strong {
                    margin-left: 8px;
                }

                .entry p {
                    margin: 7px 0;
                    overflow-wrap: anywhere;
                }

                .location {
                    color: var(--muted);
                    font-family: Consolas, monospace;
                    font-size: 11px;
                    overflow-wrap: anywhere;
                }

                .empty {
                    padding: 16px;
                    border: 1px dashed var(--border);
                    border-radius: 8px;
                    color: var(--muted);
                    text-align: center;
                }

                ul {
                    padding-left: 24px;
                }

                li {
                    padding: 6px;
                    overflow-wrap: anywhere;
                }

                footer {
                    text-align: center;
                    color: var(--muted);
                    font-size: 12px;
                    padding: 20px;
                }

                @media (max-width: 1000px) {
                    .cards {
                        grid-template-columns: repeat(2, 1fr);
                    }
                }

                @media (max-width: 700px) {
                    body { padding: 10px; }
                    .layout { grid-template-columns: 1fr; }
                    nav { position: static; }
                    nav a { display: inline-block; }
                    header { flex-wrap: wrap; }
                    .brand h1 { font-size: 18px; }
                    .metric-card { padding: 10px; }
                    .hero h2 { font-size: 27px; }
                }

                @media print {
                    body { padding: 0; background: white; }
                    nav { display: none; }
                    .layout { display: block; }
                    .cards { grid-template-columns: repeat(4, 1fr); }
                    section { box-shadow: none; }
                    .entry, tr, .metric-card {
                        break-inside: avoid;
                    }
                    th, .pill, .metric-icon {
                        print-color-adjust: exact;
                        -webkit-print-color-adjust: exact;
                    }
                }

                </style>
                </head>
                <body>

                <header>
                    <div class="logo">
                        <svg width="34" height="34"
                             viewBox="0 0 32 32"
                             fill="none"
                             stroke="#E2FA91"
                             stroke-width="1.7"
                             aria-hidden="true">
                            <path d="M16 4L28 11V21L16 28L4 21V11Z
                                     M4 11L16 18L28 11
                                     M16 18V28
                                     M10 7.5L22 14.5V24"/>
                        </svg>
                    </div>

                    <div class="brand">
                        <h1>Code Metrics &amp; UML Analyzer</h1>
                        <div class="eyebrow">
                            JAVA / PROJECT ANALYSIS REPORT
                        </div>
                    </div>

                    <div class="export-label">
                        EXPORTED REPORT
                    </div>
                </header>

                <div class="layout">

                <nav aria-label="Report navigation">
                    <small>REPORT WORKSPACE</small>
                    <a href="#overview">Overview</a>
                    <a href="#classes">Classes</a>
                    <a href="#metrics">Metrics</a>
                    <a href="#cycles">Package cycles</a>
                    <a href="#findings">Quality findings</a>
                    <a href="#skipped">Skipped checks</a>
                    <a href="#diagnostics">Diagnostics</a>
                </nav>

                <main>

                <div class="hero" id="overview">
                    <div class="eyebrow">
                        01 / PROJECT OVERVIEW
                    </div>

                    <h2>Project analysis</h2>

                    <p>Architecture, metrics and quality assessment</p>
                </div>
                """);

        html.append("<div class=\"project-path\">Project: ")
                .append(escape(
                        result.getProject().getRootPath().toString()))
                .append("</div>");

        html.append("<div class=\"cards\">");

        appendCard(html, "Classes",
                result.getProject().getClasses().size(),
                "C", "");

        appendCard(html, "Packages",
                packages, "P", "mint");

        appendCard(html, "Metrics",
                result.getMetrics().getValues().size(),
                "M", "sage");

        appendCard(html, "Quality findings",
                result.getQuality().getFindings().size(),
                "!", "amber");

        html.append("</div>");

        appendClasses(html, result);
        appendMostComplexClass(html, result);
        appendMetrics(html, result);
        appendCycles(html, result);
        appendFindings(html, result);
        appendSkippedChecks(html, result);

        html.append("""
                <section id="diagnostics">
                <h2>Diagnostics</h2>
                """);

        if (diagnostics.isEmpty()) {

            appendEmpty(html, "No diagnostics reported.");

        } else {

            appendDiagnostics(html, diagnostics);
        }

        html.append("""
                </section>

                <footer>
                    Code Metrics &amp; UML Analyzer
                    &nbsp; | &nbsp; Project analysis report
                </footer>

                </main>
                </div>
                </body>
                </html>
                """);

        return html.toString();
    }

    private void appendCard(
            StringBuilder html,
            String title,
            long value,
            String symbol,
            String accent) {

        html.append("<div class=\"metric-card\">")
                .append("<div class=\"metric-icon ")
                .append(accent)
                .append("\">")
                .append(symbol)
                .append("</div>")
                .append("<div class=\"card-value\"><span>")
                .append(escape(title))
                .append("</span><strong>")
                .append(value)
                .append("</strong></div></div>");
    }

    private void appendClasses(
            StringBuilder html, AnalysisResult result) {

        html.append("<section id=\"classes\"><h2>Classes</h2>");

        if (result.getProject().getClasses().isEmpty()) {

            appendEmpty(html, "No classes discovered.");

        } else {

            html.append("<ul>");

            for (ClassInfo info : result.getProject().getClasses()) {

                html.append("<li class=\"element\">")
                        .append(escape(info.getQualifiedName()))
                        .append("</li>");
            }

            html.append("</ul>");
        }

        html.append("</section>");
    }

    private void appendMostComplexClass(
            StringBuilder html, AnalysisResult result) {

        var mostComplex = MostComplexClass.find(
                result.getMetrics(),
                result.getProject().getClasses()
                        .stream()
                        .map(ClassInfo::getQualifiedName)
                        .toList());

        String summary = mostComplex
                .map(metric ->
                        "Most complex class (complete measurements): "
                                + metric.getElementId()
                                + " | CC: "
                                + metric.getValue().getAsInt())
                .orElse("Most complex class: Unavailable");

        html.append("<section id=\"complexity\">")
                .append("<h2>Complexity Overview</h2>")
                .append("<p>")
                .append(escape(summary))
                .append("</p></section>");
    }

    private void appendMetrics(
            StringBuilder html, AnalysisResult result) {

        html.append("""
                <section id="metrics">
                <h2>Metrics</h2>
                <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>Element</th>
                        <th>Metric</th>
                        <th>Value</th>
                        <th>Status</th>
                    </tr>
                    </thead>
                    <tbody>
                """);

        for (MetricValue metric : result.getMetrics().getValues()) {

            String value = metric.getValue().isPresent()
                    ? String.valueOf(metric.getValue().getAsInt())
                    : "Unavailable";

            String status = metric.getValue().isEmpty()
                    ? "Unavailable"
                    : metric.isComplete() ? "Complete" : "Partial";

            String style = metric.getValue().isEmpty()
                    ? "unavailable"
                    : metric.isComplete() ? "complete" : "partial";

            html.append("<tr><td class=\"element\">")
                    .append(escape(metric.getElementId()))
                    .append("</td><td>")
                    .append(metric.getKind())
                    .append("</td><td class=\"number\">")
                    .append(value)
                    .append("</td><td>");

            appendPill(html, style, status);

            html.append("</td></tr>");
        }

        if (result.getMetrics().getValues().isEmpty()) {

            html.append("""
                    <tr>
                    <td colspan="4">No metrics available.</td>
                    </tr>
                    """);
        }

        html.append("</tbody></table></div></section>");
    }

    private void appendCycles(
            StringBuilder html, AnalysisResult result) {

        html.append("""
                <section id="cycles">
                <h2>Package Cycles</h2>
                """);

        List<List<String>> cycles =
                result.getQuality().getPackageCycles();

        if (cycles.isEmpty()) {

            appendEmpty(html, "No package cycles reported.");

        } else {

            for (List<String> cycle : cycles) {

                html.append("<div class=\"entry\">");

                appendPill(html, "warning", "CYCLE");

                html.append("<p>")
                        .append(escape(String.join(", ", cycle)))
                        .append("</p></div>");
            }
        }

        html.append("</section>");
    }

    private void appendFindings(
            StringBuilder html, AnalysisResult result) {

        html.append("""
                <section id="findings">
                <h2>Quality and Architecture Findings</h2>
                """);

        if (result.getQuality().getFindings().isEmpty()) {

            appendEmpty(html, "No quality findings reported.");

        } else {

            for (QualityFinding finding :
                    result.getQuality().getFindings()) {

                html.append("<div class=\"entry\">");

                appendPill(
                        html,
                        severityStyle(finding.getSeverity().name()),
                        finding.getSeverity().name());

                html.append("<strong>")
                        .append(escape(finding.getFindingId()))
                        .append("</strong><p>")
                        .append(escape(finding.getMessage()))
                        .append("</p>");

                finding.getLocation().ifPresent(
                        location -> appendLocation(html, location));

                html.append("</div>");
            }
        }

        html.append("</section>");
    }

    private void appendSkippedChecks(
            StringBuilder html, AnalysisResult result) {

        html.append("""
                <section id="skipped">
                <h2>Skipped Checks</h2>
                """);

        List<String> skipped =
                result.getQuality().getSkippedChecks();

        if (skipped.isEmpty()) {

            appendEmpty(html, "No skipped checks reported.");

        } else {

            appendPill(
                    html, "warning",
                    skipped.size() + " skipped");

            html.append("""
                    <p>The following checks were not evaluated
                    because their required configuration was not provided.</p>
                    <ul>
                    """);

            for (String check : skipped) {

                html.append("<li>")
                        .append(escape(check))
                        .append("</li>");
            }

            html.append("</ul>");
        }

        html.append("</section>");
    }

    private void appendDiagnostics(
            StringBuilder html,
            List<AnalysisDiagnostic> diagnostics) {

        for (AnalysisDiagnostic diagnostic : diagnostics) {

            html.append("<div class=\"entry\">");

            appendPill(
                    html,
                    severityStyle(diagnostic.getSeverity().name()),
                    diagnostic.getSeverity().name());

            html.append("<strong>")
                    .append(escape(diagnostic.getCode()))
                    .append("</strong><p>")
                    .append(escape(diagnostic.getMessage()))
                    .append("</p>");

            diagnostic.getLocation().ifPresent(
                    location -> appendLocation(html, location));

            html.append("</div>");
        }
    }

    private void appendLocation(
            StringBuilder html, SourceLocation location) {

        html.append("<div class=\"location\">")
                .append(escape(location.getFilePath().toString()))
                .append(":")
                .append(location.getStartLine())
                .append(":")
                .append(location.getStartColumn())
                .append("</div>");
    }

    private void appendPill(
            StringBuilder html, String style, String text) {

        html.append("<span class=\"pill ")
                .append(style)
                .append("\">")
                .append(escape(text))
                .append("</span>");
    }

    private void appendEmpty(StringBuilder html, String message) {

        html.append("<div class=\"empty\">")
                .append(escape(message))
                .append("</div>");
    }

    private String severityStyle(String severity) {

        return switch (severity) {
            case "ERROR" -> "error";
            case "WARNING" -> "warning";
            default -> "info";
        };
    }

    private String escape(String text) {

        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}