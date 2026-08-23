package com.echoesofthemind.core;

import com.echoesofthemind.Act2Constants;
import com.echoesofthemind.GameConstants;
import com.echoesofthemind.camera.CameraManager;
import com.echoesofthemind.input.InputHandler;
import com.echoesofthemind.interaction.Act2InteractionController;
import com.echoesofthemind.ui.CombinationLockPanel;
import com.echoesofthemind.ui.HudOverlay;
import javafx.animation.AnimationTimer;
import javafx.geometry.Point3D;
import javafx.scene.PointLight;
import javafx.scene.paint.Color;

/** Act 2 explore loop — movement, torch, atmosphere, photo interaction. */
public class Act2GameLoop extends AnimationTimer {

    private final CameraManager camera;
    private final InputHandler input;
    private final HudOverlay hud;
    private final PointLight flashlight;
    private final Act2InteractionController interaction;

    private long lastNanos;
    private long entryHintUntilMs;

    private final double flashlightBaseR = Act2Constants.FLASHLIGHT_R;
    private final double flashlightBaseG = Act2Constants.FLASHLIGHT_G;
    private final double flashlightBaseB = Act2Constants.FLASHLIGHT_B;

    public Act2GameLoop(
            CameraManager camera,
            InputHandler input,
            HudOverlay hud,
            PointLight flashlight,
            Act2InteractionController interaction) {
        this.camera = camera;
        this.input = input;
        this.hud = hud;
        this.flashlight = flashlight;
        this.interaction = interaction;

        CombinationLockPanel lockPanel = hud.getCombinationLockPanel();
        lockPanel.setListener(new CombinationLockPanel.Listener() {
            @Override
            public void onSubmit(int code) {
                if (!interaction.submitCombination(code)) {
                    lockPanel.showWrongCode();
                }
            }

            @Override
            public void onCancel() {
                interaction.closeCombinationPanel();
            }
        });
    }

    public void showEntryHint() {
        showTransientHint(Act2Constants.ENTRY_HINT_MS, "It's colder out here. There's no going back.");
    }

    public void showTransientHint(long durationMs, String text) {
        entryHintUntilMs = System.currentTimeMillis() + durationMs;
        entryHintText = text;
    }

    private String entryHintText = "";

