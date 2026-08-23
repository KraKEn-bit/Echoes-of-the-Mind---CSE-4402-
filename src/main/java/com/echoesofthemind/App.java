package com.echoesofthemind;

import com.echoesofthemind.core.GameSession;
import com.echoesofthemind.ui.FullscreenHelper;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.stage.Stage;


public class App extends Application {

    @Override
    public void start(Stage stage) {
        GameSession session = new GameSession();
        Scene scene = new Scene(session.getViewStack());
        scene.setFill(Color.BLACK);

        session.start(scene);

        stage.setTitle("Echoes of the Mind — Act 1 (3D)");
        FullscreenHelper.configure(stage, scene);
        stage.show();
        session.getViewStack().requestFocus();

        Platform.runLater(() -> Platform.runLater(session::requestPointerLock));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
