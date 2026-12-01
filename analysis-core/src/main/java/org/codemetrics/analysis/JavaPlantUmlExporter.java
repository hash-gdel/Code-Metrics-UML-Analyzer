package org.codemetrics.analysis;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.codemetrics.api.PlantUmlExporter;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.FieldInfo;
import org.codemetrics.model.MethodInfo;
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

        classInfo.getFields().stream()
                .sorted(Comparator.comparing(FieldInfo::getId))
                .forEach(field -> appendField(result, field));

        classInfo.getMethods().stream()
                .sorted(Comparator.comparing(MethodInfo::getId))
                .forEach(method -> appendMethod(result, method));

        result.append("}\n");
    }

    private void appendField(
            StringBuilder result,
            FieldInfo field
    ) {
        result.append("    ")
                .append(memberModifiers(field.getModifiers()))
                .append(visibility(field.getModifiers()))
                .append(" ")
                .append(field.getName())
                .append(" : ")
                .append(field.getTypeName())
                .append("\n");
    }

    private void appendMethod(
            StringBuilder result,
            MethodInfo method
    ) {
        String parameters = method.getParameters().stream()
                .map(parameter ->
                        parameter.getName()
                        + " : "
                        + parameter.getTypeName()
                )
                .collect(Collectors.joining(", "));

        result.append("    ")
                .append(memberModifiers(method.getModifiers()))
                .append(visibility(method.getModifiers()))
                .append(" ")
                .append(method.getName())
                .append("(")
                .append(parameters)
                .append(")");

        method.getReturnTypeName().ifPresent(
                returnType -> result.append(" : ")
                        .append(returnType)
        );

        result.append("\n");
    }

    private String visibility(Set<Modifier> modifiers) {

        if (modifiers.contains(Modifier.PUBLIC)) {
            return "+";
        }

        if (modifiers.contains(Modifier.PRIVATE)) {
            return "-";
        }

        if (modifiers.contains(Modifier.PROTECTED)) {
            return "#";
        }

        return "~";
    }

    private String memberModifiers(
            Set<Modifier> modifiers
    ) {
        StringBuilder result = new StringBuilder();

        if (modifiers.contains(Modifier.STATIC)) {
            result.append("{static} ");
        }

        if (modifiers.contains(Modifier.ABSTRACT)) {
            result.append("{abstract} ");
        }

        return result.toString();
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