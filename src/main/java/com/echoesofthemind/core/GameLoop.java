package com.echoesofthemind.core;

import com.echoesofthemind.GameConstants;
import com.echoesofthemind.camera.CameraManager;
import com.echoesofthemind.input.InputHandler;
import com.echoesofthemind.interaction.InteractionController;
import com.echoesofthemind.ui.HudOverlay;
import javafx.animation.AnimationTimer;
import javafx.scene.PointLight;


public class GameLoop extends AnimationTimer {

    private final CameraManager cameraManager;
    private final InputHandler inputHandler;
    private final InteractionController interaction;
    private final HudOverlay hud;
    private final PointLight flashlight;

    private long lastNanos;
    private boolean introActive = true;

    public GameLoop(
            CameraManager cameraManager,
            InputHandler inputHandler,
            InteractionController interaction,
            HudOverlay hud,
            PointLight flashlight) {
        this.cameraManager = cameraManager;
        this.inputHandler = inputHandler;
        this.interaction = interaction;
        this.hud = hud;
        this.flashlight = flashlight;
    }

    @Override
    public void handle(long nowNanos) {
        if (lastNanos == 0) {
            lastNanos = nowNanos;
            return;
        }
        double deltaSec = (nowNanos - lastNanos) / 1_000_000_000.0;
        lastNanos = nowNanos;

        boolean movementPaused = introActive || interaction.isUiBlocking();

        if (!movementPaused) {
            inputHandler.pollMouseLook();
            cameraManager.applyMouseLook(
                    inputHandler.consumeMouseDeltaX(),
                    inputHandler.consumeMouseDeltaY());
        } else {
            inputHandler.releasePointerLock();
        }

        if (!movementPaused) {
            double step = GameConstants.MOVE_SPEED * deltaSec;
            if (inputHandler.isForward()) {
                cameraManager.moveForward(step);
            }
            if (inputHandler.isBackward()) {
                cameraManager.moveBackward(step);
            }
            if (inputHandler.isStrafeLeft()) {
                cameraManager.strafeLeft(step);
            }
            if (inputHandler.isStrafeRight()) {
                cameraManager.strafeRight(step);
            }
        }

        syncFlashlight();

        if (inputHandler.consumeInteractPressed()) {
            if (introActive) {
                introActive = false;
            } else {
                interaction.handleInteractPress(cameraManager);
            }
        }

        updateHud();
    }

    private void syncFlashlight() {
        flashlight.setTranslateX(cameraManager.getX());
        flashlight.setTranslateY(cameraManager.getY());
        flashlight.setTranslateZ(cameraManager.getZ());
    }

    private void updateHud() {
        hud.setIntroVisible(introActive);
        if (introActive) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintVisible(false);
            hud.setPointerLockHintVisible(false);
            return;
        }

        boolean panelOpen = interaction.isUiBlocking();
        if (interaction.isBoxPanelOpen()) {
            hud.setNotePanelDockBottom(true);
            hud.setNotePanelText(interaction.getActiveClueText());
            hud.setNotePanelVisible(true);
        } else if (interaction.isNotePanelOpen()) {
            hud.setNotePanelDockBottom(false);
            hud.setNotePanelText(
                    "The spare key isn't here. Check the living room.\n(Press E to close)");
            hud.setNotePanelVisible(true);
        } else {
            hud.setNotePanelVisible(false);
        }

        if (!panelOpen && interaction.canInteract(cameraManager)) {
            hud.setInteractHintText(interaction.getInteractHint(cameraManager));
            hud.setInteractHintVisible(true);
        } else {
            hud.setInteractHintVisible(false);
        }
        hud.setPointerLockHintVisible(inputHandler.isPointerLocked() && !panelOpen);
    }
}
