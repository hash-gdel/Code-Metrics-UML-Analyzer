package org.codemetrics.cli;

import org.codemetrics.model.AnalysisResult;
import java.util.Optional;

public final class CliResult {
    private final Optional<AnalysisResult> result;
    private final ExitCode exitCode;

    public CliResult(Optional<AnalysisResult> result, ExitCode exitCode) {
        this.result = result;
        this.exitCode = exitCode;
    }

    public Optional<AnalysisResult> getResult() {
        return result;
    }

    public ExitCode getExitCode() {
        return exitCode;
    }
}
