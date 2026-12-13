package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.stage.Stage;
import org.codemetrics.model.ClassInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class WorkspaceRedesignTest {
    private WorkspaceView workspace;

    @Start
    void start(Stage stage) {
        workspace = new WorkspaceView(SampleAnalysis.create());
        stage.setScene(new Scene(workspace, 1200, 800));
        stage.show();
    }

    @Test
    void searchAndPackageFilterWorkTogether(FxRobot robot) {
        robot.interact(() -> {
            TextField search = (TextField) workspace.lookup("#classSearch");
            search.setText("STUDENT");
            assertEquals(2, classList().getItems().size());
            assertEquals(2, diagram().getChildren().size());
            @SuppressWarnings("unchecked")
            ComboBox<String> packages = (ComboBox<String>) workspace.lookup("#packageSelector");
            packages.setValue("model");
            assertEquals(1, classList().getItems().size());
            assertEquals("model.Student", classList().getItems().get(0).getQualifiedName());
            search.setText("not-found");
            assertTrue(classList().getItems().isEmpty());
            assertTrue(diagram().getChildren().isEmpty());
            assertEquals("No class selected", selectedName());
            search.clear();
            assertEquals(2, diagram().getChildren().size());
        });
    }

    @Test
    void inspectorFollowsExplorerSelection(FxRobot robot) {
        robot.interact(() -> {
            classList().getSelectionModel().select(1);
            assertEquals("Student", selectedName());
        });
    }

    @Test
    void diagramSelectionUpdatesExplorer(FxRobot robot) {
        robot.interact(() -> {
            UmlClassView service = (UmlClassView) diagram().getChildren().get(2);
            javafx.event.Event.fireEvent(service, new javafx.scene.input.MouseEvent(
                    javafx.scene.input.MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0,
                    javafx.scene.input.MouseButton.PRIMARY, 1,
                    false, false, false, false, false, false, false,
                    false, false, true, null));
            assertEquals("service.StudentService", classList().getSelectionModel()
                    .getSelectedItem().getQualifiedName());
            assertEquals("StudentService", selectedName());
        });
    }

    @Test
    void zoomControlsChangeAndResetScale(FxRobot robot) {
        robot.interact(() -> {
            fire("zoomInButton");
            assertEquals("120%", ((Label) workspace.lookup("#zoomLevel")).getText());
            fire("zoomOutButton");
            assertEquals("100%", ((Label) workspace.lookup("#zoomLevel")).getText());
            fire("zoomInButton");
            fire("resetZoomButton");
            assertEquals("100%", ((Label) workspace.lookup("#zoomLevel")).getText());
        });
    }

    @SuppressWarnings("unchecked")
    private ListView<ClassInfo> classList() {
        return (ListView<ClassInfo>) workspace.lookup("#classList");
    }

    private FlowPane diagram() { return (FlowPane) workspace.lookup("#umlClassContainer"); }
    private String selectedName() { return ((Label) workspace.lookup("#selectedClassName")).getText(); }
    private void fire(String id) { ((Button) workspace.lookup("#" + id)).fire(); }
}
