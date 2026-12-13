package org.codemetrics.desktop;

import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.codemetrics.model.ClassInfo;
import java.util.stream.Collectors;

public class UmlClassView extends VBox {
    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("inspected");

    public UmlClassView(ClassInfo info) {
        Label className = new Label(UmlText.simpleName(info.getQualifiedName()));
        className.setId("umlClassName");
        className.getStyleClass().add("uml-class-name");
        className.setWrapText(true);

        Label packageName = new Label(info.getPackageName());
        packageName.setId("umlPackage");
        packageName.getStyleClass().add("uml-package");
        packageName.setWrapText(true);

        Label icon = new Label(info.getKind().name().substring(0, 1));
        icon.getStyleClass().add("uml-type-icon");
        VBox names = new VBox(3, className, packageName);
        HBox.setHgrow(names, Priority.ALWAYS);
        HBox header = new HBox(9, icon, names);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("uml-header");

        Label fields = new Label(info.getFields().stream()
                .map(UmlText::field).collect(Collectors.joining("\n")));
        fields.setId("umlFields");
        fields.getStyleClass().add("uml-members");
        fields.setWrapText(true);
        fields.setMaxWidth(Double.MAX_VALUE);

        Label methods = new Label(info.getMethods().stream()
                .map(UmlText::method).collect(Collectors.joining("\n")));
        methods.setId("umlMethods");
        methods.getStyleClass().add("uml-members");
        methods.setWrapText(true);
        methods.setMaxWidth(Double.MAX_VALUE);

        getStyleClass().addAll("uml-class", "tone-" + PackagePalette.tone(info.getPackageName()));
        getChildren().addAll(header, new Separator(), fields, new Separator(), methods);
        setPrefWidth(210);
        setMaxWidth(USE_PREF_SIZE);
        setMaxHeight(USE_PREF_SIZE);
        setAccessibleText("Inspect " + info.getQualifiedName());
    }

    void setInspected(boolean inspected) {
        pseudoClassStateChanged(SELECTED, inspected);
    }
}
