package org.codemetrics.cli;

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
        return SUCCESS;
    }
}
