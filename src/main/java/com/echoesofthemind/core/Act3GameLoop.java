package com.echoesofthemind.core;

import com.echoesofthemind.Act3Constants;
import com.echoesofthemind.GameConstants;
import com.echoesofthemind.camera.CameraManager;
import com.echoesofthemind.input.InputHandler;
import com.echoesofthemind.interaction.Act3InteractionController;
import com.echoesofthemind.ui.HudOverlay;
import javafx.animation.AnimationTimer;
import javafx.geometry.Point3D;
import javafx.scene.PointLight;
import javafx.scene.paint.Color;

/** Act 3 explore loop — entry reveal, torch death, then pitch-black exploration. */
public class Act3GameLoop extends AnimationTimer {

    private final CameraManager camera;
    private final InputHandler input;
    private final HudOverlay hud;
    private final PointLight flashlight;
    private final Act3InteractionController interaction;

    private long lastNanos;
    private long hintUntilMs;
    private String hintText = "";
    private boolean escapeEndScreenVisible;
    private Runnable onRetry = () -> { };

    private final double flashlightBaseR = Act3Constants.FLASHLIGHT_R;
    private final double flashlightBaseG = Act3Constants.FLASHLIGHT_G;
    private final double flashlightBaseB = Act3Constants.FLASHLIGHT_B;

    public Act3GameLoop(
            CameraManager camera,
            InputHandler input,
            HudOverlay hud,
            PointLight flashlight,
            Act3InteractionController interaction) {
        this.camera = camera;
        this.input = input;
        this.hud = hud;
        this.flashlight = flashlight;
        this.interaction = interaction;
        interaction.setOnFixerPickedUp(() -> showTransientHint(
                Act3Constants.FIXER_GOT_HINT_MS,
                Act3Constants.FIXER_GOT_HINT));
    }

    public void beginEntrySequence() {
        hintText = "";
        hintUntilMs = 0;
        interaction.beginEntrySequence();
    }

    public void showTransientHint(long durationMs, String text) {
        hintUntilMs = System.currentTimeMillis() + durationMs;
        hintText = text;
    }

    public void clearTransientHint() {
        hintUntilMs = 0;
        hintText = "";
    }

    public void setOnRetryAfterDeath(Runnable onRetry) {
        this.onRetry = onRetry != null ? onRetry : () -> { };
    }

    public void setEscapeEndScreenVisible(boolean visible) {
        this.escapeEndScreenVisible = visible;
    }

    @Override
    public void handle(long nowNanos) {
        if (lastNanos == 0) {
            lastNanos = nowNanos;
            return;
        }
        double deltaSec = (nowNanos - lastNanos) / 1_000_000_000.0;
        lastNanos = nowNanos;

        if (!interaction.isMovementBlocked()) {
            double step = GameConstants.MOVE_SPEED * deltaSec;
            if (input.isForward()) {
                camera.moveForward(step);
            }
            if (input.isBackward()) {
                camera.moveBackward(step);
            }
            if (input.isStrafeLeft()) {
                camera.strafeLeft(step);
            }
            if (input.isStrafeRight()) {
                camera.strafeRight(step);
            }
        }

        if (!interaction.isLookBlocked()) {
            input.pollMouseLook();
            camera.applyMouseLook(input.consumeMouseDeltaX(), input.consumeMouseDeltaY());
        } else {
            input.releasePointerLock();
        }

        if (interaction.isInDarkPhase()
                && !interaction.isMovementBlocked()
                && input.consumeThrowPressed()) {
            interaction.tryThrowGlowstick(camera);
        }

        interaction.tick(camera, input, deltaSec);

        camera.tickShake(deltaSec);
        syncFlashlight(nowNanos / 1_000_000_000.0);
        hud.tickAtmosphere(
                nowNanos,
                deltaSec,
                interaction.getAtmospherePressure(),
                Act3Constants.FILM_GRAIN_SCALE,
                interaction.consumeEntityVignettePulse(),
                interaction.getScareFlinchStrength(),
                0.0);
        updateHud();

        if ((interaction.isPlayerDead() && hud.isGameOverVisible() || escapeEndScreenVisible)
                && input.consumeRetryPressed()) {
            onRetry.run();
        }
    }

