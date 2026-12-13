
package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.layout.FlowPane;
import javafx.stage.Stage;

import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class UmlExportLayoutTest extends ApplicationTest {

    private UmlDiagramView diagram;

    @Override
    public void start(Stage stage) {

        diagram = new UmlDiagramView(
                SampleAnalysis.create().getProject());

        stage.setScene(new Scene(diagram, 900, 600));
        stage.show();
    }

    private FlowPane container() {

        return (FlowPane)
                diagram.lookup("#umlClassContainer");
    }

    @Test
    void usesWideLayoutDuringExport() {

        interact(() -> {

            double originalWidth = container().getWidth();

            int classCount =
                    container().getChildren().size();

            assertDoesNotThrow(() ->
                    diagram.withExportLayout(() -> {

                        assertTrue(
                                container().getWidth() >= 3000);

                        assertEquals(classCount,
                                container().getChildren().size());
                    }));

            assertEquals(originalWidth,
                    container().getWidth(), 1.0);
        });
    }

    @Test
    void preservesUserZoom() {

        interact(() -> {

            diagram.setZoom(1.4);

            assertDoesNotThrow(() ->
                    diagram.withExportLayout(() ->
                            assertEquals(1.0,
                                    diagram.getZoom(), 0.001)));

            assertEquals(1.4,
                    diagram.getZoom(), 0.001);
        });
    }

    @Test
    void restoresLayoutAfterExportFailure() {

        interact(() -> {

            double originalWidth = container().getWidth();

            assertThrows(IOException.class, () ->
                    diagram.withExportLayout(() -> {

                        throw new IOException("Export failed");
                    }));

            assertEquals(originalWidth,
                    container().getWidth(), 1.0);
        });
    }
}
