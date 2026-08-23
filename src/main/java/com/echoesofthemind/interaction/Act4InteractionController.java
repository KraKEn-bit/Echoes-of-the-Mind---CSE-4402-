package com.echoesofthemind.interaction;

import com.echoesofthemind.Act2Constants;
import com.echoesofthemind.Act3Constants;
import com.echoesofthemind.Act4Constants;
import com.echoesofthemind.audio.Act3Sfx;
import com.echoesofthemind.audio.Act4Sfx;
import com.echoesofthemind.audio.InstantSfxClip;
import com.echoesofthemind.camera.CameraManager;
import com.echoesofthemind.input.InputHandler;
import com.echoesofthemind.ui.FilmReelOverlay;
import com.echoesofthemind.world.Act4WorldBuilder;
import javafx.geometry.Point3D;

import java.util.function.BiConsumer;
import java.util.List;

/** Act 4 — darkroom return, pour fixer, watch the reel, photo twist finale. */
public class Act4InteractionController {

    private enum Phase {
        ARRIVAL,
        EXPLORING,
        POURING,
        DEVELOPED,
        WATCHING_REEL,
        REEL_WATCHED,
        PHOTO_DISTORTING,
        BLACKOUT,
        JUMPSCARE,
        FINALE
    }

    private final Act4WorldBuilder world;
    private Phase phase = Phase.ARRIVAL;
    private double phaseElapsedSec;
    private double distortElapsedSec;
    private double scareFlinchStrength;
    private double entityPendingVignettePulse;
    private boolean stage1NoteOpen = true;
    private boolean stage2NoteOpen = true;
    private Runnable onPourComplete = () -> { };
    private Runnable onReelWatchComplete = () -> { };
    private Runnable onFinaleBegin = () -> { };
    private Runnable onBlackoutBegin = () -> { };
    private BiConsumer<Double, Double> onBlackoutFlicker = (level, time) -> { };
    private Runnable onBlackoutSilence = () -> { };
    private Runnable onJumpscareReveal = () -> { };
    private Runnable projectorLoopStopper = () -> { };
    private Runnable whisperStopper = () -> { };
    private Runnable blackoutFlickerSfxStopper = () -> { };
    private final InstantSfxClip captureScreamClip;
    private double jumpscareEntityX;
    private double jumpscareEntityZ;
    private boolean blackoutSilenceEntered;

    public Act4InteractionController(Act4WorldBuilder world) {
        this.world = world;
        captureScreamClip = Act3Sfx.prepareAct3Instant(
                Act3Constants.ENTITY_CAPTURE_SCREAM_SFX,
                Act3Constants.ENTITY_CAPTURE_SCREAM_VOLUME);
    }

    public void setOnPourComplete(Runnable onPourComplete) {
        this.onPourComplete = onPourComplete != null ? onPourComplete : () -> { };
    }

    public void setOnReelWatchComplete(Runnable onReelWatchComplete) {
        this.onReelWatchComplete = onReelWatchComplete != null ? onReelWatchComplete : () -> { };
    }

    public void setOnFinaleBegin(Runnable onFinaleBegin) {
        this.onFinaleBegin = onFinaleBegin != null ? onFinaleBegin : () -> { };
    }

    public void setOnBlackoutBegin(Runnable onBlackoutBegin) {
        this.onBlackoutBegin = onBlackoutBegin != null ? onBlackoutBegin : () -> { };
    }

    public void setOnBlackoutFlicker(BiConsumer<Double, Double> onBlackoutFlicker) {
        this.onBlackoutFlicker = onBlackoutFlicker != null ? onBlackoutFlicker : (level, time) -> { };
    }

    public void setOnBlackoutSilence(Runnable onBlackoutSilence) {
        this.onBlackoutSilence = onBlackoutSilence != null ? onBlackoutSilence : () -> { };
    }

    public void setOnJumpscareReveal(Runnable onJumpscareReveal) {
        this.onJumpscareReveal = onJumpscareReveal != null ? onJumpscareReveal : () -> { };
    }

    public void beginArrivalSequence() {
        phase = Phase.ARRIVAL;
        phaseElapsedSec = 0;
        distortElapsedSec = 0;
        scareFlinchStrength = 0.0;
        entityPendingVignettePulse = 0.0;
        stage1NoteOpen = true;
        stage2NoteOpen = true;
        world.setTrayDeveloping(false);
        world.setProjectorGlow(0, 0);
        world.setPhotoDistortProgress(0);
        stopProjectorLoop();
        stopWhisper();
        stopBlackoutFlickerSfx();
    }