    private void syncFlashlight(double timeSec) {
        if (!interaction.isFlashlightAllowed()) {
            flashlight.setLightOn(false);
            return;
        }

        double level = interaction.getTorchBrightnessMultiplier();
        if (level <= 0.001) {
            flashlight.setLightOn(false);
            return;
        }

        flashlight.setLightOn(true);
        Point3D forward = camera.getViewDirection();
        double ahead = GameConstants.FLASHLIGHT_FORWARD_OFFSET;
        double down = GameConstants.FLASHLIGHT_DOWN_OFFSET;
        flashlight.setTranslateX(camera.getX() + forward.getX() * ahead);
        flashlight.setTranslateY(camera.getY() - down + forward.getY() * ahead * 0.35);
        flashlight.setTranslateZ(camera.getZ() + forward.getZ() * ahead);

        if (!interaction.isInTorchDyingPhase()) {
            double wobble = 1.0
                    + Act3Constants.FLASHLIGHT_MICRO_FLICKER_AMP
                            * (Math.sin(timeSec * 7.3 + 0.4) * 0.55 + Math.sin(timeSec * 19.1) * 0.45);
            level *= wobble;
        }

        flashlight.setColor(Color.color(
                clamp01(flashlightBaseR * level),
                clamp01(flashlightBaseG * level),
                clamp01(flashlightBaseB * level)));
    }

    private void updateHud() {
        hud.setIntroVisible(false);
        if (!interaction.isPlayerDead()) {
            hud.setGameOverVisible(false);
        }
        hud.setNotePanelVisible(false);
        hud.setCombinationLockVisible(false);
        hud.setNotePanelDockBottom(false);

        if (interaction.isInRevealPhase()) {
            hud.setNotePanelDockBottom(true);
            hud.setNotePanelText(interaction.getFrightRevealText());
            hud.setNotePanelVisible(true);
            hud.setInteractHintVisible(false);
            hud.setGlowstickCounterVisible(false);
        } else if (interaction.isPlayerDead()) {
            hud.setInteractHintVisible(false);
            hud.setGlowstickCounterVisible(false);
            hud.setNotePanelVisible(false);
        } else if (escapeEndScreenVisible && interaction.hasEscaped()) {
            hud.setNotePanelVisible(true);
            hud.setInteractHintText(Act3Constants.ACT3_RETRY_HINT);
            hud.setInteractHintVisible(true);
            hud.setGlowstickCounterVisible(false);
        } else if (interaction.hasEscaped()) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintVisible(false);
            hud.setGlowstickCounterVisible(false);
        } else if (interaction.isInCaptureHold()) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintVisible(false);
            hud.setGlowstickCounterVisible(false);
        } else if (interaction.isInTorchDyingPhase()) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintVisible(false);
            hud.setGlowstickCounterVisible(false);
        } else if (interaction.isInDoorSlamPhase()) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintVisible(false);
            hud.setGlowstickCounterVisible(false);
        } else if (interaction.isInDarkPhase()) {
            hud.setGlowstickCounterVisible(true);
            hud.setGlowstickStatus(interaction.hasGlowstickLightInFlight()
                    ? "Glowsticks: lit"
                    : "Glowsticks: ready");
            if (System.currentTimeMillis() < hintUntilMs && !hintText.isEmpty()) {
                hud.setInteractHintText(hintText);
            } else if (interaction.canEscapeThroughDoor(camera)) {
                hud.setInteractHintText(Act3Constants.ENTRANCE_DOOR_ESCAPE_HINT);
            } else if (interaction.hasFixerBottle() && interaction.isNearEntranceDoor(camera)) {
                hud.setInteractHintText(Act3Constants.ENTRANCE_DOOR_NEAR_HINT);
            } else if (interaction.hasFixerBottle()) {
                hud.setInteractHintText(Act3Constants.ENTRANCE_DOOR_RETURN_HINT);
            } else if (interaction.canPickupFixer(camera)) {
                hud.setInteractHintText(Act3Constants.FIXER_PICKUP_HINT);
            } else if (interaction.isEntityNearPlayer(camera)) {
                hud.setInteractHintText(Act3Constants.ENTITY_NEAR_HINT);
            } else {
                hud.setInteractHintText(Act3Constants.DARK_HINT);
            }
            hud.setInteractHintVisible(true);
        } else if (System.currentTimeMillis() < hintUntilMs && !hintText.isEmpty()) {
            hud.setInteractHintText(hintText);
            hud.setInteractHintVisible(true);
            hud.setGlowstickCounterVisible(false);
        } else {
            hud.setInteractHintVisible(false);
            hud.setGlowstickCounterVisible(false);
        }

        hud.setPointerLockHintVisible(input.isPointerLocked());
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
