package com.echoesofthemind.ui;

import com.echoesofthemind.Act2Constants;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/** Full-screen black fade for act transitions. */
public class ScreenFadeOverlay {

    private final StackPane root = new StackPane();
    private final Rectangle curtain = new Rectangle();
    private Timeline activeTimeline;

    public ScreenFadeOverlay() {
        root.setPickOnBounds(false);
        root.setMouseTransparent(false);

        curtain.setFill(Color.BLACK);
        curtain.widthProperty().bind(root.widthProperty());
        curtain.heightProperty().bind(root.heightProperty());
        curtain.setOpacity(0.0);
        curtain.setMouseTransparent(true);

        root.getChildren().add(curtain);
        StackPane.setAlignment(curtain, javafx.geometry.Pos.CENTER);
    }

    public Pane getRoot() {
        return root;
    }

    public void fadeToBlack(Runnable whenBlack) {
        fadeToBlack(Act2Constants.SCREEN_FADE_SECONDS, whenBlack);
    }

    public void fadeToBlack(double seconds, Runnable whenBlack) {
        runFade(1.0, seconds, whenBlack);
    }

    public void fadeFromBlack(Runnable whenDone) {
        fadeFromBlack(Act2Constants.SCREEN_FADE_SECONDS, whenDone);
    }

    public void fadeFromBlack(double seconds, Runnable whenDone) {
        runFade(0.0, seconds, whenDone);
    }

    /** Instantly cover the screen — used when resetting after GAME OVER. */
    public void snapBlack() {
        if (activeTimeline != null) {
            activeTimeline.stop();
            activeTimeline = null;
        }
        curtain.setOpacity(1.0);
    }

    /** Instantly reveal HUD overlays sitting beneath this fade layer. */
    public void snapClear() {
        if (activeTimeline != null) {
            activeTimeline.stop();
            activeTimeline = null;
        }
        curtain.setOpacity(0.0);
    }

    private void runFade(double targetOpacity, double seconds, Runnable onFinished) {
        if (activeTimeline != null) {
            activeTimeline.stop();
        }
        activeTimeline = new Timeline(
                new KeyFrame(
                        Duration.seconds(seconds),
                        e -> {
                            if (onFinished != null) {
                                onFinished.run();
                            }
                        },
                        new KeyValue(curtain.opacityProperty(), targetOpacity, Interpolator.EASE_BOTH)));
        activeTimeline.play();
    }
}
