package org.codemetrics.analysis;

import java.util.Comparator;
import java.util.List;

import org.codemetrics.api.PlantUmlExporter;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.Modifier;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.TypeKind;

public final class JavaPlantUmlExporter
        implements PlantUmlExporter {

    @Override
    public String export(
            ProjectModel project,
            String packageFilter
    ) {
        StringBuilder result = new StringBuilder();

        result.append("@startuml\n");

        List<ClassInfo> classes = project.getClasses()
                .stream()
                .sorted(Comparator.comparing(
                        ClassInfo::getQualifiedName
                ))
                .toList();

        for (int i = 0; i < classes.size(); i++) {
            appendClass(
                    result,
                    classes.get(i),
                    "C" + i
            );
        }

        result.append("@enduml\n");

        return result.toString();
    }

    private void appendClass(
            StringBuilder result,
            ClassInfo classInfo,
            String alias
    ) {
        result.append(declarationKeyword(classInfo))
                .append(" \"")
                .append(classInfo.getQualifiedName())
                .append("\" as ")
                .append(alias);

        if (classInfo.getKind() == TypeKind.RECORD) {
            result.append(" <<record>>");
        }

        result.append(" {\n");
        result.append("}\n");
    }

    private String declarationKeyword(
            ClassInfo classInfo
    ) {
        return switch (classInfo.getKind()) {
            case INTERFACE -> "interface";
            case ENUM -> "enum";
            case ANNOTATION -> "annotation";
            case RECORD -> "class";

            case CLASS -> classInfo.getModifiers()
                    .contains(Modifier.ABSTRACT)
                    ? "abstract class"
                    : "class";
        };
    }
}