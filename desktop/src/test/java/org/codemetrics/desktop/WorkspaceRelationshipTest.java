package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.ListView;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class WorkspaceRelationshipTest {
    @Start
    void start(Stage stage) {
        WorkspaceView workspace =
                new WorkspaceView(SampleAnalysis.create());
        stage.setScene(new Scene(workspace, 1200, 800));
        stage.show();
    }
    @Test
    void containsRelationshipPanel(FxRobot robot) {
        assertNotNull(robot.lookup("#relationshipList").query());
    }
    @Test
    void displaysProjectRelationships(FxRobot robot) {
        ListView<String> list =
                robot.lookup("#relationshipList").queryListView();

        assertEquals(2, list.getItems().size());
        assertTrue(list.getItems().contains(
                "model.Student extends model.Person"));
        assertTrue(list.getItems().contains(
                "service.StudentService uses model.Student"));
    }
}
