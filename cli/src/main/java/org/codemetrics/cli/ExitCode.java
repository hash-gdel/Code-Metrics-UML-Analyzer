package org.codemetrics.cli;

import java.util.Objects;

public enum ExitCode {
    SUCCESS(0),
    ARCHITECTURE_VIOLATION(1),
    QUALITY_LIMIT_EXCEEDED(2),
    INVALID_CONFIGURATION(3),
    INCOMPLETE_ANALYSIS(4),
    INTERNAL_ERROR(5);

    private final int code;

    ExitCode(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public static ExitCode resolve(ExitCode... outcomes) {
        Objects.requireNonNull(outcomes, "Outcomes cannot be null");

        if (outcomes.length == 0) {
            throw new IllegalArgumentException("At least one outcome is required");
        }

        for (ExitCode outcome : outcomes) {
            Objects.requireNonNull(outcome, "Outcome cannot be null");
        }

        ExitCode[] priority = {
                INTERNAL_ERROR,
                INVALID_CONFIGURATION,
                INCOMPLETE_ANALYSIS,
                ARCHITECTURE_VIOLATION,
                QUALITY_LIMIT_EXCEEDED,
                SUCCESS
        };

        for (ExitCode candidate : priority) {
            for (ExitCode outcome : outcomes) {
                if (candidate == outcome) {
                    return candidate;
                }
            }
        }

        throw new IllegalStateException("Unable to resolve exit code");
    }
}
