package com.echoesofthemind.interaction;

import com.echoesofthemind.Act2Constants;
import com.echoesofthemind.audio.Act2Sfx;
import com.echoesofthemind.audio.AmbientAudio;
import com.echoesofthemind.audio.SfxPlayer;
import com.echoesofthemind.camera.CameraManager;
import com.echoesofthemind.input.InputHandler;
import com.echoesofthemind.world.Act2WorldBuilder;
import com.echoesofthemind.world.Act2WorldBuilder.ChestAnchor;
import com.echoesofthemind.world.Act2WorldBuilder.ClockAnchor;
import com.echoesofthemind.world.Act2WorldBuilder.DeskPhotoAnchor;
import com.echoesofthemind.world.Act2WorldBuilder.LampAnchor;
import com.echoesofthemind.world.Act2WorldBuilder.RadioAnchor;
import com.echoesofthemind.world.Act2WorldBuilder.StorehouseDoorAnchor;
import com.echoesofthemind.world.Act2WorldBuilder.TvAnchor;
import javafx.geometry.Point3D;

/**
 * Act 2 interactables — photo, TV, clock, lamps, chest, and radio clips across separate visits.
 */
public class Act2InteractionController {

    private enum PhotoState {
        IDLE,
        READING,
        DISTORTING,
        DONE
    }

    private enum RadioState {
        IDLE,
        PLAYING,
        ALL_CLIPS_PLAYED
    }

    private enum TvState {
        IDLE,
        STATIC,
        DONE
    }

    private enum ClockState {
        IDLE,
        SPINNING,
        READING,
        DONE
    }

    private enum ChestState {
        IDLE,
        LOCKED_NOTE,
        REWARD_NOTE,
        DONE
    }

    private enum ChaseState {
        IDLE,
        FOOTSTEPS,
        BREATHING,
        INTENSE,
        WHISPER,
        DONE
    }

    private enum StorehouseDoorState {
        WAITING,
        READY,
        OPENED
    }

    private enum EntityJumpscareState {
        IDLE,
        BUILDUP,
        HOLD,
        FLEE,
        AFTERMATH,
        DONE
    }

    private record RadioClip(String filename, double volume, boolean loop) {
    }

    private static final RadioClip[] RADIO_CLIPS = {
            new RadioClip(Act2Constants.RADIO_CLIP_1_SFX, Act2Constants.RADIO_CLIP_1_VOLUME, false),
            new RadioClip(Act2Constants.RADIO_CLIP_2_SFX, Act2Constants.RADIO_CLIP_2_VOLUME, true),
            new RadioClip(Act2Constants.RADIO_CREEPY_SFX, Act2Constants.RADIO_CREEPY_VOLUME, true),
    };

    private final Act2WorldBuilder world;
    private final DeskPhotoAnchor photoAnchor;
    private final RadioAnchor radioAnchor;
    private final TvAnchor tvAnchor;
    private final ClockAnchor clockAnchor;
    private final LampAnchor lamp1Anchor;
    private final LampAnchor lamp2Anchor;
    private final ChestAnchor chestAnchor;
    private final StorehouseDoorAnchor storehouseDoorAnchor;

    private PhotoState photoState = PhotoState.IDLE;
    private RadioState radioState = RadioState.IDLE;
    private TvState tvState = TvState.IDLE;
    private ClockState clockState = ClockState.IDLE;
    private ChestState chestState = ChestState.IDLE;
    private ChaseState chaseState = ChaseState.IDLE;
    private StorehouseDoorState storehouseDoorState = StorehouseDoorState.WAITING;
    private EntityJumpscareState entityJumpscareState = EntityJumpscareState.IDLE;
    private int radioClipsPlayed;
    private int flickeringLamp;
    private boolean combinationPanelOpen;
    private boolean hasStorehouseKey;
    private boolean entityJumpscareTriggered;
    private boolean entityBreathingActive;
    private boolean ambientFadeActive;
    private double scareFlinchStrength;
    private double entityPendingVignettePulse;
    private double chasePendingVignettePulse;
    private double entityBreathingElapsedSec;
    private double chasePhaseElapsedSec;
    private double entityPhaseElapsedSec;
    private double entityStartX;
    private double entityStartZ;
    private double entityHoldX;
    private double entityHoldZ;
    private double entityEndX;
    private double entityEndZ;
    private double entityPassYaw;
    private Runnable chaseFootstepsStopper = () -> { };
    private Runnable chaseBreathingStopper = () -> { };
    private Runnable chaseRumbleStopper = () -> { };
    private Runnable entityBreathingStopper = () -> { };
    private SfxPlayer.ControllableLoop entityBreathingLoop;
    private SfxPlayer.TimedScareTrack entityScareTrack;
    private Runnable onStorehouseExit = () -> { };
    private double distortElapsedSec;
    private double radioClipElapsedSec;
    private boolean radioClipLooping;
    private double tvStaticElapsedSec;
    private double clockSpinElapsedSec;
    private double lampFlickerElapsedSec;
    private Runnable radioLoopStopper = () -> { };
    private Runnable tvStaticStopper = () -> { };
    private Runnable clockTickStopper = () -> { };
    private Runnable lampBuzzStopper = () -> { };

    public Act2InteractionController(Act2WorldBuilder world) {
        this.world = world;
        this.photoAnchor = world.getDeskPhotoAnchor();
        this.radioAnchor = world.getRadioAnchor();
        this.tvAnchor = world.getTvAnchor();
        this.clockAnchor = world.getClockAnchor();
        this.lamp1Anchor = world.getLamp1Anchor();
        this.lamp2Anchor = world.getLamp2Anchor();
        this.chestAnchor = world.getChestAnchor();
        this.storehouseDoorAnchor = world.getStorehouseDoorAnchor();
    }

