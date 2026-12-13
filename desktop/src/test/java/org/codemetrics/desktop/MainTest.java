package org.codemetrics.desktop;

import javafx.scene.control.Button;
import javafx.stage.Stage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class MainTest {

    @Start
    void start(Stage stage) {
        new Main().start(stage);
    }

    @Test
    void configuresUmlExportAtStartup(FxRobot robot) {
        Button exportButton = robot.lookup("#exportUmlButton")
                .queryAs(Button.class);

        assertTrue(exportButton.isVisible());
        assertFalse(exportButton.isDisabled());
    }
}