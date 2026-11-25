package org.codemetrics.desktop;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;
import org.codemetrics.model.ClassInfo;
import java.util.List;

public class UmlDiagramView extends VBox {
    private final FlowPane classContainer;

    public UmlDiagramView(List<ClassInfo> classes) {
        classContainer = new FlowPane();
        classContainer.setId("umlClassContainer");
        classContainer.setHgap(20);
        classContainer.setVgap(20);
        classContainer.setPadding(new Insets(16));
        classContainer.setAlignment(Pos.TOP_LEFT);

        ScrollPane scrollPane = new ScrollPane(classContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("uml-scroll");

        VBox.setVgrow(scrollPane, Priority.ALWAYS);
        getChildren().add(scrollPane);

        setClasses(classes);
    }

    public void setClasses(List<ClassInfo> classes) {
        classContainer.getChildren().setAll(
                classes.stream()
                        .map(UmlClassView::new)
                        .toList());
    }
}
