package com.echoesofthemind;

import com.echoesofthemind.core.Act1Game;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;


public class App extends Application {

    @Override
    public void start(Stage stage) {
        Act1Game game = new Act1Game();
        Scene scene = new Scene(game.getViewStack(), GameConstants.VIEW_WIDTH, GameConstants.VIEW_HEIGHT);
        scene.setFill(javafx.scene.paint.Color.BLACK);

        game.start(scene);

        stage.setTitle("Echoes of the Mind — Act 1 (3D)");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
        game.getViewStack().requestFocus();

        Platform.runLater(() -> Platform.runLater(game::requestPointerLock));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
