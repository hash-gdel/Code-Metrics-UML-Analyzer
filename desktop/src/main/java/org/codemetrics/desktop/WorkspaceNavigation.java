package org.codemetrics.desktop;

import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.TabPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import java.util.Objects;

public final class WorkspaceNavigation extends VBox {
    private static final PseudoClass ACTIVE = PseudoClass.getPseudoClass("active-view");
    private final TabPane tabs;

    public WorkspaceNavigation(TabPane tabs) {
        this.tabs = Objects.requireNonNull(tabs);
        setId("navigationSidebar");
        getStyleClass().add("navigation-sidebar");
        setSpacing(10);
        setPadding(new Insets(8));
        setAlignment(Pos.TOP_CENTER);
        setPrefWidth(76);
        getChildren().addAll(
                createButton("Structure", "architectureNav", 0,
                        "M8 2H16V8H8Z M2 16H10V22H2Z M14 16H22V22H14Z M12 8V12H6V16 M12 12H18V16"),
                createButton("Metrics", "metricsNav", 1,
                        "M3 3V21H22 M7 17V11 M13 17V7 M19 17V4"),
                createButton("Issues", "diagnosticsNav", 2,
                        "M12 2 A10 10 0 1 0 12 22 A10 10 0 1 0 12 2 M12 6V13 M12 17V18"));
    }

    private Button createButton(String title, String id, int index, String path) {
        Button button = new Button(title);
        SVGPath icon = new SVGPath();
        icon.setContent(path);
        icon.getStyleClass().add("navigation-icon");
        button.setGraphic(icon);
        button.setContentDisplay(ContentDisplay.TOP);
        button.setGraphicTextGap(7);
        button.setId(id);
        button.getStyleClass().add("navigation-button");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> tabs.getSelectionModel().select(index));
        button.pseudoClassStateChanged(ACTIVE, tabs.getSelectionModel().getSelectedIndex() == index);
        tabs.getSelectionModel().selectedIndexProperty().addListener((observable, previous, current) ->
                button.pseudoClassStateChanged(ACTIVE, current.intValue() == index));
        return button;
    }
}
