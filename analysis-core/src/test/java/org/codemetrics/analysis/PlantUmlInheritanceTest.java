package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.codemetrics.model.ProjectModel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PlantUmlInheritanceTest {

    @TempDir
    Path projectDir;

    @Test
    void exportsClassInheritance()
            throws IOException {

        String result = export("""
                class Person {}

                class Student extends Person {}
                """);

        assertTrue(result.contains("C0 <|-- C1"));
    }

    @Test
    void exportsInterfaceImplementation()
            throws IOException {

        String result = export("""
                interface Service {}

                class StudentService implements Service {}
                """);

        assertTrue(result.contains("C0 <|.. C1"));
    }

    @Test
    void exportsInterfaceInheritance()
            throws IOException {

        String result = export("""
                interface BaseService {}

                interface StudentService extends BaseService {}
                """);

        assertTrue(result.contains("C0 <|-- C1"));
    }

    @Test
    void exportsMultipleImplementedInterfaces()
            throws IOException {

        String result = export("""
                interface Printable {}

                interface RunnableTask {}

                class Student implements Printable, RunnableTask {}
                """);

        assertTrue(result.contains("C0 <|.. C2"));
        assertTrue(result.contains("C1 <|.. C2"));
    }

    @Test
    void exportsGenericSuperclassRelationship()
            throws IOException {

        String result = export("""
                class Base<T> {}

                class Student extends Base<String> {}
                """);

        assertTrue(result.contains("C0 <|-- C1"));
    }

    @Test
    void ignoresUnresolvedSuperclass()
            throws IOException {

        String result = export("""
                class Student extends MissingPerson {}
                """);

        assertFalse(result.contains("<|--"));
        assertFalse(result.contains("<|.."));
    }

    @Test
    void excludesExternalSuperclass()
            throws IOException {

        String result = export("""
                class Student
                        extends java.util.ArrayList<String> {}
                """);

        assertFalse(result.contains("<|--"));
    }

    @Test
    void usesResolvedQualifiedNames()
            throws IOException {

        writeSource(
                "first/Person.java",
                """
                package first;

                public class Person {}
                """
        );

        writeSource(
                "second/Person.java",
                """
                package second;

                public class Person {}
                """
        );

        writeSource(
                "school/Student.java",
                """
                package school;

                import second.Person;

                public class Student extends Person {}
                """
        );

        ProjectModel project =
                new JavaProjectAnalyzer()
                        .analyze(projectDir, List.of());

        String result = new JavaPlantUmlExporter()
                .export(project, null);

        assertTrue(result.contains("C2 <|-- C1"));
        assertFalse(result.contains("C0 <|-- C1"));
    }

    @Test
    void exportsAnonymousSuperclassRelationship()
            throws IOException {

        String result = export("""
                class Base {}

                class Example {
                    Base value = new Base() {};
                }
                """);

        assertTrue(result.contains("C0 <|-- C2"));
        assertFalse(result.contains("C0 <|.. C2"));
    }

    @Test
    void exportsAnonymousInterfaceRelationship()
            throws IOException {

        String result = export("""
                interface Action {
                    void run();
                }

                class Example {
                    Action action = new Action() {
                        public void run() {}
                    };
                }
                """);

        assertTrue(result.contains("C0 <|.. C2"));
        assertFalse(result.contains("C0 <|-- C2"));
    }

    @Test
    void excludesUnresolvedAnonymousInheritance()
            throws IOException {

        String result = export("""
                class Example {
                    Object value = new MissingType() {};
                }
                """);

        assertFalse(result.contains("<|--"));
        assertFalse(result.contains("<|.."));
    }

    private String export(String source)
            throws IOException {

        writeSource("Example.java", source);

        ProjectModel project =
                new JavaProjectAnalyzer()
                        .analyze(projectDir, List.of());

        return new JavaPlantUmlExporter()
                .export(project, null);
    }

    private void writeSource(
            String relativePath,
            String source
    ) throws IOException {

        Path file = projectDir.resolve(relativePath);

        Files.createDirectories(file.getParent());

        Files.writeString(file, source);
    }
}