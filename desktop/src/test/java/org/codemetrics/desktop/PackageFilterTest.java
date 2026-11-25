package org.codemetrics.desktop;

import org.junit.jupiter.api.Test;
import org.codemetrics.model.ProjectModel;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PackageFilterTest {
    private final ProjectModel project =
            SampleAnalysis.create().getProject();

    @Test
    void returnsAllPackages() {
        assertEquals(List.of("model", "service"),
                PackageFilter.getPackages(project));
    }
    @Test
    void returnsAllClassesWithoutFilter() {
        assertEquals(3,
                PackageFilter.filter(project, null).size());
    }
    @Test
    void filtersModelPackage() {
        var classes = PackageFilter.filter(project, "model");
        assertEquals(2, classes.size());
        assertTrue(classes.stream().allMatch(
                c -> c.getPackageName().equals("model")));
    }
    @Test
    void filtersServicePackage() {
        var classes = PackageFilter.filter(project, "service");
        assertEquals(1, classes.size());
        assertEquals("service.StudentService",
                classes.get(0).getQualifiedName());
    }
    @Test
    void returnsEmptyListForUnknownPackage() {
        assertTrue(PackageFilter.filter(project, "unknown").isEmpty());
    }
}
