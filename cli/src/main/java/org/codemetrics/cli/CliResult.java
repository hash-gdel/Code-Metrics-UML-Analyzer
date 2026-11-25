package org.codemetrics.cli;

import org.codemetrics.model.AnalysisResult;
import java.util.Optional;
import java.util.Objects;

public final class CliResult {
    private final Optional<AnalysisResult> result;
    private final ExitCode exitCode;

    public CliResult(Optional<AnalysisResult> result, ExitCode exitCode) {
        this.result = Objects.requireNonNull(result, "Result cannot be null");
        this.exitCode = Objects.requireNonNull(exitCode, "Exit code cannot be null");
        if (exitCode == ExitCode.SUCCESS && result.isEmpty()) {
            throw new IllegalArgumentException("Successful analysis requires a result");
        }
    }

    public Optional<AnalysisResult> getResult() {
        return result;
    }

    public ExitCode getExitCode() {
        return exitCode;
    }
}
