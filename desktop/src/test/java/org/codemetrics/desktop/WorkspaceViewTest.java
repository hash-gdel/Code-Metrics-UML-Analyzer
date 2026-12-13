package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.stage.Stage;

import org.codemetrics.model.AnalysisResult;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.MetricsReport;
import org.codemetrics.model.QualityReport;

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
class WorkspaceViewTest {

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
    void containsProjectExplorer(FxRobot robot) {
        assertNotNull(robot.lookup("#projectExplorer").query());
    }

    @Test
    void displaysAllClassesInitially(FxRobot robot) {
        ListView<ClassInfo> list =
                robot.lookup("#classList").queryListView();

        assertEquals(3, list.getItems().size());
    }

    @Test
    void filtersClassesInsideWorkspace(FxRobot robot) {
        ComboBox<String> selector =
                robot.lookup("#packageSelector").queryComboBox();

        robot.interact(() ->
                selector.getSelectionModel().select("service"));

        ListView<ClassInfo> list =
                robot.lookup("#classList").queryListView();

        assertEquals(List.of("service.StudentService"),
                list.getItems().stream()
                        .map(ClassInfo::getQualifiedName)
                        .toList());
    }

    @Test
    void showsOpenProjectFolderButton(FxRobot robot) {
        Button button = robot.lookup("#openProjectFolder")
                .queryAs(Button.class);

        assertEquals("Open project folder", button.getText());
        assertTrue(button.isVisible());
    }

    @Test
    void refreshesClassesWhenAnalysisResultChanges(FxRobot robot) {
        ProjectModel project = new ProjectModel(
                projectDir, List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of());

        AnalysisResult newResult = new AnalysisResult(
                project,
                new MetricsReport(List.of()),
                new QualityReport(List.of(), List.of(), List.of()));

        robot.interact(() ->
                workspace.setAnalysisResult(newResult));

        ListView<ClassInfo> list =
                robot.lookup("#classList").queryListView();

        assertTrue(list.getItems().isEmpty());
    }
}