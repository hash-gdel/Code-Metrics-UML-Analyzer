package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.ListView;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class RelationshipViewTest {
    @Start
    void start(Stage stage) {
        RelationshipView view = new RelationshipView(
                SampleAnalysis.create().getProject());
        stage.setScene(new Scene(view, 600, 300));
        stage.show();
    }
    @Test
    void displaysInheritance(FxRobot robot) {
        assertTrue(relationships(robot).contains(
                "model.Student extends model.Person"));
    }
    @Test
    void displaysDependency(FxRobot robot) {
        assertTrue(relationships(robot).contains(
                "service.StudentService uses model.Student"));
    }
    @Test
    void displaysExpectedNumberOfRelationships(FxRobot robot) {
        assertEquals(2, relationships(robot).size());
    }
    private List<String> relationships(FxRobot robot) {
        ListView<String> list =
                robot.lookup("#relationshipList").queryListView();
        return List.copyOf(list.getItems());
    }
}
