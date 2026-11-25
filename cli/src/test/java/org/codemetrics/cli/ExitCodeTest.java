package org.codemetrics.cli;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ExitCodeTest {
    @Test
    void verifiesExitCodeValues() {
        assertEquals(0, ExitCode.SUCCESS.getCode());
        assertEquals(1, ExitCode.ARCHITECTURE_VIOLATION.getCode());
        assertEquals(2, ExitCode.QUALITY_LIMIT_EXCEEDED.getCode());
        assertEquals(3, ExitCode.INVALID_CONFIGURATION.getCode());
        assertEquals(4, ExitCode.INCOMPLETE_ANALYSIS.getCode());
        assertEquals(5, ExitCode.INTERNAL_ERROR.getCode());
    }
    @Test
    void architectureHasPriorityOverQuality() {
        assertEquals(ExitCode.ARCHITECTURE_VIOLATION,
                ExitCode.resolve(ExitCode.QUALITY_LIMIT_EXCEEDED,
                        ExitCode.ARCHITECTURE_VIOLATION));
    }
    @Test
    void incompleteAnalysisHasPriorityOverArchitecture() {
        assertEquals(ExitCode.INCOMPLETE_ANALYSIS,
                ExitCode.resolve(ExitCode.ARCHITECTURE_VIOLATION,
                        ExitCode.INCOMPLETE_ANALYSIS));
    }
    @Test
    void configurationHasPriorityOverIncompleteAnalysis() {
        assertEquals(ExitCode.INVALID_CONFIGURATION,
                ExitCode.resolve(ExitCode.INCOMPLETE_ANALYSIS,
                        ExitCode.INVALID_CONFIGURATION));
    }
    @Test
    void internalErrorHasHighestPriority() {
        assertEquals(ExitCode.INTERNAL_ERROR,
                ExitCode.resolve(ExitCode.INVALID_CONFIGURATION,
                        ExitCode.INTERNAL_ERROR));
    }
    @Test
    void qualityViolationHasPriorityOverSuccess() {
        assertEquals(ExitCode.QUALITY_LIMIT_EXCEEDED,
                ExitCode.resolve(ExitCode.SUCCESS,
                        ExitCode.QUALITY_LIMIT_EXCEEDED));
    }
    @Test
    void rejectsEmptyOutcomes() {
        assertThrows(IllegalArgumentException.class,
                () -> ExitCode.resolve());
    }
    @Test
    void rejectsNullArray() {
        assertThrows(NullPointerException.class,
                () -> ExitCode.resolve((ExitCode[]) null));
    }
    @Test
    void rejectsNullOutcome() {
        assertThrows(NullPointerException.class,
                () -> ExitCode.resolve(ExitCode.SUCCESS, null));
    }
    @Test
    void rejectsNullOutcomeEvenWithInternalError() {
        assertThrows(NullPointerException.class,
                () -> ExitCode.resolve(ExitCode.INTERNAL_ERROR, null));
    }
    @Test
    void returnsSuccessForSuccessfulOutcome() {
        assertEquals(ExitCode.SUCCESS,
                ExitCode.resolve(ExitCode.SUCCESS));
    }
}
