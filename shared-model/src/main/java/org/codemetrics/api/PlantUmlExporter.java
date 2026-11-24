
package org.codemetrics.api;

import org.codemetrics.model.ProjectModel;

public interface PlantUmlExporter {

    String export(
        ProjectModel project,
        String packageFilter
    );
}
