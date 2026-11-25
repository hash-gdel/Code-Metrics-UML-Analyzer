package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class WorkspaceUmlArrowTest {
    @Start
    void start(Stage stage) {
        WorkspaceView workspace =
                new WorkspaceView(SampleAnalysis.create());
        stage.setScene(new Scene(workspace, 1200, 800));
        stage.show();
    }
    @Test
    void displaysAllRelationshipArrows(FxRobot robot) {
        assertEquals(2, arrows(robot).getChildren().size());
    }
    @Test
    void displaysOnlyModelRelationships(FxRobot robot) {
        selectPackage(robot, "model");
        assertEquals(1, arrows(robot).getChildren().size());
    }
    @Test
    void hidesRelationshipsWithInvisibleClasses(FxRobot robot) {
        selectPackage(robot, "service");
        assertTrue(arrows(robot).getChildren().isEmpty());
    }
    @Test
    void restoresRelationshipArrows(FxRobot robot) {
        selectPackage(robot, "service");
        selectPackage(robot, "All packages");
        assertEquals(2, arrows(robot).getChildren().size());
    }
    @Test
    void usesGraphicalArrowComponents(FxRobot robot) {
        assertEquals(2, arrows(robot).getChildren().size());
        assertTrue(arrows(robot).getChildren().stream()
                .allMatch(node -> node instanceof UmlRelationshipArrow));
    }
    private Pane arrows(FxRobot robot) {
        return robot.lookup("#umlArrowLayer").queryAs(Pane.class);
    }
    private void selectPackage(FxRobot robot, String name) {
        ComboBox<String> selector =
                robot.lookup("#packageSelector").queryComboBox();
        robot.interact(() ->
                selector.getSelectionModel().select(name));
    }
}
