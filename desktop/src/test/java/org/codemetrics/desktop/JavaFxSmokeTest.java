package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import static org.testfx.api.FxAssert.verifyThat;
import static org.testfx.matcher.control.LabeledMatchers.hasText;

@ExtendWith(ApplicationExtension.class)
class JavaFxSmokeTest {
    @Start
    void start(Stage stage) {
        Button button = new Button("Ready");
        button.setId("testButton");
        button.setOnAction(event -> button.setText("Clicked"));
        stage.setScene(new Scene(new StackPane(button), 300, 200));
        stage.show();
    }
    @Test
    void respondsToButtonAction(FxRobot robot) {
        verifyThat("#testButton", hasText("Ready"));
        Button button = robot.lookup("#testButton").queryButton();
        robot.interact(button::fire);
        verifyThat("#testButton", hasText("Clicked"));
    }
}
