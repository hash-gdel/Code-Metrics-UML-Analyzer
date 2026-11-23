
package org.codemetrics.api;

import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.MetricsReport;

public interface MetricsEngine {

    MetricsReport calculate(ProjectModel project);

}
