package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.stage.Stage;
import org.codemetrics.model.ClassInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class WorkspaceViewTest {
    @Start
    void start(Stage stage) {
        WorkspaceView workspace =
                new WorkspaceView(SampleAnalysis.create());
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
        var button = robot.lookup("#openProjectFolder")
                .queryAs(javafx.scene.control.Button.class);
        assertEquals("Open project folder", button.getText());
        assertTrue(button.isVisible());
    }
}
