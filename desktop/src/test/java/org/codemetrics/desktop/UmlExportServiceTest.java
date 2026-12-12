package org.codemetrics.desktop;

import org.codemetrics.api.PlantUmlExporter;
import org.codemetrics.model.ProjectModel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class UmlExportServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void exportsCompleteProject() throws IOException {
        ProjectModel project =
                SampleAnalysis.create().getProject();

        String expected = "@startuml\n@enduml\n";

        PlantUmlExporter exporter = (model, filter) -> {
            assertSame(project, model);
            assertNull(filter);
            return expected;
        };

        UmlExportService service =
                new UmlExportService(exporter);

        Path destination = tempDir.resolve("diagram.puml");

        service.export(project, null, destination);

        assertTrue(Files.isRegularFile(destination));
        assertEquals(expected, Files.readString(destination));
    }

    @Test
    void forwardsSelectedPackage() throws IOException {
        ProjectModel project =
                SampleAnalysis.create().getProject();

        PlantUmlExporter exporter = (model, filter) -> {
            assertSame(project, model);
            assertEquals("model", filter);
            return "@startuml\n@enduml\n";
        };

        UmlExportService service =
                new UmlExportService(exporter);

        service.export(
                project,
                "model",
                tempDir.resolve("model.puml"));
    }

    @Test
    void reportsFileWritingErrors() {
        ProjectModel project =
                SampleAnalysis.create().getProject();

        UmlExportService service =
                new UmlExportService(
                        (model, filter) -> "@startuml\n@enduml\n");

        Path destination =
                tempDir.resolve("missing").resolve("diagram.puml");

        assertThrows(IOException.class, () ->
                service.export(project, null, destination));
    }
}