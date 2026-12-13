
package org.codemetrics.desktop;

import javafx.scene.Node;
import javafx.scene.Scene;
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
class UmlLayoutStabilityTest {

    private UmlDiagramView diagram;

    @Start
    void start(Stage stage) {

        diagram = new UmlDiagramView(
                SampleAnalysis.create().getProject());

        stage.setScene(
                new Scene(diagram, 900, 500));

        stage.show();
    }

    @Test
    void unchangedLayoutReusesRenderingNodes(
            FxRobot robot) {

        robot.interact(() -> {

            Pane packages = (Pane)
                    diagram.lookup("#umlPackageLayer");

            Pane arrows = (Pane)
                    diagram.lookup("#umlArrowLayer");

            assertNotNull(packages);
            assertNotNull(arrows);

            StackPane canvas =
                    (StackPane) packages.getParent();

            canvas.applyCss();
            canvas.requestLayout();
            canvas.layout();

            List<Node> originalPackages =
                    List.copyOf(packages.getChildren());

            List<Node> originalArrows =
                    List.copyOf(arrows.getChildren());

            assertFalse(originalPackages.isEmpty());

            for (int i = 0; i < 10; i++) {

                canvas.requestLayout();
                canvas.layout();

                assertEquals(
                        originalPackages,
                        packages.getChildren(),
                        "Package decorations must be reused");

                assertEquals(
                        originalArrows,
                        arrows.getChildren(),
                        "Relationship arrows must be reused");
            }
        });
    }
}
