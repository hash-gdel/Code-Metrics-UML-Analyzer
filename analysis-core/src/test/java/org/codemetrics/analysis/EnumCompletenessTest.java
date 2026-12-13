package org.codemetrics.analysis;

import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MemberReferenceKind;
import org.codemetrics.model.TypeReferenceKind;
import org.codemetrics.model.ProjectModel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EnumCompletenessTest {

    @TempDir
    Path projectDir;

    @Test
    void analyzesValidEnumWithoutMissingPositions()
            throws IOException {

        Files.writeString(projectDir.resolve("Example.java"), """
                class Example {
                    enum State {
                        READY,
                        RUNNING,
                        FINISHED
                    }

                    State current() {
                        return State.READY;
                    }
                }
                """);

        ProjectModel project = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertTrue(project.getDiagnostics().stream()
                .noneMatch(diagnostic ->
                        diagnostic.getCode()
                                .equals("MISSING_SOURCE_POSITION")));

        assertTrue(project.getDiagnostics().stream()
                .noneMatch(diagnostic ->
                        diagnostic.getCode()
                                .equals("INCOMPLETE_ARCHITECTURE_CHECK")));

        var complexity = new JavaMetricsEngine()
                .calculate(project)
                .getValues()
                .stream()
                .filter(metric -> metric.getKind() == MetricKind.CC)
                .filter(metric ->
                        metric.getElementId().equals("Example"))
                .findFirst()
                .orElseThrow();

        assertTrue(complexity.isComplete());
        assertEquals(1, complexity.getValue().orElseThrow());
    }

    @Test
    void preservesEnumConstructorReferences()
            throws IOException {

        Files.writeString(projectDir.resolve("State.java"), """
                enum State {
                    READY,
                    RUNNING;

                    private State() {}
                }
                """);

        ProjectModel project = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        var references = project.getMemberReferences().stream()
                .filter(reference -> reference.getKind()
                        == MemberReferenceKind.METHOD_CALL)
                .filter(reference -> reference.getTargetMemberId()
                        .filter("State#<init>()"::equals).isPresent())
                .toList();

        assertEquals(2, references.size());

        assertTrue(project.getDiagnostics().stream()
                .noneMatch(diagnostic ->
                        diagnostic.getCode()
                                .equals("MISSING_SOURCE_POSITION")));
    }

    @Test
    void preservesExplicitFieldTypesInsideEnums()
            throws IOException {

        Files.writeString(projectDir.resolve("State.java"), """
                enum State {
                    READY;

                    private String label = new String();
                }
                """);

        ProjectModel project = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertTrue(project.getTypeReferences().stream()
                .anyMatch(reference ->
                        reference.getKind()
                                == TypeReferenceKind.FIELD_TYPE
                        && reference.getResolvedTargetName()
                                .filter("java.lang.String"::equals)
                                .isPresent()));
    }

}
