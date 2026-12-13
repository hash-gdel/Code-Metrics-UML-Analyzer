package org.codemetrics.desktop;

import org.codemetrics.api.PlantUmlExporter;
import org.codemetrics.model.ProjectModel;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

public final class UmlExportService {

    private final PlantUmlExporter exporter;

    public UmlExportService(PlantUmlExporter exporter) {
        this.exporter = Objects.requireNonNull(exporter);
    }

    public void export(
            ProjectModel project,
            String packageFilter,
            Path destination) throws IOException {

        Objects.requireNonNull(project);
        Objects.requireNonNull(destination);

        String diagram = exporter.export(
                project, packageFilter);

        Files.writeString(
                destination,
                diagram,
                StandardCharsets.UTF_8);
    }
}