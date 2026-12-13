
package org.codemetrics.desktop;

import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class UmlRenderingReuseTest {

    private UmlDiagramView diagram;

    @Start
    void start(Stage stage) {

        diagram = new UmlDiagramView(
                SampleAnalysis.create().getProject());

        stage.setScene(
                new Scene(diagram, 900, 600));

        stage.show();
    }

    @Test
    void reusesRelationshipArrowsAfterLayoutChanges(
            FxRobot robot) {

        robot.interact(() -> {

            Pane arrows = (Pane)
                    diagram.lookup("#umlArrowLayer");

            FlowPane classes = (FlowPane)
                    diagram.lookup("#umlClassContainer");

            assertNotNull(arrows);
            assertNotNull(classes);

            StackPane canvas =
                    (StackPane) arrows.getParent();

            resize(canvas, 300);

            List<Node> originalArrows =
                    List.copyOf(arrows.getChildren());

            assertFalse(originalArrows.isEmpty());

            Bounds originalPosition =
                    classes.getChildren()
                            .get(1)
                            .getBoundsInParent();

            resize(canvas, 1100);

            Bounds newPosition =
                    classes.getChildren()
                            .get(1)
                            .getBoundsInParent();

            assertTrue(
                    originalPosition.getMinX()
                            != newPosition.getMinX()
                    || originalPosition.getMinY()
                            != newPosition.getMinY(),
                    "The class layout must actually change");

            assertEquals(
                    originalArrows.size(),
                    arrows.getChildren().size());

            for (int i = 0;
                    i < originalArrows.size(); i++) {

                assertSame(
                        originalArrows.get(i),
                        arrows.getChildren().get(i),
                        "Existing arrows must be reused");
            }
        });
    }

    @Test
    void reusesPackageDecorationsAfterResize(
            FxRobot robot) {

        robot.interact(() -> {

            Pane packages = (Pane)
                    diagram.lookup("#umlPackageLayer");

            assertNotNull(packages);

            StackPane canvas =
                    (StackPane) packages.getParent();

            resize(canvas, 300);

            assertFalse(
                    packages.getChildren().isEmpty());

            Node originalDecoration =
                    packages.getChildren().get(0);

            resize(canvas, 1100);

            assertFalse(
                    packages.getChildren().isEmpty());

            assertSame(
                    originalDecoration,
                    packages.getChildren().get(0),
                    "Existing package decorations "
                            + "must be reused");
        });
    }

    private void resize(
            StackPane canvas, double width) {

        canvas.resize(width, 1800);
        canvas.requestLayout();
        canvas.layout();
    }
}
