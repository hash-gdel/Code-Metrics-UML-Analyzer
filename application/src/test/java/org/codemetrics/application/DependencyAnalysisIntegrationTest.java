package org.codemetrics.application;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.codemetrics.analysis.JavaProjectAnalyzer;
import org.codemetrics.model.ArchitectureRule;
import org.codemetrics.model.DependencyEdge;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.QualityFinding;
import org.codemetrics.quality.ArchitectureRuleChecker;
import org.codemetrics.quality.TarjanSCC;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DependencyAnalysisIntegrationTest {

    @TempDir
    Path projectDir;

    @Test
    void detectsCycleFromExtractedDependencies()
            throws IOException {

        writeSource("school/Student.java", """
                package school;

                import people.Person;

                public class Student extends Person {}
                """);

        writeSource("people/Person.java", """
                package people;

                import school.Student;

                public class Person {
                    private Student student;
                }
                """);

        ProjectModel result = analyze();

        TarjanSCC tarjan = new TarjanSCC();

        List<Set<String>> cycles = tarjan.findCycles(
                result.getDependencies()
        );

        assertEquals(
                List.of(Set.of("school", "people")),
                cycles
        );

        assertArchitectureComplete(result);
    }

    @Test
    void detectsForbiddenDependenciesWithEvidence()
            throws IOException {

        writeSource("people/Person.java", """
                package people;

                public class Person {}
                """);

        writeSource("school/Student.java", """
                package school;

                import people.Person;

                public class Student extends Person {
                    private Person friend;
                }
                """);

        ProjectModel result = analyze();

        ArchitectureRuleChecker checker =
                new ArchitectureRuleChecker();

        List<QualityFinding> findings = checker.check(
                List.of(
                        new ArchitectureRule(
                                "school",
                                "people"
                        )
                ),
                result.getDependencies()
        );

        assertEquals(2, findings.size());

        assertTrue(findings.stream()
                .allMatch(finding ->
                        finding.getFindingId().equals(
                                "FORBIDDEN_DEPENDENCY"
                        )
                ));

        assertTrue(findings.stream()
                .allMatch(finding ->
                        finding.getLocation().isPresent()
                ));

        assertTrue(findings.stream()
                .anyMatch(finding ->
                        finding.getMessage().contains("EXTENDS")
                ));

        assertTrue(findings.stream()
                .anyMatch(finding ->
                        finding.getMessage().contains("FIELD_TYPE")
                ));

        assertArchitectureComplete(result);
    }

    @Test
    void doesNotInventDependenciesForUnresolvedTypes()
            throws IOException {

        writeSource("school/Student.java", """
                package school;

                public class Student {
                    private MissingPerson person;
                }
                """);

        ProjectModel result = analyze();

        assertTrue(result.getDependencies().isEmpty());

        TarjanSCC tarjan = new TarjanSCC();

        assertTrue(tarjan.findCycles(
                result.getDependencies()
        ).isEmpty());

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getCode().equals(
                                "UNRESOLVED_TYPE"
                        )
                ));

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getCode().equals(
                                "INCOMPLETE_ARCHITECTURE_CHECK"
                        )
                ));
    }

    @Test
    void preservesDependencyDirection()
            throws IOException {

        writeSource("people/Person.java", """
                package people;

                public class Person {}
                """);

        writeSource("school/Student.java", """
                package school;

                import people.Person;

                public class Student {
                    private Person friend;
                }
                """);

        ProjectModel result = analyze();

        List<DependencyEdge> dependencies =
                result.getDependencies();

        assertEquals(1, dependencies.size());

        assertEquals(
                "school",
                dependencies.get(0).getSourcePackage()
        );

        assertEquals(
                "people",
                dependencies.get(0).getTargetPackage()
        );

        ArchitectureRuleChecker checker =
                new ArchitectureRuleChecker();

        assertTrue(checker.check(
                List.of(
                        new ArchitectureRule(
                                "people",
                                "school"
                        )
                ),
                dependencies
        ).isEmpty());

        assertTrue(new TarjanSCC()
                .findCycles(dependencies)
                .isEmpty());

        assertArchitectureComplete(result);
    }

    private ProjectModel analyze() {
        return new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());
    }

    private void writeSource(
            String relativePath,
            String source
    ) throws IOException {

        Path file = projectDir.resolve(relativePath);

        Files.createDirectories(file.getParent());

        Files.writeString(file, source);
    }

    private void assertArchitectureComplete(
            ProjectModel project
    ) {
        assertFalse(project.getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getCode().equals(
                                "INCOMPLETE_ARCHITECTURE_CHECK"
                        )
                ));
    }
}