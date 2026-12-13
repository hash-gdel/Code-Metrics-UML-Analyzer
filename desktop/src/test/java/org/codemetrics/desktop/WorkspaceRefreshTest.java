package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.stage.Stage;

import org.codemetrics.model.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class WorkspaceRefreshTest {

    @TempDir
    Path projectDir;

    private WorkspaceView workspace;

    @Start
    void start(Stage stage) {
        workspace = new WorkspaceView(SampleAnalysis.create());

        stage.setScene(new Scene(workspace, 1200, 800));
        stage.show();
    }

    @Test
    void refreshesUmlAndRelationships(FxRobot robot) {
        loadEmptyResult(robot);

        FlowPane diagram = robot.lookup("#umlClassContainer")
                .queryAs(FlowPane.class);

        ListView<?> relationships =
                robot.lookup("#relationshipList").queryListView();

        assertTrue(diagram.getChildren().isEmpty());
        assertTrue(relationships.getItems().isEmpty());
    }

    @Test
    void refreshesMetrics(FxRobot robot) {
        loadEmptyResult(robot);
        selectTab(robot, "Metrics");

        TableView<?> table =
                robot.lookup("#metricTable").queryTableView();

        assertTrue(table.getItems().isEmpty());
    }

    @Test
    void refreshesDiagnosticsAndDashboard(FxRobot robot) {
        loadEmptyResult(robot);
        selectTab(robot, "Diagnostics");

        TableView<?> table =
                robot.lookup("#diagnosticTable").queryTableView();

        Label count = robot.lookup("#dashboardDiagnosticsCount")
                .queryAs(Label.class);

        assertTrue(table.getItems().isEmpty());
        assertEquals("0", count.getText());
    }

    @Test
    void displaysDataAgainAfterEmptyResult(FxRobot robot) {
        loadEmptyResult(robot);

        robot.interact(() ->
                workspace.setAnalysisResult(SampleAnalysis.create()));

        ListView<?> classes =
                robot.lookup("#classList").queryListView();

        assertEquals(3, classes.getItems().size());

        selectTab(robot, "Metrics");

        TableView<?> metrics =
                robot.lookup("#metricTable").queryTableView();

        assertEquals(6, metrics.getItems().size());
    }

    private void loadEmptyResult(FxRobot robot) {
        ProjectModel project = new ProjectModel(
                projectDir, List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of());

        AnalysisResult result = new AnalysisResult(
                project,
                new MetricsReport(List.of()),
                new QualityReport(List.of(), List.of(), List.of()));

        robot.interact(() ->
                workspace.setAnalysisResult(result));
    }

    private void selectTab(FxRobot robot, String name) {
        TabPane tabs = robot.lookup("#workspaceTabs")
                .queryAs(TabPane.class);

        robot.interact(() ->
                tabs.getSelectionModel().select(
                        tabs.getTabs().stream()
                                .filter(tab -> tab.getText().equals(name))
                                .findFirst()
                                .orElseThrow()));
    }
}