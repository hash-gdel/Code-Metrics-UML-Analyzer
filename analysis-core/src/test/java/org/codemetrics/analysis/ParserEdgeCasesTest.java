package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.MemberKind;
import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.TypeKind;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ParserEdgeCasesTest {

    @TempDir
    Path projectDir;

    @Test
    void extractsLocalAndAnonymousClasses() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                public class Student {
                    public void study() {
                        class Notes {
                        }

                        Runnable task = new Runnable() {
                            public void run() {
                            }
                        };
                    }
                }
                """
        );

        JavaProjectAnalyzer analyzer = new JavaProjectAnalyzer();

        ProjectModel result = analyzer.analyze(
                projectDir, List.of()
        );

        assertEquals(3, result.getClasses().size());

        assertTrue(result.getClasses().stream()
                .anyMatch(c -> c.getQualifiedName()
                        .startsWith(
                                "school.Student#study().$local.Notes@"
                        )));

        ClassInfo anonymous = result.getClasses().stream()
                .filter(c -> c.getQualifiedName()
                        .startsWith(
                                "school.Student#study().$anonymous@"
                        ))
                .findFirst()
                .orElseThrow();

        assertEquals(TypeKind.CLASS, anonymous.getKind());
        assertEquals(1, anonymous.getMethods().size());
        assertEquals(
                "run",
                anonymous.getMethods().get(0).getName()
        );

        List<String> firstIds = result.getClasses().stream()
                .map(ClassInfo::getQualifiedName)
                .toList();

        List<String> secondIds = analyzer
                .analyze(projectDir, List.of())
                .getClasses().stream()
                .map(ClassInfo::getQualifiedName)
                .toList();

        assertEquals(firstIds, secondIds);
    }

    @Test
    void extractsClassesInsideInitializers() throws IOException {
        Files.writeString(
                projectDir.resolve("Example.java"),
                """
                class Example {
                    Object value = new Object() {
                    };

                    static {
                        class StaticLocal {
                        }
                    }

                    {
                        class InstanceLocal {
                        }
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(4, result.getClasses().size());

        List<String> names = result.getClasses().stream()
                .map(ClassInfo::getQualifiedName)
                .toList();

        assertTrue(names.stream()
                .anyMatch(name -> name.startsWith(
                        "Example#value.$anonymous@"
                )));

        assertTrue(names.stream()
                .anyMatch(name -> name.startsWith(
                        "Example#<clinit>:0.$local.StaticLocal@"
                )));

        assertTrue(names.stream()
                .anyMatch(name -> name.startsWith(
                        "Example#<instance-init>:0.$local.InstanceLocal@"
                )));
    }

    @Test
    void extractsRecordsAndAnnotations() throws IOException {
        Files.writeString(
                projectDir.resolve("Pair.java"),
                """
                package school;

                record Pair(int left, int right) {
                    Pair {
                    }
                }

                @interface Important {
                    int priority();
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo pair = result.getClasses().stream()
                .filter(c -> c.getQualifiedName()
                        .equals("school.Pair"))
                .findFirst()
                .orElseThrow();

        assertEquals(TypeKind.RECORD, pair.getKind());
        assertEquals(2, pair.getFields().size());

        MethodInfo constructor = pair.getMethods().stream()
                .filter(m -> m.getKind() == MemberKind.CONSTRUCTOR)
                .findFirst()
                .orElseThrow();

        assertEquals(
                "school.Pair#<init>(int,int)",
                constructor.getId()
        );

        ClassInfo important = result.getClasses().stream()
                .filter(c -> c.getQualifiedName()
                        .equals("school.Important"))
                .findFirst()
                .orElseThrow();

        assertEquals(TypeKind.ANNOTATION, important.getKind());
        assertEquals(1, important.getMethods().size());
        assertEquals(
                "priority",
                important.getMethods().get(0).getName()
        );
    }

    @Test
    void extractsEnumConstantsAndClassBodies() throws IOException {
        Files.writeString(
                projectDir.resolve("Grade.java"),
                """
                enum Grade {
                    PASS,
                    FAIL {
                        void explain() {
                        }
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(2, result.getClasses().size());

        ClassInfo grade = result.getClasses().stream()
                .filter(c -> c.getQualifiedName().equals("Grade"))
                .findFirst()
                .orElseThrow();

        assertEquals(TypeKind.ENUM, grade.getKind());
        assertEquals(2, grade.getFields().size());
        assertEquals("PASS", grade.getFields().get(0).getName());
        assertEquals("FAIL", grade.getFields().get(1).getName());

        ClassInfo anonymous = result.getClasses().stream()
                .filter(c -> c.getQualifiedName()
                        .startsWith("Grade#FAIL.$anonymous@"))
                .findFirst()
                .orElseThrow();

        assertEquals(TypeKind.CLASS, anonymous.getKind());
        assertEquals(
                "explain",
                anonymous.getMethods().get(0).getName()
        );
    }

    @Test
    void distinguishesAmbiguousMemberIdentifiers() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                class Student {
                    void study(int hours) {
                    }

                    void study(int time) {
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo student = result.getClasses().get(0);

        List<String> ids = student.getMethods().stream()
                .map(MethodInfo::getId)
                .toList();

        assertEquals(2, ids.size());
        assertEquals(2L, ids.stream().distinct().count());
        assertTrue(ids.contains("Student#study(int)"));

        assertTrue(ids.stream()
                .anyMatch(id -> id.startsWith(
                        "Student#study(int)@"
                )));

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(d -> d.getCode()
                        .equals("UNSUPPORTED_CONSTRUCT")));
    }

    @Test
    void reportsInvalidProjectPaths() throws IOException {
        Path file = projectDir.resolve("Student.java");
        Files.writeString(file, "class Student {}");

        JavaProjectAnalyzer analyzer = new JavaProjectAnalyzer();

        for (Path invalidPath : List.of(
                file,
                projectDir.resolve("missing")
        )) {
            ProjectModel result = analyzer.analyze(
                    invalidPath, List.of()
            );

            assertTrue(result.getClasses().isEmpty());

            assertTrue(result.getDiagnostics().stream()
                    .anyMatch(d -> d.getCode()
                            .equals("SOURCE_DISCOVERY_FAILED")
                            && d.getSeverity()
                            == DiagnosticSeverity.ERROR));
        }
    }

    @Test
    void preservesValidClassesWhenAnotherFileIsInvalid()
            throws IOException {
        Files.writeString(
                projectDir.resolve("Valid.java"),
                "class Valid {}"
        );

        Files.writeString(
                projectDir.resolve("Broken.java"),
                "class Broken { int value = ; }"
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertTrue(result.getClasses().stream()
                .anyMatch(c -> c.getQualifiedName().equals("Valid")));

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(d -> d.getCode().equals("PARSE_ERROR")));
    }

    @Test
    void doesNotReportPendingAnalysisForValidProject() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                "class Student {}"
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertFalse(result.getDiagnostics().stream()
                .anyMatch(d -> d.getCode()
                        .equals("DECLARATION_EXTRACTION_PENDING")));

        assertFalse(result.getDiagnostics().stream()
                .anyMatch(d -> d.getCode()
                        .equals("INCOMPLETE_METRIC")));

        assertFalse(result.getDiagnostics().stream()
                .anyMatch(d -> d.getCode()
                        .equals("INCOMPLETE_ARCHITECTURE_CHECK")));
    }
}