    private void stopBlackoutFlickerSfx() {
        blackoutFlickerSfxStopper.run();
        blackoutFlickerSfxStopper = () -> { };
    }

    private void stopProjectorLoop() {
        projectorLoopStopper.run();
        projectorLoopStopper = () -> { };
    }

    private void stopWhisper() {
        whisperStopper.run();
        whisperStopper = () -> { };
    }

    private void startProjectorLoop() {
        stopProjectorLoop();
        projectorLoopStopper = Act4Sfx.playAct4LoopOrFallback(
                Act4Constants.REEL_PROJECTOR_LOOP,
                Act4Constants.REEL_PROJECTOR_LOOP_VOLUME,
                Act4Constants.REEL_PROJECTOR_LOOP_FALLBACK,
                Act4Constants.REEL_PROJECTOR_LOOP_FALLBACK_VOLUME);
    }

    public void tick(CameraManager camera, InputHandler input, FilmReelOverlay filmReel, double deltaSec) {
        phaseElapsedSec += deltaSec;
        switch (phase) {
            case ARRIVAL -> {
                if (phaseElapsedSec >= Act4Constants.ARRIVAL_LOCK_SECONDS) {
                    phase = Phase.EXPLORING;
                    phaseElapsedSec = 0;
                }
            }
            case EXPLORING -> {
                if (input.consumeInteractPressed()) {
                    tryPourFixer(camera);
                }
            }
            case POURING -> {
                double glow = Math.min(0.85, 0.12 + phaseElapsedSec / Act4Constants.POUR_FIXER_SECONDS * 0.78);
                world.setProjectorGlow(glow, phaseElapsedSec);
                if (phaseElapsedSec >= Act4Constants.POUR_FIXER_SECONDS) {
                    phase = Phase.DEVELOPED;
                    phaseElapsedSec = 0;
                    stage1NoteOpen = true;
                    onPourComplete.run();
                }
            }
            case DEVELOPED -> {
                if (input.consumeInteractPressed()) {
                    if (stage1NoteOpen) {
                        stage1NoteOpen = false;
                    } else if (tryWatchReel(camera, filmReel)) {
                        // started playback
                    }
                }
            }
            case WATCHING_REEL -> {
                double glow = Math.min(1.0, phaseElapsedSec / Act4Constants.REEL_PROJECTOR_WARMUP_SECONDS);
                world.setProjectorGlow(glow, phaseElapsedSec);
                if (input.consumeInteractPressed()) {
                    filmReel.skipBeat();
                }
                if (!filmReel.tick(deltaSec)) {
                    finishReelWatch();
                }
            }
            case REEL_WATCHED -> {
                if (input.consumeInteractPressed()) {
                    if (stage2NoteOpen) {
                        stage2NoteOpen = false;
                    } else if (tryExaminePhoto(camera)) {
                        // distortion started
                    }
                }
            }
            case PHOTO_DISTORTING -> tickPhotoDistortion(deltaSec);
            case BLACKOUT -> tickBlackout(camera, deltaSec);
            case JUMPSCARE -> tickJumpscare(camera, deltaSec);
            case FINALE -> { }
        }
    }

    private boolean tryPourFixer(CameraManager camera) {
        if (!canPourFixer(camera)) {
            return false;
        }
        phase = Phase.POURING;
        phaseElapsedSec = 0;
        world.setTrayDeveloping(true);
        Act4Sfx.playAct4(Act4Constants.REEL_PROJECTOR_ON, Act4Constants.REEL_PROJECTOR_ON_VOLUME);
        Act4Sfx.playAct1(Act4Constants.POUR_FIXER_SFX, Act4Constants.POUR_FIXER_SFX_VOLUME);
        startProjectorLoop();
        world.setProjectorGlow(0.1, 0);
        return true;
    }

    private boolean tryWatchReel(CameraManager camera, FilmReelOverlay filmReel) {
        if (!canWatchReel(camera)) {
            return false;
        }
        phase = Phase.WATCHING_REEL;
        phaseElapsedSec = 0;
        startProjectorLoop();
        world.setProjectorGlow(0.55, 0);
        filmReel.begin(
                buildReelFrames(),
                Act4Constants.REEL_PROJECTOR_WARMUP_SECONDS,
                Act4Constants.REEL_TRANSITION_SECONDS,
                this::finishReelWatch,
                () -> Act4Sfx.playAct4(
                        Act4Constants.REEL_SCREEN_CHANGE,
                        Act4Constants.REEL_SCREEN_CHANGE_VOLUME));
        return true;
    }