    public void setOnStorehouseExit(Runnable onStorehouseExit) {
        this.onStorehouseExit = onStorehouseExit != null ? onStorehouseExit : () -> { };
    }

    public void tick(CameraManager camera, InputHandler input, double deltaSec) {
        if (photoState == PhotoState.DISTORTING) {
            tickPhotoDistortion(deltaSec);
        }

        if (clockState == ClockState.SPINNING) {
            tickClockSpin(deltaSec);
            return;
        }

        if (flickeringLamp != 0) {
            tickLampPop(flickeringLamp, deltaSec);
            return;
        }

        if (tvState == TvState.STATIC) {
            tickTvStatic(deltaSec, camera, input);
            return;
        }

        if (radioState == RadioState.PLAYING) {
            tickRadioClip(camera, input, deltaSec);
            return;
        }

        if (isEntityJumpscareRunning()) {
            tickEntityJumpscare(camera, deltaSec);
            return;
        }

        if (entityBreathingActive) {
            tickEntityBreathing(deltaSec);
        } else if (ambientFadeActive) {
            AmbientAudio.fadeAmbientToAct2Level(deltaSec, Act2Constants.ENTITY_JUMPSCARE_AMBIENT_FADE_SECONDS);
            if (Math.abs(AmbientAudio.getWindVolume() - Act2Constants.ACT2_WIND_VOLUME) < 0.015) {
                ambientFadeActive = false;
            }
        }

        if (isChaseRunning()) {
            tickChase(deltaSec);
            return;
        }

        if (input.consumeInteractPressed()) {
            if (photoState == PhotoState.READING) {
                closeStoryAndBeginDistortion();
            } else if (clockState == ClockState.READING) {
                clockState = ClockState.DONE;
            } else if (chestState == ChestState.LOCKED_NOTE) {
                chestState = ChestState.IDLE;
            } else if (chestState == ChestState.REWARD_NOTE) {
                chestState = ChestState.DONE;
                hasStorehouseKey = true;
                startChase();
            } else if (canOpenStorehouseDoor(camera)) {
                openStorehouseDoor();
            } else if (photoState == PhotoState.IDLE && canInteractWithPhoto(camera)) {
                photoState = PhotoState.READING;
                playPaperNoteUnfold();
            } else if (canPlayNextRadioClip() && canInteractWithRadio(camera)) {
                playNextRadioClip();
            } else if (areLampsUnlocked()) {
                Integer lampIndex = getAimedLampIndex(camera);
                if (lampIndex != null) {
                    startLampPop(lampIndex);
                } else if (canInteractWithChest(camera)) {
                    handleChestInteract();
                }
            } else if (canInteractWithChest(camera)) {
                handleChestInteract();
            } else if (clockState == ClockState.IDLE
                    && tvState == TvState.DONE
                    && canInteractWithClock(camera)) {
                startClockScare();
            } else if (tvState == TvState.IDLE
                    && photoState == PhotoState.DONE
                    && canInteractWithTv(camera)) {
                startTvStatic();
            }
        }
    }

    public boolean isUiBlocking() {
        return photoState == PhotoState.READING
                || clockState == ClockState.READING
                || chestState == ChestState.LOCKED_NOTE
                || chestState == ChestState.REWARD_NOTE
                || combinationPanelOpen
                || entityJumpscareState == EntityJumpscareState.HOLD
                || entityJumpscareState == EntityJumpscareState.FLEE;
    }

    public boolean isMovementBlocked() {
        return photoState == PhotoState.READING
                || photoState == PhotoState.DISTORTING
                || clockState == ClockState.SPINNING
                || clockState == ClockState.READING
                || chestState == ChestState.LOCKED_NOTE
                || chestState == ChestState.REWARD_NOTE
                || combinationPanelOpen
                || entityJumpscareState == EntityJumpscareState.HOLD;
    }

    public boolean isStoryOpen() {
        return photoState == PhotoState.READING
                || clockState == ClockState.READING
                || chestState == ChestState.LOCKED_NOTE
                || chestState == ChestState.REWARD_NOTE;
    }

    public boolean isCombinationPanelOpen() {
        return combinationPanelOpen;
    }

    public boolean hasStorehouseKey() {
        return hasStorehouseKey;
    }

    public void closeCombinationPanel() {
        combinationPanelOpen = false;
    }

    public boolean submitCombination(int code) {
        if (!combinationPanelOpen || chestState == ChestState.DONE) {
            return false;
        }
        if (code != Act2Constants.CHEST_COMBINATION) {
            Act2Sfx.play(Act2Constants.CHEST_WRONG_SFX, Act2Constants.CHEST_WRONG_VOLUME);
            return false;
        }
        combinationPanelOpen = false;
        Act2Sfx.play(Act2Constants.CHEST_UNLOCK_SFX, Act2Constants.CHEST_UNLOCK_VOLUME);
        Act2Sfx.play(Act2Constants.CHEST_OPEN_SFX, Act2Constants.CHEST_OPEN_VOLUME);
        chestState = ChestState.REWARD_NOTE;
        playPaperNoteUnfold();
        return true;
    }

    public String getCombinationLockTitle() {
        return Act2Constants.CHEST_LOCK_TITLE;
    }

    public String getCombinationLockHint() {
        return Act2Constants.CHEST_LOCK_HINT;
    }

