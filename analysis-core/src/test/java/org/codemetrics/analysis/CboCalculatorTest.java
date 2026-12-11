package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.codemetrics.model.MetricValue;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.MetricKind;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class CboCalculatorTest {

    @TempDir
    Path projectDir;

    @Test
    void countsDistinctStructuralDependencies()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Person {}
                class Course {}
                class Grade {}

                class Student extends Person {
                    Course course;
                    Course optionalCourse;
                    Student friend;
                    int age;

                    Grade getGrade() {
                        return null;
                    }
                }
                """
        );

        MetricValue result = calculate("school.Student");

        assertEquals(MetricKind.CBO, result.getKind());
        assertEquals("school.Student", result.getElementId());
        assertEquals(3, result.getValue().orElseThrow());
        assertTrue(result.isComplete());
    }

    @Test
    void handlesUnresolvedReferences() throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                class Course {}

                class Student {
                    Course course;
                    MissingType value;
                }
                """
        );

        MetricValue result = calculate("Student");

        assertEquals(1, result.getValue().orElseThrow());
        assertFalse(result.isComplete());
    }

    @Test
    void handlesClassWithoutDependencies() throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                class Student {
                    int age;
                    boolean active;
                }
                """
        );

        MetricValue result = calculate("Student");

        assertEquals(0, result.getValue().orElseThrow());
        assertTrue(result.isComplete());
    }

    @Test
    void countsGenericAndArrayTypes() throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                import java.util.List;

                class Course {}

                class Student {
                    List<Course> courses;
                    Course[] optionalCourses;
                    String name;
                }
                """
        );

        MetricValue result = calculate("Student");

        assertEquals(3, result.getValue().orElseThrow());
        assertTrue(result.isComplete());
    }

    @Test
    void ignoresUnresolvedReferencesFromOtherClasses()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                class Course {}

                class Student {
                    Course course;
                }

                class Other {
                    MissingType value;
                }
                """
        );

        MetricValue result = calculate("Student");

        assertEquals(1, result.getValue().orElseThrow());
        assertTrue(result.isComplete());
    }

    @Test
    void handlesOnlyUnresolvedDependencies()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                class Student {
                    MissingType value;
                }
                """
        );

        MetricValue result = calculate("Student");

        assertEquals(0, result.getValue().orElseThrow());
        assertFalse(result.isComplete());
    }

    private MetricValue calculate(String className) {

        ProjectModel project = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        return CboCalculator.calculate(
                className,
                project.getTypeReferences()
        );
    }
}
