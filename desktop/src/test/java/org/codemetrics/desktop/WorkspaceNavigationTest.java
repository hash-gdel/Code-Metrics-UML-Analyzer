package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class WorkspaceNavigationTest {

    private WorkspaceView workspace;

    @Start
    void start(Stage stage) {
        workspace = new WorkspaceView(
                SampleAnalysis.create());

        stage.setScene(new Scene(workspace, 1200, 800));
        stage.show();
    }

    @Test
    void containsNavigationSidebar(FxRobot robot) {
        robot.interact(() -> {
            assertNotNull(
                    workspace.lookup("#navigationSidebar"));

            assertNotNull(
                    workspace.lookup("#architectureNav"));

            assertNotNull(
                    workspace.lookup("#metricsNav"));

            assertNotNull(
                    workspace.lookup("#diagnosticsNav"));
        });
    }

    @Test
    void navigatesBetweenWorkspaceViews(FxRobot robot) {
        robot.interact(() -> {
            TabPane tabs = (TabPane)
                    workspace.lookup("#workspaceTabs");

            assertNotNull(tabs);

            selectView("metricsNav");
            assertEquals(1, tabs.getSelectionModel()
                    .getSelectedIndex());

            selectView("diagnosticsNav");
            assertEquals(2, tabs.getSelectionModel()
                    .getSelectedIndex());

            selectView("architectureNav");
            assertEquals(0, tabs.getSelectionModel()
                    .getSelectedIndex());
        });
    }

    private void selectView(String id) {
        Button button = (Button)
                workspace.lookup("#" + id);

        assertNotNull(button);

        button.fire();
    }
}