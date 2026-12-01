package org.codemetrics.desktop;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.MetricsReport;

public class MetricsView extends VBox {
    public MetricsView(MetricsReport report) {
        Label title = new Label("Code metrics");
        title.getStyleClass().add("panel-title");

        Label description = new Label(
                "Structural and complexity measurements");
        description.getStyleClass().add("section-description");

        TableView<MetricValue> table = new TableView<>();
        table.setId("metricTable");

        TableColumn<MetricValue, String> metric =
                new TableColumn<>("Metric");
        metric.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getKind().name()));

        TableColumn<MetricValue, String> element =
                new TableColumn<>("Element");
        element.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getElementId()));

        TableColumn<MetricValue, String> value =
                new TableColumn<>("Value");
        value.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getValue().isPresent()
                                ? String.valueOf(data.getValue()
                                        .getValue().getAsInt())
                                : "N/A"));

        TableColumn<MetricValue, String> status =
                new TableColumn<>("Status");
        status.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().isComplete()
                                ? "Complete" : "Incomplete"));

        table.getColumns().add(metric);
        table.getColumns().add(element);
        table.getColumns().add(value);
        table.getColumns().add(status);

        table.getItems().setAll(report.getValues());
        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("No metrics available"));

        Label count = new Label(
                report.getValues().size() + " metric values available");
        count.getStyleClass().add("section-description");

        setSpacing(12);
        VBox.setVgrow(table, Priority.ALWAYS);
        getChildren().addAll(title, description, table, count);
    }
}
