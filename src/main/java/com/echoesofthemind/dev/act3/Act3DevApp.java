package com.echoesofthemind.dev.act3;

import com.echoesofthemind.core.GameSession;
import com.echoesofthemind.ui.FullscreenHelper;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

/**
 * Act 3-only launcher — storehouse entry slam, torch reveal, darkness.
 *
 * Run: {@code mvn javafx:run -Pact3-dev}
 */
public class Act3DevApp extends Application {

    @Override
    public void start(Stage stage) {
        GameSession session = new GameSession(GameSession.StartAct.ACT3_DEV);
        Scene scene = new Scene(session.getViewStack());
        scene.setFill(Color.BLACK);

        session.start(scene);

        stage.setTitle("Echoes of the Mind — Act 3 (Dev)");
        FullscreenHelper.configure(stage, scene);
        stage.show();
        session.getViewStack().requestFocus();

        Platform.runLater(() -> Platform.runLater(session::requestPointerLock));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
