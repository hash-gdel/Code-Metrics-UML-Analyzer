package org.codemetrics.desktop;

import javafx.stage.Stage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.framework.junit5.ApplicationTest;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class UmlPngExportTest extends ApplicationTest {

    @TempDir
    Path directory;

    private WorkspaceView workspace;

    @Override
    public void start(Stage stage) {

        new Main().start(stage);

        workspace = (WorkspaceView)
                stage.getScene().getRoot();
    }

    @Test
    void providesPngExportButton() {

        interact(() -> assertFalse(
                lookup("#exportPngButton")
                        .queryButton().isDisabled()));
    }

    @Test
    void exportsValidPngImage() throws Exception {

        Path destination =
                directory.resolve("diagram.png");

        interact(() -> assertDoesNotThrow(
                () -> workspace.exportPng(destination)));

        assertTrue(Files.isRegularFile(destination));

        BufferedImage image =
                ImageIO.read(destination.toFile());

        assertNotNull(image);

        assertTrue(image.getWidth() > 0);
        assertTrue(image.getHeight() > 0);
    }

    @Test
    void preservesPlantUmlExport() {

        interact(() -> assertFalse(
                lookup("#exportUmlButton")
                        .queryButton().isDisabled()));
    }
}