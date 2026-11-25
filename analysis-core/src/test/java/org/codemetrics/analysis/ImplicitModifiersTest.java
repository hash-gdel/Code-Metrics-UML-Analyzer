package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.Modifier;
import org.codemetrics.model.ProjectModel;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ImplicitModifiersTest {

    @TempDir
    Path projectDir;

    @Test
    void extractsImplicitInterfaceFieldModifiers()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Learner.java"),
                """
                interface Learner {
                    int MAX = 20;
                    public static final int MIN = 0;
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo learner = result.getClasses().get(0);

        Set<Modifier> expected = Set.of(
                Modifier.PUBLIC,
                Modifier.STATIC,
                Modifier.FINAL
        );

        assertEquals(2, learner.getFields().size());

        assertEquals(
                expected,
                learner.getFields().get(0).getModifiers()
        );

        assertEquals(
                expected,
                learner.getFields().get(1).getModifiers()
        );
    }

    @Test
    void extractsImplicitAbstractInterfaceMethodModifiers()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Learner.java"),
                """
                interface Learner {
                    void study();
                    public abstract void revise();
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo learner = result.getClasses().get(0);

        Set<Modifier> expected = Set.of(
                Modifier.PUBLIC,
                Modifier.ABSTRACT
        );

        assertEquals(
                expected,
                findMethod(learner, "study").getModifiers()
        );

        assertEquals(
                expected,
                findMethod(learner, "revise").getModifiers()
        );
    }

    @Test
    void handlesDefaultStaticAndPrivateInterfaceMethods()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Learner.java"),
                """
                interface Learner {
                    default void study() {
                    }

                    static void create() {
                    }

                    private void prepare() {
                    }

                    private static void reset() {
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo learner = result.getClasses().get(0);

        assertEquals(
                Set.of(Modifier.PUBLIC, Modifier.DEFAULT),
                findMethod(learner, "study").getModifiers()
        );

        assertEquals(
                Set.of(Modifier.PUBLIC, Modifier.STATIC),
                findMethod(learner, "create").getModifiers()
        );

        assertEquals(
                Set.of(Modifier.PRIVATE),
                findMethod(learner, "prepare").getModifiers()
        );

        assertEquals(
                Set.of(Modifier.PRIVATE, Modifier.STATIC),
                findMethod(learner, "reset").getModifiers()
        );
    }

    @Test
    void extractsImplicitAnnotationModifiers()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Important.java"),
                """
                @interface Important {
                    int priority() default 1;
                    int MAX = 10;
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo annotation = result.getClasses().get(0);

        assertTrue(
                annotation.getModifiers()
                        .contains(Modifier.ABSTRACT)
        );

        assertEquals(
                Set.of(Modifier.PUBLIC, Modifier.ABSTRACT),
                findMethod(annotation, "priority").getModifiers()
        );

        assertEquals(
                Set.of(
                        Modifier.PUBLIC,
                        Modifier.STATIC,
                        Modifier.FINAL
                ),
                annotation.getFields().get(0).getModifiers()
        );
    }

    @Test
    void extractsImplicitInterfaceAndMemberClassModifiers()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Learner.java"),
                """
                interface Learner {
                    class Notes {
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo learner = result.getClasses().stream()
                .filter(c -> c.getQualifiedName()
                        .equals("Learner"))
                .findFirst()
                .orElseThrow();

        ClassInfo notes = result.getClasses().stream()
                .filter(c -> c.getQualifiedName()
                        .equals("Learner.Notes"))
                .findFirst()
                .orElseThrow();

        assertTrue(
                learner.getModifiers()
                        .contains(Modifier.ABSTRACT)
        );

        assertEquals(
                Set.of(Modifier.PUBLIC, Modifier.STATIC),
                notes.getModifiers()
        );
    }

    @Test
    void preservesOrdinaryClassMemberModifiers()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                class Student {
                    int grade;

                    void study() {
                    }

                    private void prepare() {
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo student = result.getClasses().get(0);

        assertTrue(student.getModifiers().isEmpty());

        assertTrue(
                student.getFields().get(0)
                        .getModifiers().isEmpty()
        );

        assertTrue(
                findMethod(student, "study")
                        .getModifiers().isEmpty()
        );

        assertEquals(
                Set.of(Modifier.PRIVATE),
                findMethod(student, "prepare").getModifiers()
        );
    }

    private MethodInfo findMethod(
            ClassInfo classInfo,
            String name
    ) {
        return classInfo.getMethods().stream()
                .filter(method -> method.getName().equals(name))
                .findFirst()
                .orElseThrow();
    }
}