    public double getTimeScale() {
        if (photoState == PhotoState.DISTORTING) {
            return Act2Constants.PHOTO_SLOWMO_SCALE;
        }
        if (clockState == ClockState.SPINNING) {
            return Act2Constants.CLOCK_SLOWMO_SCALE;
        }
        if (chaseState == ChaseState.BREATHING) {
            return Act2Constants.CHASE_BREATHING_SLOWMO;
        }
        if (chaseState == ChaseState.INTENSE || chaseState == ChaseState.WHISPER) {
            return Act2Constants.CHASE_INTENSE_SLOWMO;
        }
        if (entityJumpscareState == EntityJumpscareState.BUILDUP) {
            return Act2Constants.ENTITY_JUMPSCARE_BUILDUP_SLOWMO;
        }
        if (entityJumpscareState == EntityJumpscareState.HOLD) {
            return Act2Constants.ENTITY_JUMPSCARE_HOLD_SLOWMO;
        }
        if (entityJumpscareState == EntityJumpscareState.FLEE) {
            return Act2Constants.ENTITY_JUMPSCARE_FLEE_SLOWMO;
        }
        if (entityJumpscareState == EntityJumpscareState.AFTERMATH || entityBreathingActive) {
            return Act2Constants.CHASE_BREATHING_SLOWMO;
        }
        return 1.0;
    }

    public boolean isEntityJumpscareIntense() {
        return entityJumpscareState == EntityJumpscareState.BUILDUP
                || entityJumpscareState == EntityJumpscareState.HOLD
                || entityJumpscareState == EntityJumpscareState.FLEE
                || entityJumpscareState == EntityJumpscareState.AFTERMATH
                || entityBreathingActive;
    }

    public boolean isEntityJumpscarePass() {
        return entityJumpscareState == EntityJumpscareState.HOLD
                || entityJumpscareState == EntityJumpscareState.FLEE;
    }

    public double getEntityAtmospherePressure() {
        return switch (entityJumpscareState) {
            case BUILDUP -> Act2Constants.ENTITY_JUMPSCARE_ATMOSPHERE_PRESSURE;
            case HOLD, FLEE -> 1.28;
            case AFTERMATH -> 1.18;
            default -> 1.0;
        };
    }

    public double consumeEntityVignettePulse() {
        double pulse = entityPendingVignettePulse;
        entityPendingVignettePulse = 0.0;
        return pulse;
    }

    public double consumeChaseVignettePulse() {
        double pulse = chasePendingVignettePulse;
        chasePendingVignettePulse = 0.0;
        return pulse;
    }

    private void playPaperNoteUnfold() {
        Act2Sfx.play(Act2Constants.PAPER_NOTE_UNFOLD_SFX, Act2Constants.PAPER_NOTE_UNFOLD_VOLUME);
    }

    public double getScareFlinchStrength() {
        return scareFlinchStrength;
    }

    public double getEntityTorchFlashMultiplier() {
        if (scareFlinchStrength > 0.05) {
            return 1.0 + (Act2Constants.ENTITY_JUMPSCARE_TORCH_FLASH_MULTIPLIER - 1.0) * scareFlinchStrength;
        }
        if (isEntityJumpscarePass()) {
            return Act2Constants.ENTITY_JUMPSCARE_PASS_TORCH_MULTIPLIER;
        }
        return 1.0;
    }

    public boolean isChaseIntense() {
        return chaseState == ChaseState.INTENSE || chaseState == ChaseState.WHISPER;
    }

    public String getChaseHudHint() {
        return switch (chaseState) {
            case FOOTSTEPS -> "Something's running behind you…";
            case BREATHING, INTENSE -> null;
            case WHISPER -> "Don't turn around.";
            default -> null;
        };
    }

    public String getEntityJumpscareHudHint() {
        return switch (entityJumpscareState) {
            case BUILDUP -> "The walls feel closer…";
            case HOLD, FLEE, AFTERMATH -> null;
            default -> null;
        };
    }

    public boolean canShowStorehouseDoorHint(CameraManager camera) {
        return canOpenStorehouseDoor(camera);
    }

    public boolean isAct2Complete() {
        return storehouseDoorState == StorehouseDoorState.OPENED;
    }

    public String getStoryText() {
        if (clockState == ClockState.READING) {
            return Act2Constants.CLOCK_DONE_NOTE;
        }
        if (chestState == ChestState.LOCKED_NOTE) {
            return Act2Constants.CHEST_LOCKED_NOTE;
        }
        if (chestState == ChestState.REWARD_NOTE) {
            return Act2Constants.CHEST_REWARD_NOTE;
        }
        return Act2Constants.FAMILY_PHOTO_STORY;
    }

    public boolean canShowPhotoHint(CameraManager camera) {
        return photoAnchor != null
                && photoState == PhotoState.IDLE
                && canInteractWithPhoto(camera);
    }

    public boolean canShowRadioHint(CameraManager camera) {
        return canPlayNextRadioClip() && canInteractWithRadio(camera);
    }

    public boolean canShowTvHint(CameraManager camera) {
        return tvAnchor != null
                && photoState == PhotoState.DONE
                && tvState == TvState.IDLE
                && canInteractWithTv(camera);
    }

    public boolean canShowClockHint(CameraManager camera) {
        return clockAnchor != null
                && tvState == TvState.DONE
                && clockState == ClockState.IDLE
                && canInteractWithClock(camera);
    }

    public boolean canShowLampHint(CameraManager camera) {
        return areLampsUnlocked() && getAimedLampIndex(camera) != null;
    }

    public boolean canShowChestHint(CameraManager camera) {
        if (isChaseRunning() || isEntityJumpscareRunning() || chestState == ChestState.DONE || !canInteractWithChest(camera)) {
            return false;
        }
        return chestState == ChestState.IDLE;
    }

