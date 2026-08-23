package com.echoesofthemind.input;

import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.SubScene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Window;

import java.awt.AWTException;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.Robot;
import java.util.EnumSet;
import java.util.Set;

/**
 * Click once to capture the mouse (FPS-style free look). Esc or click again to release.
 * Uses {@link Robot} with the SubScene screen bounds so the cursor is not stuck off-center.
 */
public class InputHandler {

    private final Set<KeyCode> heldKeys = EnumSet.noneOf(KeyCode.class);

    private Scene scene;
    private SubScene gameSubScene;
    private Robot robot;

    private boolean pointerLocked;
    private boolean interactPressedThisFrame;
    private boolean escapePressedThisFrame;
    private boolean backspacePressedThisFrame;
    private boolean enterPressedThisFrame;
    private boolean throwPressedThisFrame;
    private boolean retryPressedThisFrame;
    private int digitPressedThisFrame = -1;

    private double accumulatedMouseDeltaX;
    private double accumulatedMouseDeltaY;

    public void attach(Scene scene, SubScene gameSubScene) {
        this.scene = scene;
        this.gameSubScene = gameSubScene;

        try {
            robot = new Robot();
            robot.setAutoDelay(0);
            robot.setAutoWaitForIdle(false);
        } catch (AWTException ex) {
            robot = null;
            System.err.println("Mouse capture unavailable: " + ex.getMessage());
        }

        scene.setOnKeyPressed(e -> {
            heldKeys.add(e.getCode());
            if (e.getCode() == KeyCode.E) {
                interactPressedThisFrame = true;
            }
            if (e.getCode() == KeyCode.ESCAPE) {
                escapePressedThisFrame = true;
                releasePointerLock();
            }
            if (e.getCode() == KeyCode.BACK_SPACE) {
                backspacePressedThisFrame = true;
            }
            if (e.getCode() == KeyCode.ENTER) {
                enterPressedThisFrame = true;
            }
            if (e.getCode() == KeyCode.Q) {
                throwPressedThisFrame = true;
            }
            if (e.getCode() == KeyCode.R) {
                retryPressedThisFrame = true;
            }
            int digit = keyCodeToDigit(e.getCode());
            if (digit >= 0) {
                digitPressedThisFrame = digit;
            }
        });
        scene.setOnKeyReleased(e -> heldKeys.remove(e.getCode()));

        scene.addEventFilter(MouseEvent.MOUSE_CLICKED, this::onMouseClicked);

        Window window = scene.getWindow();
        if (window != null) {
            window.focusedProperty().addListener((obs, wasFocused, focused) -> {
                if (!focused) {
                    releasePointerLock();
                }
            });
        } else {
            scene.windowProperty().addListener((obs, oldWin, newWin) -> {
                if (newWin != null) {
                    newWin.focusedProperty().addListener((o, was, focused) -> {
                        if (!focused) {
                            releasePointerLock();
                        }
                    });
                }
            });
        }
    }

    private void onMouseClicked(MouseEvent e) {
        if (e.getButton() != MouseButton.PRIMARY || !isInGameView(e)) {
            return;
        }
        if (pointerLocked) {
            releasePointerLock();
        } else {
            requestPointerLock();
        }
        e.consume();
    }

    private boolean isInGameView(MouseEvent e) {
        if (gameSubScene == null) {
            return true;
        }
        return gameSubScene.getBoundsInParent().contains(e.getSceneX(), e.getSceneY());
    }

    public void requestPointerLock() {
        if (robot == null || scene == null) {
            return;
        }
        pointerLocked = true;
        scene.setCursor(Cursor.NONE);
        scene.getRoot().requestFocus();
        warpCursorToViewCenter();
    }

    public void releasePointerLock() {
        pointerLocked = false;
        accumulatedMouseDeltaX = 0;
        accumulatedMouseDeltaY = 0;
        if (scene != null) {
            scene.setCursor(Cursor.DEFAULT);
        }
    }

    public boolean isPointerLocked() {
        return pointerLocked;
    }

