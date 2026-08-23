package com.echoesofthemind.ui;

import javafx.scene.Scene;
import javafx.stage.Stage;

/** Borderless fullscreen — Esc exits fullscreen (standard JavaFX behaviour). */
public final class FullscreenHelper {

    private FullscreenHelper() {
    }

    public static void configure(Stage stage, Scene scene) {
        stage.setScene(scene);
        stage.setFullScreen(true);
        stage.setFullScreenExitHint("");
    }
}