    @Override
    public void handle(long nowNanos) {
        if (lastNanos == 0) {
            lastNanos = nowNanos;
            return;
        }
        double deltaSec = (nowNanos - lastNanos) / 1_000_000_000.0;
        lastNanos = nowNanos;

        double timeScale = interaction.getTimeScale();
        double scaledDelta = deltaSec * timeScale;
        boolean movementBlocked = interaction.isMovementBlocked();
        boolean lookBlocked = interaction.isUiBlocking() && !interaction.isCombinationPanelOpen();

        if (!lookBlocked) {
            input.pollMouseLook();
            camera.applyMouseLook(input.consumeMouseDeltaX(), input.consumeMouseDeltaY());
        }

        if (!movementBlocked) {
            double step = GameConstants.MOVE_SPEED * scaledDelta;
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

        if (interaction.isCombinationPanelOpen()) {
            handleCombinationInput();
        } else {
            interaction.tick(camera, input, deltaSec);
        }

        syncFlashlight();
        camera.tickShake(deltaSec);
        if (!Act2Constants.PLACEMENT_DEBUG_LIGHT) {
            tickFlashlightMicroFlicker(nowNanos / 1_000_000_000.0);
            hud.tickAtmosphere(
                    nowNanos,
                    deltaSec,
                    interaction.getEntityAtmospherePressure(),
                    interaction.consumeEntityVignettePulse(),
                    interaction.getScareFlinchStrength(),
                    interaction.consumeChaseVignettePulse());
        } else {
            flashlight.setColor(Color.color(flashlightBaseR, flashlightBaseG, flashlightBaseB));
        }
        updateHud();
    }

    private void handleCombinationInput() {
        CombinationLockPanel lockPanel = hud.getCombinationLockPanel();
        if (input.consumeEscapePressed()) {
            lockPanel.cancel();
            return;
        }
        int digit = input.consumeDigitPressed();
        if (digit >= 0) {
            lockPanel.appendDigit(digit);
        }
        if (input.consumeBackspacePressed()) {
            lockPanel.backspace();
        }
        if (input.consumeEnterPressed()) {
            lockPanel.submit();
        }
    }

    private void syncFlashlight() {
        Point3D forward = camera.getViewDirection();
        double ahead = GameConstants.FLASHLIGHT_FORWARD_OFFSET;
        double down = GameConstants.FLASHLIGHT_DOWN_OFFSET;
        flashlight.setTranslateX(camera.getX() + forward.getX() * ahead);
        flashlight.setTranslateY(camera.getY() - down + forward.getY() * ahead * 0.35);
        flashlight.setTranslateZ(camera.getZ() + forward.getZ() * ahead);
    }

    private void tickFlashlightMicroFlicker(double timeSec) {
        double torchMultiplier = interaction.getEntityTorchFlashMultiplier();
        if (torchMultiplier > 1.05 || interaction.isEntityJumpscarePass()) {
            double base = interaction.isEntityJumpscarePass()
                    ? Act2Constants.ENTITY_JUMPSCARE_PASS_TORCH_MULTIPLIER
                    : 1.0;
            double flash = Math.max(base, torchMultiplier);
            flashlight.setColor(Color.color(
                    clamp01(flashlightBaseR * flash),
                    clamp01(flashlightBaseG * flash),
                    clamp01(flashlightBaseB * flash * 0.96)));
            return;
        }
        double amp = interaction.isChaseIntense() || interaction.isEntityJumpscareIntense()
                ? GameConstants.FLASHLIGHT_MICRO_FLICKER_AMP * 2.4
                : GameConstants.FLASHLIGHT_MICRO_FLICKER_AMP;
        double wobble = 1.0
                + amp * (Math.sin(timeSec * 7.3 + 0.4) * 0.55 + Math.sin(timeSec * 19.1) * 0.45);
        flashlight.setColor(Color.color(
                clamp01(flashlightBaseR * wobble),
                clamp01(flashlightBaseG * wobble),
                clamp01(flashlightBaseB * wobble)));
    }

    private void updateHud() {
        hud.setIntroVisible(false);
        hud.setNotePanelDockBottom(false);

        if (interaction.isCombinationPanelOpen()) {
            CombinationLockPanel lockPanel = hud.getCombinationLockPanel();
            lockPanel.configure(
                    interaction.getCombinationLockTitle(),
                    interaction.getCombinationLockHint());
            hud.setCombinationLockVisible(true);
            hud.setNotePanelVisible(false);
            hud.setInteractHintVisible(false);
        } else {
            hud.setCombinationLockVisible(false);
        }

        if (Act2Constants.PLACEMENT_DEBUG_LIGHT) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintText("[ Placement debug light ]  Walk the room — tell me what to move.");
            hud.setInteractHintVisible(true);
        } else if (interaction.isStoryOpen()) {
            hud.setNotePanelText(interaction.getStoryText());
            hud.setNotePanelVisible(true);
            hud.setInteractHintText("[ E ] Close");
            hud.setInteractHintVisible(true);
        } else if (interaction.canShowRadioOffHint()) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintText("[ E ] Turn off radio");
            hud.setInteractHintVisible(true);
        } else if (interaction.canShowTvOffHint()) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintText("[ E ] Turn off TV");
            hud.setInteractHintVisible(true);
        } else if (interaction.canShowPhotoHint(camera)) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintText("[ E ] Read photograph");
            hud.setInteractHintVisible(true);
        } else if (interaction.canShowRadioHint(camera)) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintText("[ E ] Tune radio");
            hud.setInteractHintVisible(true);
        } else if (interaction.canShowTvHint(camera)) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintText("[ E ] Turn on TV");
            hud.setInteractHintVisible(true);
        } else if (interaction.canShowClockHint(camera)) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintText("[ E ] Inspect clock");
            hud.setInteractHintVisible(true);
        } else if (interaction.canShowLampHint(camera)) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintText("[ E ] Touch lamp");
            hud.setInteractHintVisible(true);
        } else if (interaction.canShowChestHint(camera)) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintText(interaction.getChestHintText());
            hud.setInteractHintVisible(true);
        } else if (interaction.getEntityJumpscareHudHint() != null) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintText(interaction.getEntityJumpscareHudHint());
            hud.setInteractHintVisible(true);
        } else if (interaction.getChaseHudHint() != null) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintText(interaction.getChaseHudHint());
            hud.setInteractHintVisible(true);
        } else if (interaction.canShowStorehouseDoorHint(camera)) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintText("[ E ] Unlock storehouse door");
            hud.setInteractHintVisible(true);
        } else if (System.currentTimeMillis() < entryHintUntilMs) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintText(entryHintText);
            hud.setInteractHintVisible(true);
        } else {
            hud.setNotePanelVisible(false);
            hud.setInteractHintVisible(false);
        }

        hud.setPointerLockHintVisible(input.isPointerLocked() && !interaction.isStoryOpen());
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
