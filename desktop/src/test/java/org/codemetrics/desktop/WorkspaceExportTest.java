package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.stage.Stage;

import org.codemetrics.analysis.JavaPlantUmlExporter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class WorkspaceExportTest {

    @TempDir
    Path tempDir;

    private WorkspaceView workspace;

    @Start
    void start(Stage stage) {
        workspace = new WorkspaceView(
                SampleAnalysis.create(),
                path -> fail("Analysis should not execute"),
                new UmlExportService(
                        new JavaPlantUmlExporter()));

        stage.setScene(new Scene(workspace, 1200, 800));
        stage.show();
    }

    @Test
    void displaysExportButton(FxRobot robot) {
        Button button = robot.lookup("#exportUmlButton")
                .queryAs(Button.class);

        assertTrue(button.isVisible());
        assertFalse(button.isDisabled());
    }

    @Test
    void exportsAllPackages(FxRobot robot) throws IOException {
        Path destination = tempDir.resolve("diagram.puml");

        robot.interact(() -> {
            assertDoesNotThrow(() ->
                    workspace.exportUml(destination));
        });

        String uml = Files.readString(destination);

        assertTrue(uml.contains("class \"model.Person\""));
        assertTrue(uml.contains("class \"model.Student\""));
        assertTrue(uml.contains(
                "class \"service.StudentService\""));
    }

    @Test
    void exportsOnlySelectedPackage(FxRobot robot)
            throws IOException {

        ComboBox<String> selector =
                robot.lookup("#packageSelector").queryComboBox();

        robot.interact(() ->
                selector.getSelectionModel().select("model"));

        Path destination = tempDir.resolve("model.puml");

        robot.interact(() -> {
            assertDoesNotThrow(() ->
                    workspace.exportUml(destination));
        });

        String uml = Files.readString(destination);

        assertTrue(uml.contains("class \"model.Person\""));
        assertTrue(uml.contains("class \"model.Student\""));
        assertFalse(uml.contains(
                "class \"service.StudentService\""));
    }

    @Test
    void propagatesExportFailure(FxRobot robot) {
        Path destination = tempDir.resolve("missing")
                .resolve("diagram.puml");

        robot.interact(() -> {
            assertThrows(IOException.class, () ->
                    workspace.exportUml(destination));
        });
    }
}