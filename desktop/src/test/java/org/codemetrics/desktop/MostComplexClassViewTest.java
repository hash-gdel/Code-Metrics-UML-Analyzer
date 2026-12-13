
package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class MostComplexClassViewTest {

    private WorkspaceView workspace;
    private AnalysisResult sample;

    @Start
    void start(Stage stage) {

        sample = SampleAnalysis.create();

        MetricsReport metrics = new MetricsReport(List.of(
                new MetricValue(
                        MetricKind.CC,
                        "model.Person", 5, true),
                new MetricValue(
                        MetricKind.CC,
                        "service.StudentService", 12, true),
                new MetricValue(
                        MetricKind.CC,
                        "model.Student", 50, false),
                new MetricValue(
                        MetricKind.CC,
                        "model.Person#getName()", 100, true)
        ));

        workspace = new WorkspaceView(
                new AnalysisResult(
                        sample.getProject(),
                        metrics,
                        sample.getQuality()));

        stage.setScene(
                new Scene(workspace, 1200, 800));

        stage.show();
    }

    @Test
    void displaysMostComplexClass(FxRobot robot) {

        openMetricsTab(robot);

        String text = summary(robot).getText();

        assertTrue(text.contains("service.StudentService"));
        assertTrue(text.contains("12"));
        assertTrue(text.contains("complete"));
    }

    @Test
    void displaysUnavailableWhenNoReliableMetricsExist(
            FxRobot robot) {

        robot.interact(() ->
                workspace.setAnalysisResult(
                        new AnalysisResult(
                                sample.getProject(),
                                new MetricsReport(List.of()),
                                sample.getQuality())));

        openMetricsTab(robot);

        assertTrue(summary(robot).getText()
                .contains("Unavailable"));
    }

    private void openMetricsTab(FxRobot robot) {

        TabPane tabs = robot.lookup("#workspaceTabs")
                .queryAs(TabPane.class);

        robot.interact(() ->
                tabs.getSelectionModel().select(
                        tabs.getTabs().stream()
                                .filter(tab ->
                                        "Metrics".equals(tab.getText()))
                                .findFirst()
                                .orElseThrow()));
    }

    private Label summary(FxRobot robot) {

        return robot.lookup("#mostComplexClass")
                .queryAs(Label.class);
    }
}
