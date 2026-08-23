package com.echoesofthemind.core;

import com.echoesofthemind.GameConstants;
import com.echoesofthemind.audio.AmbientAudio;
import com.echoesofthemind.audio.SfxPlayer;
import com.echoesofthemind.camera.CameraManager;
import com.echoesofthemind.input.InputHandler;
import com.echoesofthemind.interaction.InteractionController;
import com.echoesofthemind.ui.CombinationLockPanel;
import com.echoesofthemind.ui.HudOverlay;
import com.echoesofthemind.world.InteractableBox;
import com.echoesofthemind.world.WorldBuilder;
import javafx.animation.AnimationTimer;
import javafx.geometry.Point3D;
import javafx.scene.PointLight;
import javafx.scene.paint.Color;


public class GameLoop extends AnimationTimer {

    private final CameraManager cameraManager;
    private final InputHandler inputHandler;
    private final InteractionController interaction;
    private final HudOverlay hud;
    private final PointLight flashlight;
    private final WorldBuilder worldBuilder;

    private long lastNanos;
    private boolean introActive = true;
    private boolean ambientWindStarted;

    private final double flashlightBaseR = GameConstants.FLASHLIGHT_R;
    private final double flashlightBaseG = GameConstants.FLASHLIGHT_G;
    private final double flashlightBaseB = GameConstants.FLASHLIGHT_B;

    public GameLoop(
            CameraManager cameraManager,
            InputHandler inputHandler,
            InteractionController interaction,
            HudOverlay hud,
            PointLight flashlight,
            WorldBuilder worldBuilder) {
        this.cameraManager = cameraManager;
        this.inputHandler = inputHandler;
        this.interaction = interaction;
        this.hud = hud;
        this.flashlight = flashlight;
        this.worldBuilder = worldBuilder;

        CombinationLockPanel lockPanel = hud.getCombinationLockPanel();
        lockPanel.setListener(new CombinationLockPanel.Listener() {
            @Override
            public void onSubmit(int code) {
                if (!interaction.submitCombination(code, cameraManager)) {
                    lockPanel.showWrongCode();
                    SfxPlayer.playDoorLockedLimited(
                            GameConstants.WRONG_LOCK_SFX_SECONDS,
                            GameConstants.WRONG_LOCK_SFX_COOLDOWN_MS);
                }
            }

            @Override
            public void onCancel() {
                interaction.closeCombinationPanel();
            }
        });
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

        hud.tickAtmosphereBaseline(nowNanos, deltaSec);
        if (!introActive) {
            double timeSec = nowNanos / 1_000_000_000.0;
            worldBuilder.tickChandelierMicroFlicker(timeSec);
            tickFlashlightMicroFlicker(timeSec);
        }

        if (interaction.isCombinationPanelOpen()) {
            handleCombinationInput();
        } else if (inputHandler.consumeInteractPressed()) {
            if (introActive) {
                introActive = false;
                startAmbientWind();
            } else {
                interaction.handleInteractPress(cameraManager);
            }
        }

        if (!introActive && !ambientWindStarted) {
            startAmbientWind();
        }

        updateHud();
    }

    private void startAmbientWind() {
        if (ambientWindStarted) {
            return;
        }
        ambientWindStarted = true;
        AmbientAudio.startWindLoop();
    }

    private void handleCombinationInput() {
        CombinationLockPanel lockPanel = hud.getCombinationLockPanel();
        if (inputHandler.consumeEscapePressed()) {
            lockPanel.cancel();
            return;
        }
        int digit = inputHandler.consumeDigitPressed();
        if (digit >= 0) {
            lockPanel.appendDigit(digit);
        }
        if (inputHandler.consumeBackspacePressed()) {
            lockPanel.backspace();
        }
        if (inputHandler.consumeEnterPressed()) {
            lockPanel.submit();
        }
    }

    private void syncFlashlight() {
        Point3D forward = cameraManager.getViewDirection();
        double ahead = GameConstants.FLASHLIGHT_FORWARD_OFFSET;
        double down = GameConstants.FLASHLIGHT_DOWN_OFFSET;

        flashlight.setTranslateX(cameraManager.getX() + forward.getX() * ahead);
        flashlight.setTranslateY(cameraManager.getY() - down + forward.getY() * ahead * 0.35);
        flashlight.setTranslateZ(cameraManager.getZ() + forward.getZ() * ahead);

        if (introActive) {
            flashlight.setColor(Color.color(flashlightBaseR, flashlightBaseG, flashlightBaseB));
        }
    }

    private void tickFlashlightMicroFlicker(double timeSec) {
        double amp = GameConstants.FLASHLIGHT_MICRO_FLICKER_AMP;
        double wobble = 1.0
                + amp * (Math.sin(timeSec * 7.3 + 0.4) * 0.55 + Math.sin(timeSec * 19.1) * 0.45);
        flashlight.setColor(Color.color(
                clamp01(flashlightBaseR * wobble),
                clamp01(flashlightBaseG * wobble),
                clamp01(flashlightBaseB * wobble)));
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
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
        if (interaction.isCombinationPanelOpen()) {
            CombinationLockPanel lockPanel = hud.getCombinationLockPanel();
            lockPanel.configure(
                    interaction.getCombinationLockTitle(),
                    interaction.getCombinationLockHint());
            hud.setCombinationLockVisible(true);
        } else {
            hud.setCombinationLockVisible(false);
        }
        if (interaction.isBoxPanelOpen()) {
            hud.setNotePanelDockBottom(true);
            hud.setNotePanelText(interaction.getActiveClueText());
            hud.setNotePanelVisible(true);
        } else if (interaction.isExaminePanelOpen()) {
            hud.setNotePanelDockBottom(false);
            hud.setNotePanelText(interaction.getActiveClueText());
            hud.setNotePanelVisible(true);
        } else if (interaction.isNotePanelOpen()) {
            hud.setNotePanelDockBottom(false);
            hud.setNotePanelText(interaction.getDeskNoteText());
            hud.setNotePanelVisible(true);
        } else {
            hud.setNotePanelVisible(false);
        }

        if (!panelOpen) {
            String transientHint = interaction.getTransientHudMessage();
            if (!transientHint.isEmpty()) {
                hud.setInteractHintText(transientHint);
                hud.setInteractHintVisible(true);
            } else {
                InteractableBox lookedAtBox = interaction.getLookedAtBox(cameraManager);
                if (interaction.canInteractWithNote(cameraManager)
                        || interaction.canInteractWithDoor(cameraManager)
                        || lookedAtBox != null) {
                    hud.setInteractHintText(interaction.getInteractHint(cameraManager, lookedAtBox));
                    hud.setInteractHintVisible(true);
                } else {
                    hud.setInteractHintVisible(false);
                }
            }
        } else {
            hud.setInteractHintVisible(false);
        }
        hud.setPointerLockHintVisible(inputHandler.isPointerLocked() && !panelOpen);
    }
}
