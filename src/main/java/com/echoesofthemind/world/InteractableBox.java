package com.echoesofthemind.world;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.RotateTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.transform.Rotate;
import javafx.util.Duration;

/**
 * A placeable Office_Box the player can inspect (pull to screen center + spin) for a clue.
 */
public class InteractableBox {

    private final Node node;
    private final String clueText;
    private final String hintLabel;

    private final double centerX;
    private final double centerY;
    private final double centerZ;
    private final double halfW;
    private final double halfH;
    private final double halfD;

    private final double restTranslateX;
    private final double restTranslateY;
    private final double restTranslateZ;
    /** Distance from translateY to visual center (OBJ feet-at-0 → half height; Box → 0). */
    private final double centerOffsetY;

    private boolean inspected;
    private boolean animating;

    private RotateTransition holdSpin;
    private TranslateTransition holdBob;

    public InteractableBox(
            Node node,
            String hintLabel,
            String clueText,
            double centerX,
            double centerY,
            double centerZ,
            double width,
            double height,
            double depth,
            double restTranslateY) {
        this(node, hintLabel, clueText, centerX, centerY, centerZ, width, height, depth,
                centerX, restTranslateY, centerZ);
    }

    public InteractableBox(
            Node node,
            String hintLabel,
            String clueText,
            double centerX,
            double centerY,
            double centerZ,
            double width,
            double height,
            double depth,
            double restTranslateX,
            double restTranslateY,
            double restTranslateZ) {
        this.node = node;
        this.hintLabel = hintLabel;
        this.clueText = clueText;
        this.centerX = centerX;
        this.centerY = centerY;
        this.centerZ = centerZ;
        this.halfW = width / 2.0;
        this.halfH = height / 2.0;
        this.halfD = depth / 2.0;
        this.restTranslateX = restTranslateX;
        this.restTranslateY = restTranslateY;
        this.restTranslateZ = restTranslateZ;
        this.centerOffsetY = centerY - restTranslateY;
    }

    public Node getNode() {
        return node;
    }

    public String getClueText() {
        return clueText;
    }

    public String getHintLabel() {
        return hintLabel;
    }

    public boolean isInspected() {
        return inspected;
    }

    public boolean isAnimating() {
        return animating;
    }

    public double getCenterX() {
        return centerX;
    }

    public double getCenterY() {
        return centerY;
    }

    public double getCenterZ() {
        return centerZ;
    }

    public double getHalfW() {
        return halfW;
    }

    public double getHalfH() {
        return halfH;
    }

    public double getHalfD() {
        return halfD;
    }

    /**
     * Fly the box to a world point (typically camera look-center), then hover + spin there.
     * {@code targetCenter*} is the desired visual center in world space.
     */
    public void playInspectAnimation(
            double targetCenterX,
            double targetCenterY,
            double targetCenterZ,
            Runnable onArrived) {
        if (animating) {
            return;
        }
        animating = true;
        inspected = true;
        stopHoldPresentation();

        double toX = targetCenterX;
        double toY = targetCenterY - centerOffsetY;
        double toZ = targetCenterZ;

        TranslateTransition move = new TranslateTransition(Duration.millis(420), node);
        move.setToX(toX);
        move.setToY(toY);
        move.setToZ(toZ);
        move.setInterpolator(Interpolator.EASE_BOTH);
        move.setOnFinished(e -> {
            animating = false;
            startHoldPresentation(toY);
            if (onArrived != null) {
                onArrived.run();
            }
        });
        move.play();
    }

    public void returnToRest() {
        stopHoldPresentation();
        animating = true;

        TranslateTransition back = new TranslateTransition(Duration.millis(360), node);
        back.setToX(restTranslateX);
        back.setToY(restTranslateY);
        back.setToZ(restTranslateZ);
        back.setInterpolator(Interpolator.EASE_BOTH);
        back.setOnFinished(e -> {
            node.setRotate(0);
            animating = false;
        });
        back.play();
    }

    private void startHoldPresentation(double baseTranslateY) {
        holdSpin = new RotateTransition(Duration.millis(2600), node);
        holdSpin.setByAngle(360);
        holdSpin.setAxis(Rotate.Y_AXIS);
        holdSpin.setCycleCount(Animation.INDEFINITE);
        holdSpin.setInterpolator(Interpolator.LINEAR);
        holdSpin.play();

        holdBob = new TranslateTransition(Duration.millis(900), node);
        holdBob.setFromY(baseTranslateY - 0.03);
        holdBob.setToY(baseTranslateY + 0.05);
        holdBob.setAutoReverse(true);
        holdBob.setCycleCount(Animation.INDEFINITE);
        holdBob.setInterpolator(Interpolator.EASE_BOTH);
        holdBob.play();
    }

    private void stopHoldPresentation() {
        if (holdSpin != null) {
            holdSpin.stop();
            holdSpin = null;
        }
        if (holdBob != null) {
            holdBob.stop();
            holdBob = null;
        }
    }
}
