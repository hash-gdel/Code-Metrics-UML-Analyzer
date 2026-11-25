package org.codemetrics.cli;

import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class CliResultTest {
    @Test
    void rejectsNullResult() {
        assertThrows(NullPointerException.class,
                () -> new CliResult(null, ExitCode.INCOMPLETE_ANALYSIS));
    }
    @Test
    void rejectsNullExitCode() {
        assertThrows(NullPointerException.class,
                () -> new CliResult(Optional.empty(), null));
    }
    @Test
    void rejectsSuccessWithoutAnalysisResult() {
        assertThrows(IllegalArgumentException.class,
                () -> new CliResult(Optional.empty(), ExitCode.SUCCESS));
    }
    @Test
    void acceptsIncompleteAnalysisWithoutResult() {
        CliResult result = new CliResult(
                Optional.empty(), ExitCode.INCOMPLETE_ANALYSIS);
        assertTrue(result.getResult().isEmpty());
        assertEquals(ExitCode.INCOMPLETE_ANALYSIS, result.getExitCode());
    }
}
