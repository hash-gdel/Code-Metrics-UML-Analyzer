package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.stage.Stage;
import org.codemetrics.model.ProjectModel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class UmlDiagramViewTest {
    private final ProjectModel project =
            SampleAnalysis.create().getProject();
    private UmlDiagramView diagram;

    @Start
    void start(Stage stage) {
        diagram = new UmlDiagramView(project.getClasses());
        stage.setScene(new Scene(diagram, 900, 500));
        stage.show();
    }
    @Test
    void displaysAllClassesInitially(FxRobot robot) {
        assertEquals(List.of("Person", "Student", "StudentService"),
                visibleNames(robot));
    }
    @Test
    void displaysFilteredPackage(FxRobot robot) {
        robot.interact(() ->
                diagram.setClasses(PackageFilter.filter(project, "model")));
        assertEquals(List.of("Person", "Student"),
                visibleNames(robot));
    }
    @Test
    void replacesPreviousClassBoxes(FxRobot robot) {
        robot.interact(() ->
                diagram.setClasses(PackageFilter.filter(project, "service")));
        assertEquals(List.of("StudentService"),
                visibleNames(robot));
    }
    @Test
    void handlesEmptyClassList(FxRobot robot) {
        robot.interact(() -> diagram.setClasses(List.of()));
        assertTrue(visibleNames(robot).isEmpty());
    }
    @Test
    void restoresAllClasses(FxRobot robot) {
        robot.interact(() -> {
            diagram.setClasses(PackageFilter.filter(project, "model"));
            diagram.setClasses(project.getClasses());
        });
        assertEquals(3, visibleNames(robot).size());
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