    private void finishReelWatch() {
        if (phase != Phase.WATCHING_REEL) {
            return;
        }
        world.setProjectorGlow(0, 0);
        stopProjectorLoop();
        world.revealDeskPhoto();
        phase = Phase.REEL_WATCHED;
        phaseElapsedSec = 0;
        stage2NoteOpen = true;
        onReelWatchComplete.run();
    }

    private boolean tryExaminePhoto(CameraManager camera) {
        if (!canExaminePhoto(camera)) {
            return false;
        }
        if (!world.isPhotoDistortReady()) {
            beginBlackout();
            return true;
        }
        phase = Phase.PHOTO_DISTORTING;
        phaseElapsedSec = 0;
        distortElapsedSec = 0;
        world.setPhotoDistortProgress(0);
        stopWhisper();
        whisperStopper = Act4Sfx.playAct4Stretched(
                Act4Constants.ACT4_REVERSE_WHISPER,
                Act4Constants.PHOTO_DISTORT_SECONDS,
                Act4Constants.ACT4_REVERSE_WHISPER_VOLUME);
        return true;
    }

    private void tickPhotoDistortion(double deltaSec) {
        distortElapsedSec += deltaSec;
        double t = distortElapsedSec / Act4Constants.PHOTO_DISTORT_SECONDS;
        if (t >= 1.0) {
            world.setPhotoDistortProgress(1.0);
            beginBlackout();
            return;
        }
        world.setPhotoDistortProgress(easeInSmooth(t));
    }

    private void beginBlackout() {
        if (phase != Phase.PHOTO_DISTORTING && phase != Phase.REEL_WATCHED) {
            return;
        }
        stopWhisper();
        phase = Phase.BLACKOUT;
        phaseElapsedSec = 0;
        blackoutSilenceEntered = false;
        stopBlackoutFlickerSfx();
        blackoutFlickerSfxStopper = Act4Sfx.playAct1Stoppable(
                Act4Constants.BLACKOUT_FLICKER_SFX,
                Act4Constants.BLACKOUT_FLICKER_SFX_VOLUME);
        onBlackoutBegin.run();
    }

    private void tickBlackout(CameraManager camera, double deltaSec) {
        double flickerDur = Act4Constants.BLACKOUT_FLICKER_SECONDS;
        if (phaseElapsedSec < flickerDur) {
            double envelope = 1.0 - (phaseElapsedSec / flickerDur) * 0.88;
            double strobe = Math.sin(phaseElapsedSec * 36.0) * Math.sin(phaseElapsedSec * 16.5);
            double gate = strobe > -0.12 ? 1.0 : 0.06;
            double level = Math.max(0.0, envelope * gate);
            onBlackoutFlicker.accept(level, phaseElapsedSec);
            return;
        }
        if (!blackoutSilenceEntered) {
            blackoutSilenceEntered = true;
            stopBlackoutFlickerSfx();
            onBlackoutSilence.run();
        }
        if (phaseElapsedSec >= flickerDur + Act4Constants.BLACKOUT_SILENCE_SECONDS) {
            beginJumpscare(camera);
        }
    }

    private void beginJumpscare(CameraManager camera) {
        phase = Phase.JUMPSCARE;
        phaseElapsedSec = 0;
        scareFlinchStrength = 1.0;
        entityPendingVignettePulse = Act3Constants.ENTITY_CAPTURE_VIGNETTE_PULSE;

        camera.snapLookAt(
                Act4Constants.DESK_X,
                Act4Constants.ACT4_JUMPSCARE_LOOK_Y,
                Act4Constants.DESK_Z + Act4Constants.DESK_FLASK_Z_OFFSET);
        Point3D view = camera.getViewDirection();
        jumpscareEntityX = camera.getX() + view.getX() * Act4Constants.ACT4_JUMPSCARE_ENTITY_DISTANCE;
        jumpscareEntityZ = camera.getZ() + view.getZ() * Act4Constants.ACT4_JUMPSCARE_ENTITY_DISTANCE;
        applyJumpscareEntityPose(camera);

        fireCaptureScream();
        camera.triggerShake(
                Act3Constants.ENTITY_CAPTURE_FLINCH_SHAKE_INTENSITY,
                Act3Constants.ENTITY_CAPTURE_FLINCH_SHAKE_SECONDS);
        onJumpscareReveal.run();
    }

