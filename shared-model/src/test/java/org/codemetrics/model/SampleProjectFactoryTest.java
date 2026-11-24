package org.codemetrics.model;

import org.codemetrics.fixtures.SampleProjectFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SampleProjectFactoryTest {

    @Test
    void sampleContainsExpectedElements() {
        ProjectModel project = SampleProjectFactory.create();

        assertEquals(3, project.getSourceFiles().size());
        assertEquals(3, project.getClasses().size());
        assertEquals(4, project.getTypeReferences().size());
        assertEquals(3, project.getMemberReferences().size());
        assertEquals(1, project.getDependencies().size());
        assertTrue(project.getDiagnostics().isEmpty());
    }

    @Test
    void sampleContainsInheritance() {
        ProjectModel project = SampleProjectFactory.create();

        ClassInfo student = project.getClasses()
                .stream()
                .filter(c -> c.getQualifiedName().equals("model.Student"))
                .findFirst()
                .orElseThrow();

        assertEquals(
                "model.Person",
                student.getSuperclassName().orElseThrow()
        );
    }

    @Test
    void sampleContainsPackageDependency() {
        ProjectModel project = SampleProjectFactory.create();

        DependencyEdge dependency = project.getDependencies().get(0);

        assertEquals("service", dependency.getSourcePackage());
        assertEquals("model", dependency.getTargetPackage());
    }
}