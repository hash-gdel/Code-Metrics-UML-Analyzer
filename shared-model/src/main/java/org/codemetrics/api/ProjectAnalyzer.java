
package org.codemetrics.api;

import java.nio.file.Path;
import java.util.List;
import org.codemetrics.model.ProjectModel;

public interface ProjectAnalyzer {

    ProjectModel analyze(
        Path projectPath,
        List<Path> classpathEntries
    );
}