    private void tickJumpscare(CameraManager camera, double deltaSec) {
        decayScareFlinch(deltaSec);
        camera.snapLookAt(
                Act4Constants.DESK_X,
                Act4Constants.ACT4_JUMPSCARE_LOOK_Y,
                Act4Constants.DESK_Z + Act4Constants.DESK_FLASK_Z_OFFSET);
        applyJumpscareEntityPose(camera);

        if (phaseElapsedSec >= Act4Constants.ACT4_JUMPSCARE_HOLD_SECONDS) {
            beginFinale();
        }
    }

    private void applyJumpscareEntityPose(CameraManager camera) {
        double towardX = camera.getX() - jumpscareEntityX;
        double towardZ = camera.getZ() - jumpscareEntityZ;
        double len = Math.hypot(towardX, towardZ);
        if (len > 1e-6) {
            towardX /= len;
            towardZ /= len;
        } else {
            Point3D view = camera.getViewDirection();
            towardX = view.getX();
            towardZ = view.getZ();
        }
        world.setEntityCapturePose(jumpscareEntityX, jumpscareEntityZ, towardX, towardZ, 1.28);
    }

    private void beginFinale() {
        if (phase != Phase.JUMPSCARE) {
            return;
        }
        world.endEntityCapture();
        phase = Phase.FINALE;
        phaseElapsedSec = 0;
        Act4Sfx.playAct2Audio(Act4Constants.ACT4_FINALE_STING, Act4Constants.ACT4_FINALE_STING_VOLUME);
        onFinaleBegin.run();
    }

    private void fireCaptureScream() {
        if (captureScreamClip != null && captureScreamClip.isReady()) {
            captureScreamClip.fire();
        } else {
            Act3Sfx.playAct3(
                    Act3Constants.ENTITY_CAPTURE_SCREAM_SFX,
                    Act3Constants.ENTITY_CAPTURE_SCREAM_VOLUME);
        }
    }

    private void decayScareFlinch(double deltaSec) {
        if (scareFlinchStrength > 0.0) {
            scareFlinchStrength = Math.max(
                    0.0,
                    scareFlinchStrength - deltaSec * Act2Constants.ENTITY_JUMPSCARE_FLINCH_DECAY_RATE);
        }
    }

    private static List<FilmReelOverlay.Frame> buildReelFrames() {
        return List.of(
                new FilmReelOverlay.Frame(
                        Act4Constants.REEL_FRAME_1_IMAGE,
                        Act4Constants.REEL_FRAME_1_CAPTION,
                        Act4Constants.REEL_FRAME_1_SECONDS),
                new FilmReelOverlay.Frame(
                        Act4Constants.REEL_FRAME_2_IMAGE,
                        Act4Constants.REEL_FRAME_2_CAPTION,
                        Act4Constants.REEL_FRAME_2_SECONDS),
                new FilmReelOverlay.Frame(
                        Act4Constants.REEL_FRAME_3_IMAGE,
                        Act4Constants.REEL_FRAME_3_CAPTION,
                        Act4Constants.REEL_FRAME_3_SECONDS),
                new FilmReelOverlay.Frame(
                        Act4Constants.REEL_FRAME_4_IMAGE,
                        Act4Constants.REEL_FRAME_4_CAPTION,
                        Act4Constants.REEL_FRAME_4_SECONDS));
    }

    public boolean canPourFixer(CameraManager camera) {
        if (phase != Phase.EXPLORING) {
            return false;
        }
        Act4WorldBuilder.DevelopTrayAnchor anchor = world.getDevelopTrayAnchor();
        if (anchor == null) {
            return false;
        }
        return isAimedAt(
                anchor.x(),
                anchor.y(),
                anchor.z(),
                camera,
                Act4Constants.DEVELOP_FLASK_INTERACT_DISTANCE,
                Act4Constants.DEVELOP_FLASK_INTERACT_LOOK_DOT);
    }

