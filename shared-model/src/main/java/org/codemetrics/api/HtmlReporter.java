
package org.codemetrics.api;

import java.io.IOException;
import java.nio.file.Path;

import org.codemetrics.model.AnalysisResult;

public interface HtmlReporter {

    void write(
        AnalysisResult result,
        Path destination
    ) throws IOException;
}