    public String getChestHintText() {
        return world.areAllLampsPopped()
                ? "[ E ] Enter combination"
                : "[ E ] Examine chest";
    }

    public boolean areAllLampsPopped() {
        return world.areAllLampsPopped();
    }

    public boolean canShowRadioOffHint() {
        return radioState == RadioState.PLAYING;
    }

    public boolean canShowTvOffHint() {
        return tvState == TvState.STATIC;
    }

    private boolean areLampsUnlocked() {
        return clockState == ClockState.DONE
                && radioClipsPlayed >= Act2Constants.RADIO_CLIP_COUNT;
    }

    private Integer getAimedLampIndex(CameraManager camera) {
        if (lamp1Anchor != null
                && !world.isLampPopped(1)
                && canInteractWithLamp(lamp1Anchor, camera)) {
            return 1;
        }
        if (lamp2Anchor != null
                && !world.isLampPopped(2)
                && canInteractWithLamp(lamp2Anchor, camera)) {
            return 2;
        }
        return null;
    }

    private void startLampPop(int lampIndex) {
        flickeringLamp = lampIndex;
        lampFlickerElapsedSec = 0;
        lampBuzzStopper = Act2Sfx.playLooping(
                Act2Constants.LAMP_BUZZ_SFX,
                Act2Constants.LAMP_BUZZ_VOLUME);
        world.setLampGlow(lampIndex, 1.0, 0);
    }

    private void tickLampPop(int lampIndex, double deltaSec) {
        lampFlickerElapsedSec += deltaSec;
        if (lampFlickerElapsedSec >= Act2Constants.LAMP_FLICKER_SECONDS) {
            finishLampPop(lampIndex);
            return;
        }
        world.setLampGlow(lampIndex, 1.0, lampFlickerElapsedSec);
    }

    private void finishLampPop(int lampIndex) {
        lampBuzzStopper.run();
        lampBuzzStopper = () -> { };
        world.setLampGlow(lampIndex, 0, 0);
        world.popLamp(lampIndex);
        Act2Sfx.play(Act2Constants.LAMP_POP_SFX, Act2Constants.LAMP_POP_VOLUME);
        flickeringLamp = 0;
    }

    private void handleChestInteract() {
        if (world.areAllLampsPopped()) {
            combinationPanelOpen = true;
            return;
        }
        chestState = ChestState.LOCKED_NOTE;
        playPaperNoteUnfold();
    }

    private boolean isChaseRunning() {
        return chaseState != ChaseState.IDLE && chaseState != ChaseState.DONE;
    }

    private void startChase() {
        stopChaseAudio();
        chaseState = ChaseState.FOOTSTEPS;
        chasePhaseElapsedSec = 0;
        chasePendingVignettePulse = Act2Constants.CHASE_FOOTSTEPS_PULSE;
        storehouseDoorState = StorehouseDoorState.WAITING;
        chaseFootstepsStopper = Act2Sfx.playLooping(
                Act2Constants.CHASE_FOOTSTEPS_SFX,
                Act2Constants.CHASE_FOOTSTEPS_VOLUME);
    }

    private void tickChase(double deltaSec) {
        chasePhaseElapsedSec += deltaSec;
        switch (chaseState) {
            case FOOTSTEPS -> {
                if (chasePhaseElapsedSec >= Act2Constants.CHASE_FOOTSTEPS_SECONDS) {
                    stopChaseFootsteps();
                    beginChaseIntense();
                }
            }
            case INTENSE -> {
                if (chasePhaseElapsedSec >= Act2Constants.CHASE_INTENSE_SECONDS) {
                    stopChaseRumble();
                    chaseState = ChaseState.WHISPER;
                    chasePhaseElapsedSec = 0;
                    Act2Sfx.play(Act2Constants.CHASE_WHISPER_SFX, Act2Constants.CHASE_WHISPER_VOLUME);
                }
            }
            case WHISPER -> {
                if (chasePhaseElapsedSec >= Act2Constants.CHASE_WHISPER_SECONDS) {
                    finishChase();
                }
            }
            default -> { }
        }
    }

    private void beginChaseIntense() {
        chaseState = ChaseState.INTENSE;
        chasePhaseElapsedSec = 0;
        chasePendingVignettePulse = Act2Constants.CHASE_INTENSE_PULSE;
        chaseRumbleStopper = SfxPlayer.playLoopedForDuration(
                Act2Constants.CHASE_RUMBLE_SFX,
                1,
                Act2Constants.CHASE_INTENSE_SECONDS,
                Act2Constants.CHASE_RUMBLE_VOLUME);
        Act2Sfx.play(Act2Constants.CHASE_DOOR_HIT_SFX, Act2Constants.CHASE_DOOR_HIT_VOLUME);
    }

    private void finishChase() {
        stopChaseAudio();
        chaseState = ChaseState.DONE;
        storehouseDoorState = StorehouseDoorState.READY;
        Act2Sfx.play(Act2Constants.CHASE_DOOR_RATTLE_SFX, Act2Constants.CHASE_DOOR_RATTLE_VOLUME);
    }

    private void stopChaseFootsteps() {
        chaseFootstepsStopper.run();
        chaseFootstepsStopper = () -> { };
    }

    private void stopChaseBreathing() {
        chaseBreathingStopper.run();
        chaseBreathingStopper = () -> { };
    }

    private void stopChaseRumble() {
        chaseRumbleStopper.run();
        chaseRumbleStopper = () -> { };
    }

    private void stopChaseAudio() {
        stopChaseFootsteps();
        stopChaseBreathing();
        stopChaseRumble();
    }