    public boolean canWatchReel(CameraManager camera) {
        if (phase != Phase.DEVELOPED || stage1NoteOpen) {
            return false;
        }
        Act4WorldBuilder.FilmReelAnchor anchor = world.getFilmReelAnchor();
        if (anchor == null) {
            return false;
        }
        return isAimedAt(
                anchor.x(),
                anchor.y(),
                anchor.z(),
                camera,
                Act4Constants.REEL_INTERACT_DISTANCE,
                Act4Constants.REEL_INTERACT_LOOK_DOT);
    }

    public boolean canExaminePhoto(CameraManager camera) {
        if (phase != Phase.REEL_WATCHED || stage2NoteOpen) {
            return false;
        }
        Act4WorldBuilder.DeskPhotoAnchor anchor = world.getDeskPhotoAnchor();
        if (anchor == null) {
            return false;
        }
        return isAimedAt(
                anchor.x(),
                anchor.y(),
                anchor.z(),
                camera,
                Act4Constants.DESK_PHOTO_INTERACT_DISTANCE,
                Act4Constants.DESK_PHOTO_INTERACT_LOOK_DOT);
    }

    public boolean isMovementBlocked() {
        return phase == Phase.ARRIVAL
                || phase == Phase.POURING
                || phase == Phase.WATCHING_REEL
                || phase == Phase.PHOTO_DISTORTING
                || phase == Phase.BLACKOUT
                || phase == Phase.JUMPSCARE;
    }

    public boolean isLookBlocked() {
        return phase == Phase.JUMPSCARE;
    }

    public boolean isInArrivalPhase() {
        return phase == Phase.ARRIVAL;
    }

    public boolean isPouringFixer() {
        return phase == Phase.POURING;
    }

    public boolean isDeveloped() {
        return phase == Phase.DEVELOPED
                || phase == Phase.WATCHING_REEL
                || phase == Phase.REEL_WATCHED
                || phase == Phase.PHOTO_DISTORTING
                || phase == Phase.BLACKOUT
                || phase == Phase.JUMPSCARE
                || phase == Phase.FINALE;
    }

    public boolean isStage1NoteOpen() {
        return phase == Phase.DEVELOPED && stage1NoteOpen;
    }

    public boolean isStage2NoteOpen() {
        return phase == Phase.REEL_WATCHED && stage2NoteOpen;
    }

    public boolean isWatchingReel() {
        return phase == Phase.WATCHING_REEL;
    }

    public boolean isReelWatched() {
        return phase == Phase.REEL_WATCHED;
    }

    public boolean isPhotoDistorting() {
        return phase == Phase.PHOTO_DISTORTING;
    }

    public boolean isBlackout() {
        return phase == Phase.BLACKOUT;
    }

    public boolean isBlackoutSilent() {
        return phase == Phase.BLACKOUT && blackoutSilenceEntered;
    }

    public boolean isJumpscare() {
        return phase == Phase.JUMPSCARE;
    }

    public boolean isFinale() {
        return phase == Phase.FINALE;
    }

    public double getScareFlinchStrength() {
        return scareFlinchStrength;
    }

    public double consumeEntityVignettePulse() {
        double pulse = entityPendingVignettePulse;
        entityPendingVignettePulse = 0.0;
        return pulse;
    }

    public double getAtmospherePressure() {
        return switch (phase) {
            case ARRIVAL, POURING -> 1.06;
            case EXPLORING -> 1.02;
            case DEVELOPED -> 1.0;
            case WATCHING_REEL -> 1.14;
            case REEL_WATCHED -> 1.08;
            case PHOTO_DISTORTING -> 1.22;
            case BLACKOUT -> blackoutSilenceEntered ? 1.42 : 1.22;
            case JUMPSCARE -> Act3Constants.ENTITY_CAPTURE_ATMOSPHERE_PRESSURE;
            case FINALE -> 1.1;
        };
    }

    private static double easeInSmooth(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    private static boolean isAimedAt(
            double targetX,
            double targetY,
            double targetZ,
            CameraManager camera,
            double maxDistance,
            double minLookDot) {
        double dx = targetX - camera.getX();
        double dy = targetY - camera.getY();
        double dz = targetZ - camera.getZ();
        double distSq = dx * dx + dy * dy + dz * dz;
        if (distSq > maxDistance * maxDistance) {
            return false;
        }

        Point3D view = camera.getViewDirection();
        double dist = Math.sqrt(distSq);
        if (dist < 1e-6) {
            return true;
        }
        Point3D toTarget = new Point3D(dx / dist, dy / dist, dz / dist);
        return view.dotProduct(toTarget) >= minLookDot;
    }
}
