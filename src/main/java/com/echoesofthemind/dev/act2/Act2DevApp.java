package com.echoesofthemind.dev.act2;

import com.echoesofthemind.core.GameSession;
import com.echoesofthemind.ui.FullscreenHelper;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

/**
 * Act 2-only launcher for development (prop placement, scares, puzzles).
 * The full game still starts from {@link com.echoesofthemind.App} and uses the
 * bedroom-door transition in {@link GameSession#beginTransitionToAct2()}.
 *
 * Run: {@code mvn javafx:run -Pact2-dev}
 */
public class Act2DevApp extends Application {

    @Override
    public void start(Stage stage) {
        GameSession session = new GameSession(GameSession.StartAct.ACT2_DEV);
        Scene scene = new Scene(session.getViewStack());
        scene.setFill(Color.BLACK);

        session.start(scene);

        stage.setTitle("Echoes of the Mind — Act 2 (Dev)");
        FullscreenHelper.configure(stage, scene);
        stage.show();
        session.getViewStack().requestFocus();

        Platform.runLater(() -> Platform.runLater(session::requestPointerLock));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