    private boolean canOpenStorehouseDoor(CameraManager camera) {
        if (storehouseDoorAnchor == null
                || !hasStorehouseKey
                || storehouseDoorState != StorehouseDoorState.READY) {
            return false;
        }
        return isAimedAt(
                storehouseDoorAnchor.x(),
                storehouseDoorAnchor.y(),
                storehouseDoorAnchor.z(),
                camera,
                Act2Constants.STOREHOUSE_DOOR_INTERACT_DISTANCE,
                Act2Constants.STOREHOUSE_DOOR_INTERACT_LOOK_DOT);
    }

    private void openStorehouseDoor() {
        storehouseDoorState = StorehouseDoorState.OPENED;
        Act2Sfx.play(Act2Constants.CHEST_UNLOCK_SFX, Act2Constants.CHEST_UNLOCK_VOLUME);
        Act2Sfx.play(Act2Constants.STOREHOUSE_DOOR_OPEN_SFX, Act2Constants.STOREHOUSE_DOOR_OPEN_VOLUME);
        onStorehouseExit.run();
    }

    private boolean canInteractWithChest(CameraManager camera) {
        if (chestAnchor == null || chestState == ChestState.DONE) {
            return false;
        }
        return isAimedAt(chestAnchor.x(), chestAnchor.y(), chestAnchor.z(), camera,
                Act2Constants.CHEST_INTERACT_DISTANCE,
                Act2Constants.CHEST_INTERACT_LOOK_DOT);
    }

    private int radioClipsUnlocked() {
        int unlocked = 0;
        if (photoState == PhotoState.DONE) {
            unlocked++;
        }
        if (tvState == TvState.DONE) {
            unlocked++;
        }
        if (clockState == ClockState.DONE) {
            unlocked++;
        }
        return Math.min(unlocked, Act2Constants.RADIO_CLIP_COUNT);
    }

    private boolean canPlayNextRadioClip() {
        if (radioAnchor == null || radioState != RadioState.IDLE) {
            return false;
        }
        return radioClipsPlayed < radioClipsUnlocked();
    }

    private void playNextRadioClip() {
        if (radioClipsPlayed >= Act2Constants.RADIO_CLIP_COUNT) {
            radioState = RadioState.ALL_CLIPS_PLAYED;
            return;
        }

        RadioClip clip = RADIO_CLIPS[radioClipsPlayed];
        radioClipsPlayed++;
        radioState = RadioState.PLAYING;
        radioClipElapsedSec = 0;
        radioClipLooping = clip.loop();
        AmbientAudio.duckAmbient(Act2Constants.RADIO_PLAYING_AMBIENT_DUCK);

        if (clip.loop()) {
            radioLoopStopper = Act2Sfx.playLooping(clip.filename(), clip.volume());
        } else {
            radioLoopStopper = Act2Sfx.playStoppable(clip.filename(), clip.volume());
        }
        if (radioClipsPlayed >= Act2Constants.RADIO_CLIP_COUNT) {
            preloadEntityScareTrack();
        }
    }

    private void tickRadioClip(CameraManager camera, InputHandler input, double deltaSec) {
        radioClipElapsedSec += deltaSec;
        AmbientAudio.duckAmbient(Act2Constants.RADIO_PLAYING_AMBIENT_DUCK);
        double maxSeconds = radioClipLooping
                ? Act2Constants.RADIO_LOOP_CLIP_SECONDS
                : Act2Constants.RADIO_ONE_SHOT_CLIP_SECONDS;
        if (input.consumeInteractPressed()
                || radioClipElapsedSec >= maxSeconds) {
            stopRadioClip();
            return;
        }
        if (!isNearAnchor(camera, radioAnchor.x(), radioAnchor.y(), radioAnchor.z(),
                Act2Constants.RADIO_INTERACT_DISTANCE + 1.2)) {
            stopRadioClip();
        }
    }

    private void stopRadioClip() {
        boolean creepyLoopEnding = radioState == RadioState.PLAYING
                && radioClipsPlayed >= Act2Constants.RADIO_CLIP_COUNT
                && clockState == ClockState.DONE;
        radioLoopStopper.run();
        radioLoopStopper = () -> { };
        radioState = radioClipsPlayed >= Act2Constants.RADIO_CLIP_COUNT
                ? RadioState.ALL_CLIPS_PLAYED
                : RadioState.IDLE;
        if (creepyLoopEnding && !entityJumpscareTriggered) {
            startEntityJumpscareBuildup();
        } else if (!entityJumpscareTriggered && !entityBreathingActive) {
            AmbientAudio.restoreAct2WindVolume();
        }
    }

    private boolean isEntityJumpscareRunning() {
        return entityJumpscareState == EntityJumpscareState.BUILDUP
                || entityJumpscareState == EntityJumpscareState.HOLD
                || entityJumpscareState == EntityJumpscareState.FLEE
                || entityJumpscareState == EntityJumpscareState.AFTERMATH;
    }

    private void startEntityJumpscareBuildup() {
        entityJumpscareTriggered = true;
        entityJumpscareState = EntityJumpscareState.BUILDUP;
        entityPhaseElapsedSec = 0;
        entityPendingVignettePulse = 0.0;
        scareFlinchStrength = 0.0;
        world.setEntityPassPose(0, 0, 0, 0, false);
        AmbientAudio.duckAmbient(Act2Constants.ENTITY_JUMPSCARE_AMBIENT_DUCK);
        preloadEntityScareTrack();
        if (entityScareTrack != null) {
            entityScareTrack.playFromStart();
        } else {
            Act2Sfx.play(
                    Act2Constants.ENTITY_JUMPSCARE_SEQUENCE_SFX,
                    Act2Constants.ENTITY_JUMPSCARE_SEQUENCE_VOLUME);
        }
    }

