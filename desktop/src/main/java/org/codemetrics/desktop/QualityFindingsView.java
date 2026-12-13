package org.codemetrics.desktop;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.*;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import org.codemetrics.model.FindingSeverity;
import org.codemetrics.model.QualityFinding;

import java.util.List;
import java.util.function.Function;

public final class QualityFindingsView extends VBox {

    public QualityFindingsView(
            List<QualityFinding> findings) {

        setSpacing(8);

        Label title = new Label("Quality findings");

        title.getStyleClass().add("panel-title");

        long errors = findings.stream()
                .filter(finding ->
                        finding.getSeverity()
                                == FindingSeverity.ERROR)
                .count();

        long warnings = findings.stream()
                .filter(finding ->
                        finding.getSeverity()
                                == FindingSeverity.WARNING)
                .count();

        Label summary = new Label(
                findings.size() + " findings  |  "
                        + errors + " errors  |  "
                        + warnings + " warnings");

        summary.setId("qualityFindingsSummary");

        summary.getStyleClass().add(
                "section-description");

        TableView<QualityFinding> table =
                new TableView<>();

        table.setId("qualityFindingsTable");

        table.getColumns().add(
                createColumn(
                        "Severity",
                        finding -> finding.getSeverity().name(),
                        90));

        table.getColumns().add(
                createColumn(
                        "Check",
                        QualityFinding::getFindingId,
                        180));

        table.getColumns().add(
                createColumn(
                        "Message",
                        QualityFinding::getMessage,
                        320));

        table.getColumns().add(
                createColumn(
                        "Source location",
                        finding -> finding.getLocation()
                                .map(location ->
                                        location.getFilePath()
                                                + ":"
                                                + location.getStartLine())
                                .orElse("Unavailable"),
                        220));

        table.getItems().setAll(findings);

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY);

        table.setPlaceholder(
                new Label("No quality findings reported"));

        table.setPrefHeight(180);
        table.setMinHeight(100);

        VBox.setVgrow(table, Priority.ALWAYS);

        getChildren().addAll(
                new Separator(),
                title,
                summary,
                table);
    }

    private TableColumn<QualityFinding, String>
            createColumn(
                    String title,
                    Function<QualityFinding, String> extractor,
                    double width) {

        TableColumn<QualityFinding, String> column =
                new TableColumn<>(title);

        column.setPrefWidth(width);

        column.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        extractor.apply(data.getValue())));

        column.setCellFactory(ignored ->
                new TableCell<>() {

                    @Override
                    protected void updateItem(
                            String value, boolean empty) {

                        super.updateItem(value, empty);

                        setText(empty ? null : value);

                        setTooltip(empty || value == null
                                ? null
                                : new Tooltip(value));
                    }
                });

        return column;
    }
}