    /**
     * Poll global mouse position vs view center each frame while captured.
     */
    public void pollMouseLook() {
        if (!pointerLocked || robot == null || gameSubScene == null) {
            return;
        }

        Point center = getViewCenterOnScreen();
        if (center == null) {
            return;
        }

        Point mouse = MouseInfo.getPointerInfo().getLocation();
        int dx = mouse.x - center.x;
        int dy = mouse.y - center.y;

        if (dx != 0 || dy != 0) {
            accumulatedMouseDeltaX += dx;
            accumulatedMouseDeltaY += dy;
            robot.mouseMove(center.x, center.y);
        }
    }

    private void warpCursorToViewCenter() {
        Platform.runLater(() -> {
            Point center = getViewCenterOnScreen();
            if (center != null && robot != null && pointerLocked) {
                robot.mouseMove(center.x, center.y);
            }
        });
    }

    private Point getViewCenterOnScreen() {
        if (gameSubScene == null) {
            return null;
        }
        Bounds onScreen = gameSubScene.localToScreen(gameSubScene.getBoundsInLocal());
        if (onScreen == null || onScreen.isEmpty()) {
            return null;
        }
        int cx = (int) Math.round(onScreen.getMinX() + onScreen.getWidth() * 0.5);
        int cy = (int) Math.round(onScreen.getMinY() + onScreen.getHeight() * 0.5);
        return new Point(cx, cy);
    }

    public double consumeMouseDeltaX() {
        double v = accumulatedMouseDeltaX;
        accumulatedMouseDeltaX = 0;
        return v;
    }

    public double consumeMouseDeltaY() {
        double v = accumulatedMouseDeltaY;
        accumulatedMouseDeltaY = 0;
        return v;
    }

    public boolean isForward() {
        return heldKeys.contains(KeyCode.W);
    }

    public boolean isBackward() {
        return heldKeys.contains(KeyCode.S);
    }

    public boolean isStrafeLeft() {
        return heldKeys.contains(KeyCode.A);
    }

    public boolean isStrafeRight() {
        return heldKeys.contains(KeyCode.D);
    }

    public boolean consumeInteractPressed() {
        if (interactPressedThisFrame) {
            interactPressedThisFrame = false;
            return true;
        }
        return false;
    }

    public boolean consumeEscapePressed() {
        if (escapePressedThisFrame) {
            escapePressedThisFrame = false;
            return true;
        }
        return false;
    }

    public boolean consumeBackspacePressed() {
        if (backspacePressedThisFrame) {
            backspacePressedThisFrame = false;
            return true;
        }
        return false;
    }

    public boolean consumeEnterPressed() {
        if (enterPressedThisFrame) {
            enterPressedThisFrame = false;
            return true;
        }
        return false;
    }

    public boolean consumeThrowPressed() {
        if (throwPressedThisFrame) {
            throwPressedThisFrame = false;
            return true;
        }
        return false;
    }

    public boolean consumeRetryPressed() {
        if (retryPressedThisFrame) {
            retryPressedThisFrame = false;
            return true;
        }
        return false;
    }

    /** Returns 0–9 when a digit key was pressed this frame, otherwise -1. */
    public int consumeDigitPressed() {
        int digit = digitPressedThisFrame;
        digitPressedThisFrame = -1;
        return digit;
    }

    private static int keyCodeToDigit(KeyCode code) {
        return switch (code) {
            case DIGIT0, NUMPAD0 -> 0;
            case DIGIT1, NUMPAD1 -> 1;
            case DIGIT2, NUMPAD2 -> 2;
            case DIGIT3, NUMPAD3 -> 3;
            case DIGIT4, NUMPAD4 -> 4;
            case DIGIT5, NUMPAD5 -> 5;
            case DIGIT6, NUMPAD6 -> 6;
            case DIGIT7, NUMPAD7 -> 7;
            case DIGIT8, NUMPAD8 -> 8;
            case DIGIT9, NUMPAD9 -> 9;
            default -> -1;
        };
    }
}
