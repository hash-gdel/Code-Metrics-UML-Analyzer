
package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.stage.Stage;
import javafx.stage.Window;

import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

import static org.junit.jupiter.api.Assertions.*;

class WorkspacePackageGraphTest extends ApplicationTest {

    private WorkspaceView workspace;

    @Override
    public void start(Stage stage) {

        workspace = new WorkspaceView(
                SampleAnalysis.create());

        stage.setScene(
                new Scene(workspace, 1200, 800));

        stage.show();
    }

    @Test
    void providesPackageGraphButton() {

        interact(() -> {

            Button button = (Button) workspace.lookup(
                    "#packageGraphButton");

            assertNotNull(button);
            assertFalse(button.isDisabled());
        });
    }

    @Test
    void opensPackageDependencyGraph() {

        interact(() -> {

            Button button = (Button) workspace.lookup(
                    "#packageGraphButton");

            assertNotNull(button);

            button.fire();

            DialogPane pane = Window.getWindows()
                    .stream()
                    .filter(Window::isShowing)
                    .filter(window -> window.getScene() != null)
                    .map(window -> window.getScene()
                            .lookup("#packageGraphDialog"))
                    .filter(DialogPane.class::isInstance)
                    .map(DialogPane.class::cast)
                    .findFirst()
                    .orElseThrow();

            try {

                assertInstanceOf(
                        PackageDependencyGraphView.class,
                        pane.getContent());

                assertFalse(
                        pane.lookupAll(".package-node").isEmpty());

            } finally {

                ((Button) pane.lookupButton(
                        ButtonType.CLOSE)).fire();
            }
        });
    }
}
