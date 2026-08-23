package com.echoesofthemind.core;

import com.echoesofthemind.Act4Constants;
import com.echoesofthemind.GameConstants;
import com.echoesofthemind.camera.CameraManager;
import com.echoesofthemind.input.InputHandler;
import com.echoesofthemind.interaction.Act4InteractionController;
import com.echoesofthemind.ui.FilmReelOverlay;
import com.echoesofthemind.ui.HudOverlay;
import javafx.animation.AnimationTimer;

/** Act 4 loop — darkroom return through the photo twist finale. */
public class Act4GameLoop extends AnimationTimer {

    /** Scene hooks for the blackout → jumpscare → end-card sequence. */
    public interface FinaleHost {
        void beginBlackout();

        void tickBlackoutFlicker(double level, double flickerTimeSec);

        void enterBlackoutSilence();

        void revealJumpscare();

        void beginFinaleCard(Runnable whenReadyForReveal);
    }

    private final CameraManager camera;
    private final InputHandler input;
    private final HudOverlay hud;
    private final Act4InteractionController interaction;
    private final FilmReelOverlay filmReel;
    private Runnable onRetry = () -> { };
    private FinaleHost finaleHost = new FinaleHost() {
        @Override
        public void beginBlackout() {
        }

        @Override
        public void tickBlackoutFlicker(double level, double flickerTimeSec) {
        }

        @Override
        public void enterBlackoutSilence() {
        }

        @Override
        public void revealJumpscare() {
        }

        @Override
        public void beginFinaleCard(Runnable whenReadyForReveal) {
            if (whenReadyForReveal != null) {
                whenReadyForReveal.run();
            }
        }
    };

    private long lastNanos;
    private long hintUntilMs;
    private String hintText = "";

    public Act4GameLoop(
            CameraManager camera,
            InputHandler input,
            HudOverlay hud,
            Act4InteractionController interaction) {
        this.camera = camera;
        this.input = input;
        this.hud = hud;
        this.interaction = interaction;
        this.filmReel = hud.getFilmReelOverlay();
        interaction.setOnPourComplete(this::showStage1Complete);
        interaction.setOnReelWatchComplete(this::showStage2Complete);
        interaction.setOnBlackoutBegin(finaleHost::beginBlackout);
        interaction.setOnBlackoutFlicker(finaleHost::tickBlackoutFlicker);
        interaction.setOnBlackoutSilence(finaleHost::enterBlackoutSilence);
        interaction.setOnJumpscareReveal(finaleHost::revealJumpscare);
        interaction.setOnFinaleBegin(this::showFinale);
    }

    public void setFinaleHost(FinaleHost finaleHost) {
        this.finaleHost = finaleHost != null ? finaleHost : this.finaleHost;
        interaction.setOnBlackoutBegin(this.finaleHost::beginBlackout);
        interaction.setOnBlackoutFlicker(this.finaleHost::tickBlackoutFlicker);
        interaction.setOnBlackoutSilence(this.finaleHost::enterBlackoutSilence);
        interaction.setOnJumpscareReveal(this.finaleHost::revealJumpscare);
    }

    public void setOnRetry(Runnable onRetry) {
        this.onRetry = onRetry != null ? onRetry : () -> { };
    }

    public void beginArrivalSequence() {
        hintText = Act4Constants.ARRIVAL_HINT;
        hintUntilMs = System.currentTimeMillis() + Act4Constants.ARRIVAL_HINT_MS;
        interaction.beginArrivalSequence();
    }

    public void showTransientHint(long durationMs, String text) {
        hintUntilMs = System.currentTimeMillis() + durationMs;
        hintText = text;
    }

    private void showStage1Complete() {
        showTransientHint(Act4Constants.POUR_FIXER_GOT_HINT_MS, Act4Constants.POUR_FIXER_GOT_HINT);
        hud.setNotePanelDockBottom(false);
        hud.setNotePanelText(Act4Constants.STAGE1_COMPLETE_MESSAGE);
        hud.setNotePanelVisible(true);
    }

    private void showStage2Complete() {
        hud.setNotePanelDockBottom(false);
        hud.setNotePanelText(Act4Constants.STAGE2_COMPLETE_MESSAGE);
        hud.setNotePanelVisible(true);
    }

