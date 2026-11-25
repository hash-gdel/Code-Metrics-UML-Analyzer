package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class WorkspaceUmlIntegrationTest {
    @Start
    void start(Stage stage) {
        WorkspaceView workspace =
                new WorkspaceView(SampleAnalysis.create());
        stage.setScene(new Scene(workspace, 1200, 800));
        stage.show();
    }
    @Test
    void displaysAllUmlClassesInitially(FxRobot robot) {
        assertEquals(List.of("Person", "Student", "StudentService"),
                visibleNames(robot));
    }
    @Test
    void updatesDiagramForModelPackage(FxRobot robot) {
        selectPackage(robot, "model");
        assertEquals(List.of("Person", "Student"),
                visibleNames(robot));
    }
    @Test
    void updatesDiagramForServicePackage(FxRobot robot) {
        selectPackage(robot, "service");
        assertEquals(List.of("StudentService"),
                visibleNames(robot));
    }
    @Test
    void restoresCompleteDiagram(FxRobot robot) {
        selectPackage(robot, "service");
        selectPackage(robot, "All packages");
        assertEquals(3, visibleNames(robot).size());
    }
    private void selectPackage(FxRobot robot, String name) {
        ComboBox<String> selector =
                robot.lookup("#packageSelector").queryComboBox();
        robot.interact(() ->
                selector.getSelectionModel().select(name));
    }
    private List<String> visibleNames(FxRobot robot) {
        FlowPane container = robot.lookup("#umlClassContainer")
                .queryAs(FlowPane.class);
        return container.getChildren().stream()
                .map(node -> (Label) node.lookup("#umlClassName"))
                .map(Label::getText)
                .toList();
    }
}
