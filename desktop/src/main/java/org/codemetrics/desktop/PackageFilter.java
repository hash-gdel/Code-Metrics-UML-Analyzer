package org.codemetrics.desktop;

import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.ProjectModel;
import java.util.List;

public final class PackageFilter {
    private PackageFilter() {
    }

    public static List<String> getPackages(ProjectModel project) {
        return project.getClasses().stream()
                .map(ClassInfo::getPackageName)
                .distinct()
                .sorted()
                .toList();
    }

    public static List<ClassInfo> filter(ProjectModel project,
                                         String packageName) {
        return project.getClasses().stream()
                .filter(c -> packageName == null ||
                        c.getPackageName().equals(packageName))
                .toList();
    }
}