    private void showFinale() {
        input.releasePointerLock();
        hud.prepareAct4Finale();
        hud.setInteractHintVisible(false);
        finaleHost.beginFinaleCard(hud::beginAct4FinaleReveal);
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

        interaction.tick(camera, input, filmReel, deltaSec);
        camera.tickShake(deltaSec);
        if (hud.isAct4FinaleActive()) {
            hud.tickAct4Finale(deltaSec);
        }

        if (hud.isAct4FinaleRetryVisible() && input.consumeRetryPressed()) {
            onRetry.run();
        }

        double vignettePulse = interaction.isPhotoDistorting() ? 0.55 : 0.72;
        if (interaction.isWatchingReel()) {
            vignettePulse = 0.42;
        } else if (interaction.isBlackout()) {
            vignettePulse = 1.0;
        } else if (interaction.isJumpscare()) {
            vignettePulse = interaction.consumeEntityVignettePulse();
        } else if (interaction.isFinale() || hud.isAct4FinaleActive()) {
            vignettePulse = 0.88;
        }
        double grainBoost = interaction.isPhotoDistorting() ? 0.18 : 0.0;
        if (interaction.isBlackout()) {
            grainBoost = interaction.isBlackoutSilent() ? 0.34 : 0.18;
        } else if (interaction.isFinale() || hud.isAct4FinaleActive()) {
            grainBoost = 0.14;
        }
        hud.tickAtmosphere(
                nowNanos,
                deltaSec,
                interaction.getAtmospherePressure(),
                vignettePulse,
                grainBoost,
                interaction.getScareFlinchStrength(),
                0.0);
        updateHud();
    }

    private void updateHud() {
        hud.setIntroVisible(false);
        hud.setGameOverVisible(false);
        hud.setCombinationLockVisible(false);
        hud.setGlowstickCounterVisible(false);

        if (interaction.isFinale() || hud.isAct4FinaleActive()) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintVisible(false);
        } else if (interaction.isJumpscare() || interaction.isBlackout()) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintVisible(false);
        } else if (interaction.isPhotoDistorting()) {
            hud.setNotePanelVisible(false);
            if (System.currentTimeMillis() < hintUntilMs && !hintText.isEmpty()) {
                hud.setInteractHintText(hintText);
                hud.setInteractHintVisible(true);
            } else {
                hud.setInteractHintText(Act4Constants.PHOTO_DISTORT_HINT);
                hud.setInteractHintVisible(true);
            }
        } else if (interaction.isWatchingReel()) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintVisible(false);
        } else if (interaction.isReelWatched()) {
            hud.setNotePanelVisible(interaction.isStage2NoteOpen());
            if (interaction.isStage2NoteOpen()) {
                hud.setInteractHintText("[ E ] Close");
                hud.setInteractHintVisible(true);
            } else if (interaction.canExaminePhoto(camera)) {
                hud.setInteractHintText(Act4Constants.EXAMINE_PHOTO_HINT);
                hud.setInteractHintVisible(true);
            } else {
                hud.setInteractHintVisible(false);
            }
        } else if (interaction.isDeveloped()) {
            hud.setNotePanelVisible(interaction.isStage1NoteOpen());
            if (interaction.isStage1NoteOpen()) {
                hud.setInteractHintText("[ E ] Close");
                hud.setInteractHintVisible(true);
            } else if (interaction.canWatchReel(camera)) {
                hud.setInteractHintText(Act4Constants.WATCH_REEL_HINT);
                hud.setInteractHintVisible(true);
            } else if (System.currentTimeMillis() < hintUntilMs && !hintText.isEmpty()) {
                hud.setInteractHintText(hintText);
                hud.setInteractHintVisible(true);
            } else {
                hud.setInteractHintVisible(false);
            }
        } else if (interaction.isPouringFixer()) {
            hud.setNotePanelVisible(false);
            hud.setInteractHintVisible(false);
        } else if (interaction.isInArrivalPhase()) {
            hud.setNotePanelVisible(false);
            if (System.currentTimeMillis() < hintUntilMs && !hintText.isEmpty()) {
                hud.setInteractHintText(hintText);
                hud.setInteractHintVisible(true);
            } else {
                hud.setInteractHintVisible(false);
            }
        } else {
            hud.setNotePanelVisible(false);
            if (interaction.canPourFixer(camera)) {
                hud.setInteractHintText(Act4Constants.POUR_FIXER_HINT);
                hud.setInteractHintVisible(true);
            } else if (System.currentTimeMillis() < hintUntilMs && !hintText.isEmpty()) {
                hud.setInteractHintText(hintText);
                hud.setInteractHintVisible(true);
            } else {
                hud.setInteractHintVisible(false);
            }
        }

        hud.setPointerLockHintVisible(input.isPointerLocked() && !interaction.isLookBlocked());
    }
}
