package org.codemetrics.model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class QualityReportTest {

    @Test
    void skippedChecksCannotBeModified() {

        QualityReport report = new QualityReport(
                List.of(),
                List.of(),
                List.of(),
                List.of("LONG_METHOD")
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> report.getSkippedChecks()
                        .add("LONG_PARAMETER_LIST")
        );
    }

    @Test
    void skippedChecksAreDefensivelyCopied() {

        List<String> skippedChecks = new ArrayList<>();
        skippedChecks.add("LONG_METHOD");

        QualityReport report = new QualityReport(
                List.of(),
                List.of(),
                List.of(),
                skippedChecks
        );

        skippedChecks.clear();

        assertEquals(
                List.of("LONG_METHOD"),
                report.getSkippedChecks()
        );
    }
}