    private void preloadEntityScareTrack() {
        if (entityScareTrack != null) {
            return;
        }
        entityScareTrack = Act2Sfx.prepareTimedScare(
                Act2Constants.ENTITY_JUMPSCARE_SEQUENCE_SFX,
                Act2Constants.ENTITY_JUMPSCARE_SEQUENCE_VOLUME);
        if (entityScareTrack == null) {
            System.err.println("Entity scare track failed to load: "
                    + Act2Sfx.resolveAudio(Act2Constants.ENTITY_JUMPSCARE_SEQUENCE_SFX));
        }
    }

    private void disposeEntityScareTrack() {
        if (entityScareTrack != null) {
            entityScareTrack.stop();
            entityScareTrack = null;
        }
    }

    private void decayScareFlinch(double deltaSec) {
        if (scareFlinchStrength > 0.0) {
            scareFlinchStrength = Math.max(
                    0.0,
                    scareFlinchStrength - deltaSec * Act2Constants.ENTITY_JUMPSCARE_FLINCH_DECAY_RATE);
        }
    }

    private void tickEntityJumpscare(CameraManager camera, double deltaSec) {
        entityPhaseElapsedSec += deltaSec;
        switch (entityJumpscareState) {
            case BUILDUP -> {
                world.setEntityBuildupLampStrobe(entityPhaseElapsedSec);
                AmbientAudio.duckAmbient(Act2Constants.ENTITY_JUMPSCARE_AMBIENT_DUCK);
                double trackSeconds = entityScareTrack != null
                        ? entityScareTrack.getCurrentSeconds()
                        : entityPhaseElapsedSec;
                if (trackSeconds >= Act2Constants.ENTITY_JUMPSCARE_REVEAL_SECONDS
                        || entityPhaseElapsedSec >= Act2Constants.ENTITY_JUMPSCARE_REVEAL_SECONDS) {
                    world.clearEntityBuildupLampStrobe();
                    beginEntityHold(camera);
                }
            }
            case HOLD -> {
                decayScareFlinch(deltaSec);
                double holdT = entityPhaseElapsedSec / Act2Constants.ENTITY_JUMPSCARE_HOLD_SECONDS;
                double light = Act2Constants.ENTITY_JUMPSCARE_LIGHT_RAMP_START
                        + (Act2Constants.ENTITY_JUMPSCARE_LIGHT_RAMP_PEAK
                                - Act2Constants.ENTITY_JUMPSCARE_LIGHT_RAMP_START)
                                * Math.min(1.0, holdT);
                updateEntityPose(camera, entityHoldX, entityHoldZ, light);
                if (entityPhaseElapsedSec >= Act2Constants.ENTITY_JUMPSCARE_HOLD_SECONDS) {
                    beginEntityFlee(camera);
                }
            }
            case FLEE -> {
                decayScareFlinch(deltaSec);
                double fleeT = entityPhaseElapsedSec / Act2Constants.ENTITY_JUMPSCARE_FLEE_SECONDS;
                if (fleeT >= 1.0) {
                    finishEntityPass();
                    return;
                }
                double eased = fleeT * fleeT;
                double x = entityHoldX + (entityEndX - entityHoldX) * eased;
                double z = entityHoldZ + (entityEndZ - entityHoldZ) * eased;
                updateEntityPose(camera, x, z, Act2Constants.ENTITY_JUMPSCARE_LIGHT_RAMP_PEAK);
            }
            case AFTERMATH -> {
                decayScareFlinch(deltaSec);
                tickEntityBreathing(deltaSec);
                world.endEntityJumpscareScareLights();
                if (entityPhaseElapsedSec >= Act2Constants.ENTITY_JUMPSCARE_AFTERMATH_SECONDS) {
                    entityJumpscareState = EntityJumpscareState.DONE;
                    world.endEntityJumpscareScareLights();
                    disposeEntityScareTrack();
                }
            }
            default -> { }
        }
    }

    private void beginEntityHold(CameraManager camera) {
        entityJumpscareState = EntityJumpscareState.HOLD;
        entityPhaseElapsedSec = 0;
        entityPendingVignettePulse = Act2Constants.ENTITY_JUMPSCARE_PASS_VIGNETTE_PULSE;
        scareFlinchStrength = 1.0;
        camera.triggerShake(
                Act2Constants.ENTITY_JUMPSCARE_FLINCH_SHAKE_INTENSITY,
                Act2Constants.ENTITY_JUMPSCARE_FLINCH_SHAKE_SECONDS);
        computeEntityPassPath(camera);
        updateEntityPose(
                camera,
                entityHoldX,
                entityHoldZ,
                Act2Constants.ENTITY_JUMPSCARE_LIGHT_RAMP_PEAK);
    }

    private void beginEntityFlee(CameraManager camera) {
        entityJumpscareState = EntityJumpscareState.FLEE;
        entityPhaseElapsedSec = 0;
        updateEntityPose(
                camera,
                entityHoldX,
                entityHoldZ,
                Act2Constants.ENTITY_JUMPSCARE_LIGHT_RAMP_PEAK);
    }

    private void updateEntityPose(CameraManager camera, double x, double z, double lightIntensity) {
        double toPlayerX = camera.getX() - x;
        double toPlayerZ = camera.getZ() - z;
        double toPlayerLen = Math.hypot(toPlayerX, toPlayerZ);
        if (toPlayerLen > 1e-6) {
            toPlayerX /= toPlayerLen;
            toPlayerZ /= toPlayerLen;
        } else {
            Point3D view = camera.getViewDirection();
            toPlayerX = view.getX();
            toPlayerZ = view.getZ();
        }
        world.setEntityPassPose(
                x,
                Act2Constants.ENTITY_JUMPSCARE_PASS_HEIGHT,
                z,
                entityPassYaw,
                true,
                toPlayerX,
                toPlayerZ,
                lightIntensity);
    }

