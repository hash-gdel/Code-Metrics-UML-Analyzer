
package org.codemetrics.desktop;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;

import org.codemetrics.application.MostComplexClass;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.MetricsReport;

import java.util.Collection;
import java.util.List;

public class MetricsView extends VBox {

    public MetricsView(MetricsReport report) {
        this(report, List.of());
    }

    public MetricsView(
            MetricsReport report,
            Collection<String> classIds) {

        Label title = new Label("Code metrics");
        title.getStyleClass().add("panel-title");

        Label description = new Label(
                "Structural and complexity measurements");

        description.getStyleClass()
                .add("section-description");

        Label mostComplex = new Label(
                MostComplexClass.find(report, classIds)
                        .map(metric ->
                                "Most complex class "
                                        + "(complete measurements): "
                                        + metric.getElementId()
                                        + " | CC: "
                                        + metric.getValue().getAsInt())
                        .orElse(
                                "Most complex class: Unavailable"));

        mostComplex.setId("mostComplexClass");
        mostComplex.setWrapText(true);

        mostComplex.setStyle(
                "-fx-background-color: #E4EBDD;"
                        + "-fx-text-fill: #315C40;"
                        + "-fx-font-weight: bold;"
                        + "-fx-background-radius: 8px;"
                        + "-fx-padding: 12px;");

        TableView<MetricValue> table = new TableView<>();
        table.setId("metricTable");

        TableColumn<MetricValue, String> metric =
                new TableColumn<>("Metric");

        metric.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getKind().name()));

        metric.setPrefWidth(130);

        styleColumn(metric,
                "-fx-font-weight: bold;"
                + "-fx-font-size: 14px;"
                + "-fx-text-fill: #142429;");

        TableColumn<MetricValue, String> element =
                new TableColumn<>("Element");

        element.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getElementId()));

        element.setPrefWidth(360);

        styleColumn(element,
                "-fx-font-family: 'Consolas';"
                + "-fx-font-size: 12px;"
                + "-fx-text-fill: #344C43;");

        TableColumn<MetricValue, String> value =
                new TableColumn<>("Value");

        value.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getValue().isPresent()
                                ? String.valueOf(
                                        data.getValue()
                                                .getValue()
                                                .getAsInt())
                                : "N/A"));

        value.setPrefWidth(120);

        styleColumn(value,
                "-fx-font-weight: bold;"
                + "-fx-font-size: 16px;"
                + "-fx-text-fill: #142429;");

        TableColumn<MetricValue, String> status =
                new TableColumn<>("Status");

        status.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().isComplete()
                                ? "Complete"
                                : "Incomplete"));

        status.setPrefWidth(160);

        status.setCellFactory(column -> new TableCell<>() {

            @Override
            protected void updateItem(
                    String item, boolean empty) {

                super.updateItem(item, empty);

                setText(null);
                setGraphic(null);

                if (empty || item == null) {
                    return;
                }

                boolean complete = "Complete".equals(item);

                Label badge = new Label(item);

                badge.setStyle(
                        "-fx-background-color: "
                                + (complete
                                        ? "#D2E2CB"
                                        : "#F2D8BC")
                                + ";"
                                + "-fx-text-fill: "
                                + (complete
                                        ? "#315C40"
                                        : "#895322")
                                + ";"
                                + "-fx-font-weight: bold;"
                                + "-fx-font-size: 12px;"
                                + "-fx-background-radius: 6px;"
                                + "-fx-padding: 5px 12px;");

                setAlignment(Pos.CENTER);
                setGraphic(badge);
            }
        });

        table.getColumns().add(metric);
        table.getColumns().add(element);
        table.getColumns().add(value);
        table.getColumns().add(status);

        table.getItems().setAll(report.getValues());

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY);

        table.setPlaceholder(
                new Label("No metrics available"));

        Label count = new Label(
                report.getValues().size()
                        + " metric values available");

        count.getStyleClass().add("section-description");

        setSpacing(12);

        VBox.setVgrow(table, Priority.ALWAYS);

        getChildren().addAll(
                title, description, mostComplex, table, count);
    }

    private void styleColumn(
            TableColumn<MetricValue, String> column,
            String style) {

        column.setCellFactory(col -> new TableCell<>() {

            @Override
            protected void updateItem(
                    String item, boolean empty) {

                super.updateItem(item, empty);

                setText(empty ? null : item);
                setAlignment(Pos.CENTER);
                setStyle(empty ? "" : style);
            }
        });
    }
}
