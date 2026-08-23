package com.echoesofthemind.dev.act4;

import com.echoesofthemind.core.GameSession;
import com.echoesofthemind.ui.FullscreenHelper;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

/**
 * Act 4-only launcher — darkroom return after the storehouse escape.
 *
 * Run: {@code mvn javafx:run -Pact4-dev}
 */
public class Act4DevApp extends Application {

    @Override
    public void start(Stage stage) {
        GameSession session = new GameSession(GameSession.StartAct.ACT4_DEV);
        Scene scene = new Scene(session.getViewStack());
        scene.setFill(Color.BLACK);

        session.start(scene);

        stage.setTitle("Echoes of the Mind — Act 4 (Dev)");
        FullscreenHelper.configure(stage, scene);
        stage.show();
        session.getViewStack().requestFocus();

        Platform.runLater(() -> Platform.runLater(session::requestPointerLock));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
