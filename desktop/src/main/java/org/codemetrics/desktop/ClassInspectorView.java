package org.codemetrics.desktop;

import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.SourceLocation;
import java.util.List;
import java.util.Objects;

public final class ClassInspectorView extends VBox {
    private final ProjectModel project;
    private final VBox details = new VBox(7);
    private final Label selectedName = new Label();

    public ClassInspectorView(ProjectModel project) {
        this.project = Objects.requireNonNull(project);
        setId("classInspector");
        getStyleClass().add("class-inspector");
        setSpacing(8);
        Label heading = new Label("SELECTED TYPE");
        heading.getStyleClass().add("eyebrow");
        selectedName.setId("selectedClassName");
        selectedName.getStyleClass().add("inspector-name");
        selectedName.setWrapText(true);
        ScrollPane scroll = new ScrollPane(details);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("inspector-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        getChildren().addAll(heading, selectedName, scroll);
        setPrefHeight(230);
        setMinHeight(130);
        showClass(null);
    }

    public void showClass(ClassInfo info) {
        details.getChildren().clear();
        if (info == null) {
            selectedName.setText("No class selected");
            return;
        }
        selectedName.setText(UmlText.simpleName(info.getQualifiedName()));
        Label qualified = text(info.getQualifiedName());
        qualified.getStyleClass().add("inspector-qualified");
        details.getChildren().addAll(qualified, text(info.getKind().name()));
        section("FIELDS", info.getFields().stream().map(UmlText::field).toList());
        section("OPERATIONS", info.getMethods().stream().map(UmlText::method).toList());
        String name = info.getQualifiedName();
        section("RELATIONSHIPS", project.getTypeReferences().stream()
                .filter(ref -> ref.getResolvedTargetName().isPresent())
                .filter(ref -> ref.getSourceClassName().equals(name)
                        || ref.getResolvedTargetName().orElse("").equals(name))
                .map(ref -> ref.getSourceClassName() + " " + UmlText.relation(ref) + " "
                        + ref.getResolvedTargetName().orElseThrow()).distinct().toList());
        SourceLocation location = info.getLocation();
        section("SOURCE", List.of(location.getFilePath() + ":" + location.getStartLine()));
    }

    private void section(String title, List<String> lines) {
        Label label = new Label(title);
        label.getStyleClass().add("eyebrow");
        details.getChildren().addAll(new Separator(), label);
        if (lines.isEmpty()) {
            details.getChildren().add(text("None"));
        } else {
            lines.forEach(line -> details.getChildren().add(text(line)));
        }
    }

    private Label text(String value) {
        Label label = new Label(value);
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        label.getStyleClass().add("inspector-text");
        return label;
    }
}
