package org.codemetrics.desktop;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.DiagnosticSeverity;

import java.util.List;

public class DiagnosticsView extends VBox {

    public DiagnosticsView(
            List<AnalysisDiagnostic> diagnostics) {

        this(diagnostics, List.of());
    }

    public DiagnosticsView(
            List<AnalysisDiagnostic> diagnostics,
            List<String> skippedChecks) {

        Label title = new Label("Analysis diagnostics");
        title.getStyleClass().add("panel-title");

        Label description = new Label(
                "Messages reported during source analysis");

        description.getStyleClass()
                .add("section-description");

        HBox summary = new HBox(18,
                createSummary(diagnostics, DiagnosticSeverity.INFO),
                createSummary(diagnostics, DiagnosticSeverity.WARNING),
                createSummary(diagnostics, DiagnosticSeverity.ERROR));

        TableView<AnalysisDiagnostic> table = new TableView<>();
        table.setId("diagnosticTable");

        TableColumn<AnalysisDiagnostic, String> severity =
                new TableColumn<>("Severity");

        severity.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getSeverity().name()));

        TableColumn<AnalysisDiagnostic, String> code =
                new TableColumn<>("Code");

        code.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getCode()));

        TableColumn<AnalysisDiagnostic, String> message =
                new TableColumn<>("Message");

        message.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getMessage()));

        severity.setPrefWidth(100);
        code.setPrefWidth(160);
        message.setPrefWidth(400);

        table.getColumns().add(severity);
        table.getColumns().add(code);
        table.getColumns().add(message);

        table.getItems().setAll(diagnostics);

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY);

        table.setPlaceholder(
                new Label("No diagnostics reported"));

        table.setMinHeight(100);

        VBox skippedSection =
                createSkippedChecksSection(skippedChecks);

        setSpacing(12);

        VBox.setVgrow(table, Priority.ALWAYS);

        getChildren().addAll(
                title,
                description,
                summary,
                table,
                skippedSection);
    }

    private VBox createSkippedChecksSection(
            List<String> skippedChecks) {

        Label title = new Label("Skipped checks");
        title.getStyleClass().add("panel-title");

        Label count = new Label(
                skippedChecks.size() + " skipped");

        count.setId("skippedChecksCount");

        count.setStyle(
                "-fx-font-weight: bold;"
                + "-fx-text-fill: #895322;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox heading = new HBox(
                10, title, spacer, count);

        heading.setAlignment(Pos.CENTER_LEFT);

        Label description = new Label(
                skippedChecks.isEmpty()
                        ? "No skipped checks reported."
                        : "These checks were not evaluated because "
                          + "their thresholds were not configured.");

        description.setWrapText(true);

        description.getStyleClass()
                .add("section-description");

        ListView<String> checks = new ListView<>();

        checks.setId("skippedChecksList");
        checks.getItems().setAll(skippedChecks);

        checks.setPlaceholder(
                new Label("No skipped checks reported"));

        checks.setPrefHeight(
                Math.max(55,
                        Math.min(150,
                                skippedChecks.size() * 30 + 10)));

        VBox section = new VBox(
                8, heading, description, checks);

        section.getStyleClass().add("workspace-panel");

        section.setStyle(
                "-fx-border-color: #BFC3BD;"
                + "-fx-border-radius: 8px;"
                + "-fx-background-radius: 8px;"
                + "-fx-padding: 12px;");

        return section;
    }

    private Label createSummary(
            List<AnalysisDiagnostic> diagnostics,
            DiagnosticSeverity severity) {

        long count = diagnostics.stream()
                .filter(d -> d.getSeverity() == severity)
                .count();

        Label label = new Label(
                severity.name() + ": " + count);

        label.setId(switch (severity) {
            case INFO -> "infoCount";
            case WARNING -> "warningCount";
            case ERROR -> "errorCount";
        });

        label.getStyleClass()
                .add("diagnostic-summary");

        return label;
    }
}
