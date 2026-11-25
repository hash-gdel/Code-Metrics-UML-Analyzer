package org.codemetrics.desktop;

import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.VBox;
import org.codemetrics.model.*;
import java.util.Set;
import java.util.stream.Collectors;

public class UmlClassView extends VBox {
    public UmlClassView(ClassInfo info) {
        Label className = new Label(simpleName(info.getQualifiedName()));
        className.setId("umlClassName");
        className.getStyleClass().add("uml-class-name");

        Label packageName = new Label(info.getPackageName());
        packageName.setId("umlPackage");
        packageName.getStyleClass().add("uml-package");

        VBox header = new VBox(4, className, packageName);
        header.getStyleClass().add("uml-header");

        Label fields = new Label(info.getFields().stream()
                .map(this::formatField)
                .collect(Collectors.joining("\n")));
        fields.setId("umlFields");
        fields.getStyleClass().add("uml-members");

        Label methods = new Label(info.getMethods().stream()
                .map(this::formatMethod)
                .collect(Collectors.joining("\n")));
        methods.setId("umlMethods");
        methods.getStyleClass().add("uml-members");

        getStyleClass().add("uml-class");
        getChildren().addAll(header, new Separator(),
                fields, new Separator(), methods);
        setPrefWidth(260);
        setMaxWidth(USE_PREF_SIZE);
        setMaxHeight(USE_PREF_SIZE);
    }

    private String formatField(FieldInfo field) {
        return visibility(field.getModifiers()) + " "
                + field.getName() + " : "
                + simpleName(field.getTypeName());
    }

    private String formatMethod(MethodInfo method) {
        String parameters = method.getParameters().stream()
                .map(p -> p.getName() + " : "
                        + simpleName(p.getTypeName()))
                .collect(Collectors.joining(", "));

        String returnType = method.getReturnTypeName()
                .map(type -> " : " + simpleName(type))
                .orElse("");

        return visibility(method.getModifiers()) + " "
                + method.getName() + "(" + parameters + ")"
                + returnType;
    }

    private String visibility(Set<Modifier> modifiers) {
        if (modifiers.contains(Modifier.PUBLIC)) return "+";
        if (modifiers.contains(Modifier.PRIVATE)) return "-";
        if (modifiers.contains(Modifier.PROTECTED)) return "#";
        return "~";
    }

    private String simpleName(String name) {
        return name.replaceAll(
                "(?:[a-zA-Z_$][a-zA-Z0-9_$]*\\.)+",
                "");
    }
}
