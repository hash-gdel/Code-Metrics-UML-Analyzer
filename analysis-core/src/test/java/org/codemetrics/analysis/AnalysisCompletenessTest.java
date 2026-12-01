package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ProjectModel;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AnalysisCompletenessTest {

    @TempDir
    Path projectDir;

    @Test
    void doesNotReportIncompleteArchitectureForValidProject()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Student {
                    private int grade;

                    int getGrade() {
                        return grade;
                    }
                }
                """
        );

        assertFalse(hasDiagnostic(
                result,
                "INCOMPLETE_ARCHITECTURE_CHECK"
        ));

        assertFalse(hasDiagnostic(
                result,
                "INCOMPLETE_METRIC"
        ));
    }

    @Test
    void acceptsResolvedExternalDependencies()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                import java.util.List;

                class Student {
                    private List<String> subjects;
                }
                """
        );

        assertFalse(hasDiagnostic(
                result,
                "INCOMPLETE_ARCHITECTURE_CHECK"
        ));

        assertFalse(hasDiagnostic(
                result,
                "UNRESOLVED_TYPE"
        ));

        assertEquals(
                2,
                result.getDependencies().size()
        );
    }

    @Test
    void reportsIncompleteArchitectureForUnresolvedType()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Student {
                    private MissingPerson person;
                }
                """
        );

        assertTrue(hasDiagnostic(
                result,
                "INCOMPLETE_ARCHITECTURE_CHECK"
        ));

        AnalysisDiagnostic diagnostic =
                result.getDiagnostics().stream()
                        .filter(d -> d.getCode()
                                .equals("UNRESOLVED_TYPE"))
                        .findFirst()
                        .orElseThrow();

        assertEquals(
                Optional.of("school.Student"),
                diagnostic.getAffectedElementId()
        );

        assertTrue(diagnostic.getLocation().isPresent());

        assertTrue(result.getDependencies().isEmpty());
    }

    @Test
    void reportsIncompleteArchitectureForInvalidSyntax()
            throws IOException {

        ProjectModel result = analyze(
                """
                class Student {
                    int grade = ;
                }
                """
        );

        assertTrue(hasDiagnostic(
                result,
                "PARSE_ERROR"
        ));

        assertTrue(hasDiagnostic(
                result,
                "INCOMPLETE_ARCHITECTURE_CHECK"
        ));
    }

    @Test
    void reportsIncompleteArchitectureForMissingProject() {

        Path missingPath =
                projectDir.resolve("missing-project");

        ProjectModel result =
                new JavaProjectAnalyzer().analyze(
                        missingPath,
                        List.of()
                );

        assertTrue(hasDiagnostic(
                result,
                "SOURCE_DISCOVERY_FAILED"
        ));

        assertTrue(hasDiagnostic(
                result,
                "INCOMPLETE_ARCHITECTURE_CHECK"
        ));
    }

    @Test
    void preservesEvidenceForUnresolvedMember()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Student {
                    void study() {
                        missingMethod();
                    }
                }
                """
        );

        AnalysisDiagnostic diagnostic =
                result.getDiagnostics().stream()
                        .filter(d -> d.getCode()
                                .equals("UNRESOLVED_MEMBER"))
                        .findFirst()
                        .orElseThrow();

        assertEquals(
                Optional.of("school.Student#study()"),
                diagnostic.getAffectedElementId()
        );

        assertTrue(diagnostic.getLocation().isPresent());
    }

    private ProjectModel analyze(String source)
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                source
        );

        return new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());
    }

    private boolean hasDiagnostic(
            ProjectModel project,
            String code
    ) {
        return project.getDiagnostics().stream()
                .anyMatch(d -> d.getCode().equals(code));
    }
}