    private void finishEntityPass() {
        world.endEntityJumpscareScareLights();
        entityJumpscareState = EntityJumpscareState.AFTERMATH;
        entityPhaseElapsedSec = 0;
        Act2Sfx.play(
                Act2Constants.ENTITY_JUMPSCARE_STING_LAYER_SFX,
                Act2Constants.ENTITY_JUMPSCARE_STING_LAYER_VOLUME);
        startEntityBreathing();
    }

    private void startEntityBreathing() {
        if (entityBreathingActive) {
            return;
        }
        entityBreathingActive = true;
        entityBreathingElapsedSec = 0;
        entityBreathingLoop = Act2Sfx.playLoopingControllable(
                Act2Constants.CHASE_BREATHING_SFX,
                Act2Constants.CHASE_BREATHING_VOLUME);
        entityBreathingStopper = entityBreathingLoop != null ? entityBreathingLoop::stop : () -> { };
    }

    private void tickEntityBreathing(double deltaSec) {
        entityBreathingElapsedSec += deltaSec;
        double fadeStart = Act2Constants.ENTITY_JUMPSCARE_BREATHING_SECONDS
                - Act2Constants.ENTITY_JUMPSCARE_BREATHING_FADE_SECONDS;
        if (entityBreathingElapsedSec >= fadeStart && entityBreathingLoop != null) {
            double fadeT = (entityBreathingElapsedSec - fadeStart)
                    / Act2Constants.ENTITY_JUMPSCARE_BREATHING_FADE_SECONDS;
            entityBreathingLoop.setVolumeMultiplier(1.0 - Math.min(1.0, fadeT));
        }
        if (entityBreathingElapsedSec >= Act2Constants.ENTITY_JUMPSCARE_BREATHING_SECONDS) {
            stopEntityBreathing();
            return;
        }
        if (ambientFadeActive) {
            AmbientAudio.fadeAmbientToAct2Level(deltaSec, Act2Constants.ENTITY_JUMPSCARE_AMBIENT_FADE_SECONDS);
        }
    }

    private void stopEntityBreathing() {
        entityBreathingActive = false;
        entityBreathingStopper.run();
        entityBreathingStopper = () -> { };
        entityBreathingLoop = null;
        ambientFadeActive = true;
    }

    private void computeEntityPassPath(CameraManager camera) {
        Point3D view = camera.getViewDirection();
        double viewX = view.getX();
        double viewZ = view.getZ();
        double viewLen = Math.hypot(viewX, viewZ);
        if (viewLen < 1e-6) {
            viewX = 0;
            viewZ = 1;
            viewLen = 1;
        }
        viewX /= viewLen;
        viewZ /= viewLen;

        double px = camera.getX();
        double pz = camera.getZ();
        double wallAhead = rayDistanceToRoomEdge(px, pz, viewX, viewZ);
        double holdDist = Math.min(
                Act2Constants.ENTITY_JUMPSCARE_FRONT_DISTANCE,
                wallAhead - 0.55);
        holdDist = Math.max(Act2Constants.ENTITY_JUMPSCARE_MIN_FRONT_DISTANCE, holdDist);
        entityHoldX = px + viewX * holdDist;
        entityHoldZ = pz + viewZ * holdDist;

        double fleeDist = Math.min(
                wallAhead * 0.92,
                holdDist + Act2Constants.ENTITY_JUMPSCARE_FLEE_DEPTH);
        fleeDist = Math.max(holdDist + 0.35, fleeDist);
        entityEndX = px + viewX * fleeDist;
        entityEndZ = pz + viewZ * fleeDist;

        entityStartX = entityHoldX;
        entityStartZ = entityHoldZ;
        // Face the player — front of the mesh toward the camera.
        entityPassYaw = Math.toDegrees(Math.atan2(-viewX, -viewZ))
                + Act2Constants.ENTITY_JUMPSCARE_MESH_YAW_OFFSET;
    }

    private static double rayDistanceToRoomEdge(double originX, double originZ, double dirX, double dirZ) {
        double margin = 0.75;
        double maxX = Act2Constants.ROOM_HALF_X - margin;
        double maxZ = Act2Constants.ROOM_HALF_Z - margin;
        double best = Double.MAX_VALUE;

        if (Math.abs(dirX) > 1e-6) {
            if (dirX > 0) {
                best = Math.min(best, (maxX - originX) / dirX);
            } else {
                best = Math.min(best, (-maxX - originX) / dirX);
            }
        }
        if (Math.abs(dirZ) > 1e-6) {
            if (dirZ > 0) {
                best = Math.min(best, (maxZ - originZ) / dirZ);
            } else {
                best = Math.min(best, (-maxZ - originZ) / dirZ);
            }
        }
        return Math.max(0.8, best);
    }

    private void startClockScare() {
        clockState = ClockState.SPINNING;
        clockSpinElapsedSec = 0;
        world.setClockSpinAngle(0);
        Act2Sfx.play(Act2Constants.CLOCK_GEAR_SFX, Act2Constants.CLOCK_GEAR_VOLUME);
        clockTickStopper = Act2Sfx.playLooping(
                Act2Constants.CLOCK_TICK_SFX,
                Act2Constants.CLOCK_TICK_VOLUME);
    }

