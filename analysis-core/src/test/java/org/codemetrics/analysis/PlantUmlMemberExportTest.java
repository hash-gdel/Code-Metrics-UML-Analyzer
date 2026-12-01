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

class PlantUmlMemberExportTest {

    @TempDir
    Path projectDir;

    @Test
    void exportsFieldsWithCorrectVisibility()
            throws IOException {

        String result = export("""
                class Student {
                    private String name;
                    protected int grade;
                    public int age;
                    boolean active;
                }
                """);

        assertTrue(result.contains("- name : String"));
        assertTrue(result.contains("# grade : int"));
        assertTrue(result.contains("+ age : int"));
        assertTrue(result.contains("~ active : boolean"));
    }

    @Test
    void exportsMethodsWithReturnTypes()
            throws IOException {

        String result = export("""
                class Student {
                    public int getGrade() {
                        return 10;
                    }

                    private void reset() {}

                    protected boolean isActive() {
                        return true;
                    }

                    void update() {}
                }
                """);

        assertTrue(result.contains("+ getGrade() : int"));
        assertTrue(result.contains("- reset() : void"));
        assertTrue(result.contains("# isActive() : boolean"));
        assertTrue(result.contains("~ update() : void"));
    }

    @Test
    void exportsMethodParameters()
            throws IOException {

        String result = export("""
                class Student {
                    public void update(String name, int grade) {}
                }
                """);

        assertTrue(result.contains(
                "+ update(name : String, grade : int) : void"
        ));
    }

    @Test
    void exportsConstructorsWithoutReturnTypes()
            throws IOException {

        String result = export("""
                class Student {
                    public Student(String name) {}
                }
                """);

        assertTrue(result.contains(
                "+ Student(name : String)"
        ));

        assertFalse(result.contains(
                "Student(name : String) :"
        ));
    }

    @Test
    void exportsStaticMembers()
            throws IOException {

        String result = export("""
                class Student {
                    private static int count;

                    public static int getCount() {
                        return count;
                    }
                }
                """);

        assertTrue(result.contains(
                "{static} - count : int"
        ));

        assertTrue(result.contains(
                "{static} + getCount() : int"
        ));
    }

    @Test
    void exportsAbstractMethods()
            throws IOException {

        String result = export("""
                abstract class Person {
                    public abstract void study();
                }
                """);

        assertTrue(result.contains(
                "{abstract} + study() : void"
        ));
    }

    @Test
    void preservesOverloadedMethods()
            throws IOException {

        String result = export("""
                class Student {
                    public void update(int grade) {}

                    public void update(String name) {}
                }
                """);

        assertTrue(result.contains(
                "+ update(grade : int) : void"
        ));

        assertTrue(result.contains(
                "+ update(name : String) : void"
        ));
    }

    private String export(String source)
            throws IOException {

        Files.writeString(
                projectDir.resolve("Example.java"),
                source
        );

        ProjectModel project =
                new JavaProjectAnalyzer()
                        .analyze(projectDir, List.of());

        return new JavaPlantUmlExporter()
                .export(project, null);
    }
}