package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.OptionalInt;

import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.MemberKind;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DecisionPointIntegrationTest {

    @TempDir
    Path projectDir;

    @Test
    void extractsStraightLineComplexity() throws IOException {
        ProjectModel project = analyze("""
                class Example {
                    void run() {
                        int x = 1;
                        x++;
                    }
                }
                """);

        MethodInfo method = findMethod(project, "run");

        assertEquals(0, method.getDecisionPointCount());

        assertEquals(
                OptionalInt.of(1),
                CyclomaticComplexityCalculator.calculate(method)
        );
    }

    @Test
    void extractsComplexMethodDecisionPoints() throws IOException {
        ProjectModel project = analyze("""
                class Example {
                    void run(int n) {
                        if (n > 0 && n < 10) {
                            while (n > 0) {
                                n--;
                            }
                        }
                    }
                }
                """);

        MethodInfo method = findMethod(project, "run");

        assertEquals(3, method.getDecisionPointCount());

        assertEquals(
                OptionalInt.of(4),
                CyclomaticComplexityCalculator.calculate(method)
        );
    }

    @Test
    void preservesDecisionPointsAfterIdentifierNormalization()
            throws IOException {

        ProjectModel project = analyze("""
                import java.util.List;

                class Example {
                    void run(List<String> values) {
                        if (values.isEmpty()) {
                            return;
                        }
                    }
                }
                """);

        MethodInfo method = findMethod(project, "run");

        assertEquals(
                "Example#run(java.util.List)",
                method.getId()
        );

        assertEquals(1, method.getDecisionPointCount());

        assertEquals(
                OptionalInt.of(2),
                CyclomaticComplexityCalculator.calculate(method)
        );
    }

    @Test
    void extractsConstructorDecisionPoints() throws IOException {
        ProjectModel project = analyze("""
                class Example {
                    Example(int n) {
                        if (n > 0) {
                            n++;
                        }
                    }
                }
                """);

        MethodInfo constructor = project.getClasses().get(0)
                .getMethods().stream()
                .filter(method ->
                        method.getKind() == MemberKind.CONSTRUCTOR
                )
                .findFirst()
                .orElseThrow();

        assertEquals(1, constructor.getDecisionPointCount());

        assertEquals(
                OptionalInt.of(2),
                CyclomaticComplexityCalculator.calculate(constructor)
        );
    }

    @Test
    void separatesNestedMethodComplexity() throws IOException {
        ProjectModel project = analyze("""
                class Example {
                    void outer(int n) {
                        if (n > 0) {
                            n++;
                        }

                        class Inner {
                            void inner(int x) {
                                if (x > 0) {
                                    x++;
                                }

                                while (x > 0) {
                                    x--;
                                }
                            }
                        }
                    }
                }
                """);

        MethodInfo outer = findMethod(project, "outer");
        MethodInfo inner = findMethod(project, "inner");

        assertEquals(1, outer.getDecisionPointCount());
        assertEquals(2, inner.getDecisionPointCount());

        assertEquals(
                OptionalInt.of(2),
                CyclomaticComplexityCalculator.calculate(outer)
        );

        assertEquals(
                OptionalInt.of(3),
                CyclomaticComplexityCalculator.calculate(inner)
        );
    }

    @Test
    void excludesMethodsWithoutExecutableBodies()
            throws IOException {

        ProjectModel project = analyze("""
                abstract class Example {
                    abstract void study();

                    native void execute();

                    void run() {}
                }
                """);

        assertEquals(
                OptionalInt.empty(),
                CyclomaticComplexityCalculator.calculate(
                        findMethod(project, "study")
                )
        );

        assertEquals(
                OptionalInt.empty(),
                CyclomaticComplexityCalculator.calculate(
                        findMethod(project, "execute")
                )
        );

        assertEquals(
                OptionalInt.of(1),
                CyclomaticComplexityCalculator.calculate(
                        findMethod(project, "run")
                )
        );
    }

    @Test
    void handlesInterfaceMethodComplexity() throws IOException {
        ProjectModel project = analyze("""
                interface Example {
                    void study();

                    default int calculate(int n) {
                        return n > 0 ? 1 : 0;
                    }
                }
                """);

        assertEquals(
                OptionalInt.empty(),
                CyclomaticComplexityCalculator.calculate(
                        findMethod(project, "study")
                )
        );

        assertEquals(
                OptionalInt.of(2),
                CyclomaticComplexityCalculator.calculate(
                        findMethod(project, "calculate")
                )
        );
    }

    private ProjectModel analyze(String source)
            throws IOException {

        Files.writeString(
                projectDir.resolve("Example.java"),
                source
        );

        return new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());
    }

    private MethodInfo findMethod(
            ProjectModel project,
            String name
    ) {
        return project.getClasses().stream()
                .flatMap(classInfo ->
                        classInfo.getMethods().stream()
                )
                .filter(method -> method.getName().equals(name))
                .findFirst()
                .orElseThrow();
    }
}