    private void tickClockSpin(double deltaSec) {
        clockSpinElapsedSec += deltaSec;
        double t = clockSpinElapsedSec / Act2Constants.CLOCK_SPIN_SECONDS;

        if (t < 0.72) {
            double spinT = t / 0.72;
            double eased = spinT * spinT * (3.0 - 2.0 * spinT);
            world.setClockSpinAngle(-eased * 1260.0);
            return;
        }

        if (t < 1.0) {
            double settleT = (t - 0.72) / 0.28;
            double eased = settleT * settleT * (3.0 - 2.0 * settleT);
            double from = -1260.0;
            double to = Act2Constants.CLOCK_REST_Y_ANGLE;
            world.setClockSpinAngle(from + (to - from) * eased);
            return;
        }

        finishClockScare();
    }

    private void finishClockScare() {
        clockTickStopper.run();
        clockTickStopper = () -> { };
        world.setClockSpinAngle(Act2Constants.CLOCK_REST_Y_ANGLE);
        Act2Sfx.play(Act2Constants.CLOCK_CLANG_SFX, Act2Constants.CLOCK_CLANG_VOLUME);
        clockState = ClockState.READING;
        playPaperNoteUnfold();
    }

    private void closeStoryAndBeginDistortion() {
        if (!world.isPhotoDistortReady()) {
            photoState = PhotoState.DONE;
            return;
        }
        photoState = PhotoState.DISTORTING;
        distortElapsedSec = 0;
        world.setPhotoDistortProgress(0);
        Act2Sfx.play(Act2Constants.PHOTO_DISTORT_SFX, Act2Constants.PHOTO_DISTORT_SFX_VOLUME);
    }

    private void tickPhotoDistortion(double deltaSec) {
        distortElapsedSec += deltaSec;
        double t = distortElapsedSec / Act2Constants.PHOTO_DISTORT_SECONDS;
        if (t >= 1.0) {
            world.setPhotoDistortProgress(1.0);
            photoState = PhotoState.DONE;
            return;
        }
        world.setPhotoDistortProgress(easeInSmooth(t));
    }

    private void startTvStatic() {
        tvState = TvState.STATIC;
        tvStaticElapsedSec = 0;
        Act2Sfx.play(Act2Constants.TV_POWER_ON_SFX, Act2Constants.TV_POWER_ON_VOLUME);
        tvStaticStopper = Act2Sfx.playLooping(
                Act2Constants.TV_STATIC_SFX,
                Act2Constants.TV_STATIC_VOLUME);
        world.setTvStaticGlow(1.0, 0);
    }

    private void tickTvStatic(double deltaSec, CameraManager camera, InputHandler input) {
        tvStaticElapsedSec += deltaSec;
        double fadeIn = Math.min(1.0, tvStaticElapsedSec / 0.35);
        world.setTvStaticGlow(fadeIn, tvStaticElapsedSec);

        if (input.consumeInteractPressed() || tvStaticElapsedSec >= Act2Constants.TV_STATIC_SECONDS) {
            stopTvStatic();
            return;
        }
        if (!isNearAnchor(camera, tvAnchor.x(), tvAnchor.y(), tvAnchor.z(),
                Act2Constants.TV_INTERACT_DISTANCE + 1.5)) {
            stopTvStatic();
        }
    }

    private void stopTvStatic() {
        tvStaticStopper.run();
        tvStaticStopper = () -> { };
        world.setTvStaticGlow(0, 0);
        tvState = TvState.DONE;
    }

    private boolean canInteractWithPhoto(CameraManager camera) {
        if (photoAnchor == null) {
            return false;
        }
        return isAimedAt(photoAnchor.x(), photoAnchor.y(), photoAnchor.z(), camera,
                Act2Constants.PHOTO_INTERACT_DISTANCE,
                Act2Constants.PHOTO_INTERACT_LOOK_DOT);
    }

    private boolean canInteractWithRadio(CameraManager camera) {
        if (radioAnchor == null) {
            return false;
        }
        return isAimedAt(radioAnchor.x(), radioAnchor.y(), radioAnchor.z(), camera,
                Act2Constants.RADIO_INTERACT_DISTANCE,
                Act2Constants.RADIO_INTERACT_LOOK_DOT);
    }

    private boolean canInteractWithTv(CameraManager camera) {
        if (tvAnchor == null) {
            return false;
        }
        return isAimedAt(tvAnchor.x(), tvAnchor.y(), tvAnchor.z(), camera,
                Act2Constants.TV_INTERACT_DISTANCE,
                Act2Constants.TV_INTERACT_LOOK_DOT);
    }

    private boolean canInteractWithClock(CameraManager camera) {
        if (clockAnchor == null) {
            return false;
        }
        return isAimedAt(clockAnchor.x(), clockAnchor.y(), clockAnchor.z(), camera,
                Act2Constants.CLOCK_INTERACT_DISTANCE,
                Act2Constants.CLOCK_INTERACT_LOOK_DOT);
    }

    private boolean canInteractWithLamp(LampAnchor anchor, CameraManager camera) {
        return isAimedAt(anchor.x(), anchor.y(), anchor.z(), camera,
                Act2Constants.LAMP_INTERACT_DISTANCE,
                Act2Constants.LAMP_INTERACT_LOOK_DOT);
    }

    private static boolean isNearAnchor(
            CameraManager camera,
            double ax,
            double ay,
            double az,
            double maxDistance) {
        double dx = ax - camera.getX();
        double dy = ay - camera.getY();
        double dz = az - camera.getZ();
        return dx * dx + dy * dy + dz * dz <= maxDistance * maxDistance;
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

    private static double easeInSmooth(double t) {
        return t * t * (3.0 - 2.0 * t);
    }
}
