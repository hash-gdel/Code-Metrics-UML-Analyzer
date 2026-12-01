package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class MetricsViewTest {
    private Stage stage;

    @Start
    void start(Stage stage) {
        this.stage = stage;
        MetricsView view = new MetricsView(
                SampleAnalysis.create().getMetrics());
        stage.setScene(new Scene(view, 800, 400));
        stage.show();
    }
    @Test
    void displaysAllMetricValues(FxRobot robot) {
        assertEquals(6, table(robot).getItems().size());
    }
    @Test
    void displaysAllMetricKinds(FxRobot robot) {
        Set<MetricKind> kinds = table(robot).getItems().stream()
                .map(MetricValue::getKind)
                .collect(Collectors.toSet());
        assertEquals(Set.of(MetricKind.values()), kinds);
    }
    @Test
    void displaysExpectedColumns(FxRobot robot) {
        assertEquals(List.of("Metric", "Element", "Value", "Status"),
                table(robot).getColumns().stream()
                        .map(column -> column.getText())
                        .toList());
    }
    @Test
    void displaysMetricData(FxRobot robot) {
        assertEquals("LOC", cell(robot, 0, 0));
        assertEquals("model.Person", cell(robot, 0, 1));
        assertEquals("7", cell(robot, 0, 2));
        assertEquals("Complete", cell(robot, 0, 3));
    }
    @Test
    void handlesIncompleteMetric(FxRobot robot) {
        MetricsReport report = new MetricsReport(List.of(
                new MetricValue(MetricKind.CC,
                        "model.Person#getName()", null, false)));

        robot.interact(() -> stage.getScene().setRoot(
                new MetricsView(report)));

        assertEquals("N/A", cell(robot, 0, 2));
        assertEquals("Incomplete", cell(robot, 0, 3));
    }
    @Test
    void handlesEmptyMetricsReport(FxRobot robot) {
        robot.interact(() -> stage.getScene().setRoot(
                new MetricsView(new MetricsReport(List.of()))));

        assertTrue(table(robot).getItems().isEmpty());
    }
    private TableView<MetricValue> table(FxRobot robot) {
        return robot.lookup("#metricTable").queryTableView();
    }
    private Object cell(FxRobot robot, int row, int column) {
        return table(robot).getColumns()
                .get(column).getCellData(row);
    }
}
