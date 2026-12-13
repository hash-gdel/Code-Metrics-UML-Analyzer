package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.MemberReference;
import org.codemetrics.model.MemberReferenceKind;
import org.codemetrics.model.MemberReferenceOrigin;
import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.ProjectModel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class Lcom4CalculatorTest {

    @TempDir
    Path projectDir;

    @Test
    void returnsZeroWithoutEligibleMethods() throws IOException {
        assertLcom4("""
                class Example {}
                """, 0);
    }

    @Test
    void returnsOneForSingleMethod() throws IOException {
        assertLcom4("""
                class Example {
                    void work() {}
                }
                """, 1);
    }

    @Test
    void countsDisconnectedMethods() throws IOException {
        assertLcom4("""
                class Example {
                    void first() {}
                    void second() {}
                }
                """, 2);
    }

    @Test
    void connectsMethodsSharingInstanceField() throws IOException {
        assertLcom4("""
                class Example {
                    private int value;

                    int getValue() {
                        return value;
                    }

                    void increment() {
                        value++;
                    }
                }
                """, 1);
    }

    @Test
    void connectsMethodsThroughCalls() throws IOException {
        assertLcom4("""
                class Example {
                    void first() {
                        second();
                    }

                    void second() {}
                }
                """, 1);
    }


    @Test
    void doesNotConnectMethodsThroughMethodReferences()
            throws IOException {

        assertLcom4("""
                class Example {
                    void first() {}

                    Runnable second() {
                        return this::first;
                    }
                }
                """, 2);
    }

    @Test
    void handlesTransitiveMethodCalls() throws IOException {
        assertLcom4("""
                class Example {
                    void first() {
                        second();
                    }

                    void second() {
                        third();
                    }

                    void third() {}
                }
                """, 1);
    }

    @Test
    void countsIndependentMethodSeparately() throws IOException {
        assertLcom4("""
                class Example {
                    void first() {
                        second();
                    }

                    void second() {}

                    void independent() {}
                }
                """, 2);
    }

    @Test
    void ignoresCallsToExternalMethods() throws IOException {
        assertLcom4("""
                class Example {
                    void first() {
                        Math.abs(-1);
                    }

                    void second() {
                        Math.abs(-2);
                    }
                }
                """, 2);
    }

    @Test
    void excludesConstructors() throws IOException {
        assertLcom4("""
                class Example {
                    Example() {}
                }
                """, 0);
    }

    @Test
    void excludesStaticMethods() throws IOException {
        assertLcom4("""
                class Example {
                    static void first() {}
                    static void second() {}
                }
                """, 0);
    }

    @Test
    void excludesAbstractAndNativeMethods() throws IOException {
        assertLcom4("""
                abstract class Example {
                    abstract void first();
                    native void second();
                    void third() {}
                }
                """, 1);
    }

    @Test
    void ignoresSharedStaticFields() throws IOException {
        assertLcom4("""
                class Example {
                    static int value;

                    void first() {
                        value++;
                    }

                    void second() {
                        value--;
                    }
                }
                """, 2);
    }

    @Test
    void ignoresSharedInheritedFields() throws IOException {
        assertLcom4("""
                class Parent {
                    protected int value;
                }

                class Example extends Parent {
                    void first() {
                        value++;
                    }

                    void second() {
                        value--;
                    }
                }
                """, 2);
    }

    @Test
    void doesNotConnectMethodsThroughConstructor() throws IOException {
        assertLcom4("""
                class Example {
                    Example() {
                        first();
                        second();
                    }

                    void first() {}
                    void second() {}
                }
                """, 2);
    }

    @Test
    void doesNotConnectMethodsThroughStaticMethod() throws IOException {
        assertLcom4("""
                class Example {
                    static void helper() {}

                    void first() {
                        helper();
                    }

                    void second() {
                        helper();
                    }
                }
                """, 2);
    }

    @Test
    void distinguishesOverloadedMethods() throws IOException {
        assertLcom4("""
                class Example {
                    void work(int value) {}
                    void work(String value) {}

                    void execute() {
                        work(10);
                    }
                }
                """, 2);
    }

    @Test
    void excludesInitializerBlocks() throws IOException {
        assertLcom4("""
                class Example {
                    int value = 1;

                    {
                        value++;
                    }

                    static {}

                    Example() {}
                }
                """, 0);
    }

    @Test
    void handlesRecursiveMethods() throws IOException {
        assertLcom4("""
                class Example {
                    void work() {
                        work();
                    }
                }
                """, 1);
    }

    @Test
    void includesDefaultInterfaceMethods() throws IOException {
        assertLcom4("""
                interface Example {
                    void first();

                    default void second() {}
                }
                """, 1);
    }

    @Test
    void marksUnresolvedMethodCallIncomplete() throws IOException {
        assertIncomplete("""
                class Example {
                    void first() {
                        missingMethod();
                    }

                    void second() {}
                }
                """, 2);
    }

    @Test
    void marksUnresolvedFieldAccessIncomplete() throws IOException {
        assertIncomplete("""
                class Example {
                    int first() {
                        return this.missingField;
                    }

                    void second() {}
                }
                """, 2);
    }

    @Test
    void preservesKnownConnectionsWhenIncomplete() throws IOException {
        assertIncomplete("""
                class Example {
                    void first() {
                        second();
                        missingMethod();
                    }

                    void second() {}

                    void third() {}
                }
                """, 2);
    }

    @Test
    void ignoresUnresolvedReferencesFromStaticMethods()
            throws IOException {
        assertLcom4("""
                class Example {
                    static void helper() {
                        missingMethod();
                    }

                    void first() {}
                    void second() {}
                }
                """, 2);
    }

    @Test
    void ignoresUnresolvedReferencesFromConstructors()
            throws IOException {
        assertLcom4("""
                class Example {
                    Example() {
                        missingMethod();
                    }

                    void first() {}
                    void second() {}
                }
                """, 2);
    }

    @Test
    void combinesFieldAccessAndMethodCalls() throws IOException {
        assertLcom4("""
                class Example {
                    int value;

                    void first() {
                        value++;
                    }

                    void second() {
                        value--;
                        third();
                    }

                    void third() {}

                    void independent() {}
                }
                """, 2);
    }

    @Test
    void ignoresConnectionsThroughInitializers()
            throws IOException {
        assertLcom4("""
                class Example {
                    {
                        first();
                        second();
                    }

                    void first() {}
                    void second() {}
                }
                """, 2);
    }

    @Test
    void ignoresPartiallyResolvedExternalReference()
            throws IOException {

        MetricValue metric = calculateWithPartialReference(
                "External"
        );

        assertTrue(metric.isComplete());
        assertEquals(2, metric.getValue().orElseThrow());
    }

    @Test
    void marksPartiallyResolvedLocalReferenceIncomplete()
            throws IOException {

        MetricValue metric = calculateWithPartialReference(
                "Example"
        );

        assertFalse(metric.isComplete());
        assertEquals(2, metric.getValue().orElseThrow());
    }

    @Test
    void ignoresUnresolvedMethodReferences()
            throws IOException {

        Files.writeString(projectDir.resolve("Example.java"), """
                class Example {
                    void first() {}
                    void second() {}
                }
                """);

        ProjectModel project = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo classInfo = project.getClasses().get(0);

        MemberReference reference = new MemberReference(
                "Example",
                "Example#first()",
                MemberReferenceOrigin.METHOD,
                Optional.empty(),
                Optional.empty(),
                MemberReferenceKind.METHOD_REFERENCE,
                classInfo.getLocation()
        );

        MetricValue metric = Lcom4Calculator.calculate(
                classInfo, List.of(reference));

        assertTrue(metric.isComplete());
        assertEquals(2, metric.getValue().orElseThrow());
    }

    private MetricValue calculateWithPartialReference(String owner)
            throws IOException {

        Files.writeString(
                projectDir.resolve("Example.java"),
                """
                class Example {
                    void first() {}
                    void second() {}
                }
                """
        );

        ProjectModel project = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo classInfo = project.getClasses().stream()
                .filter(c -> c.getQualifiedName().equals("Example"))
                .findFirst()
                .orElseThrow();

        MemberReference reference = new MemberReference(
                "Example",
                "Example#first()",
                MemberReferenceOrigin.METHOD,
                Optional.empty(),
                Optional.of(owner),
                MemberReferenceKind.METHOD_CALL,
                classInfo.getLocation()
        );

        return Lcom4Calculator.calculate(
                classInfo,
                List.of(reference)
        );
    }

    private void assertIncomplete(String source, int expected)
            throws IOException {

        MetricValue metric = calculateLcom4(source);

        assertEquals(MetricKind.LCOM4, metric.getKind());
        assertFalse(metric.isComplete());
        assertEquals(expected, metric.getValue().orElseThrow());
    }

    private void assertLcom4(String source, int expected)
            throws IOException {

        MetricValue metric = calculateLcom4(source);

        assertEquals(MetricKind.LCOM4, metric.getKind());
        assertEquals("Example", metric.getElementId());
        assertTrue(metric.isComplete());
        assertEquals(expected, metric.getValue().orElseThrow());
    }

    private MetricValue calculateLcom4(String source)
            throws IOException {

        Files.writeString(
                projectDir.resolve("Example.java"),
                source
        );

        ProjectModel project = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo classInfo = project.getClasses().stream()
                .filter(c -> c.getQualifiedName().equals("Example"))
                .findFirst()
                .orElseThrow();

        return Lcom4Calculator.calculate(
                classInfo,
                project.getMemberReferences()
        );
    }
}
