package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.TabPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import org.codemetrics.model.MetricValue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class WorkspaceMetricsTest {
    @Start
    void start(Stage stage) {
        WorkspaceView workspace =
                new WorkspaceView(SampleAnalysis.create());
        stage.setScene(new Scene(workspace, 1200, 800));
        stage.show();
    }
    @Test
    void containsUmlAndMetricsTabs(FxRobot robot) {
        TabPane tabs = tabPane(robot);
        assertTrue(tabs.getTabs().stream()
                .anyMatch(t -> t.getText().equals("UML")));
        assertTrue(tabs.getTabs().stream()
                .anyMatch(t -> t.getText().equals("Metrics")));
    }
    @Test
    void selectsUmlTabInitially(FxRobot robot) {
        assertEquals("UML", tabPane(robot)
                .getSelectionModel().getSelectedItem().getText());
    }
    @Test
    void displaysMetricsWhenTabSelected(FxRobot robot) {
        TabPane tabs = tabPane(robot);
        Tab metrics = tabs.getTabs().stream()
                .filter(t -> t.getText().equals("Metrics"))
                .findFirst().orElseThrow();

        robot.interact(() ->
                tabs.getSelectionModel().select(metrics));

        TableView<MetricValue> table =
                robot.lookup("#metricTable").queryTableView();

        assertEquals(6, table.getItems().size());
    }
    @Test
    void preventsClosingWorkspaceTabs(FxRobot robot) {
        assertTrue(tabPane(robot).getTabs().stream()
                .noneMatch(Tab::isClosable));
    }
    private TabPane tabPane(FxRobot robot) {
        return robot.lookup("#workspaceTabs")
                .queryAs(TabPane.class);
    }
}
