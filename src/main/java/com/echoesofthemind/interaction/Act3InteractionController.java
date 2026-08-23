package com.echoesofthemind.interaction;

import com.echoesofthemind.Act2Constants;
import com.echoesofthemind.Act3Constants;
import com.echoesofthemind.audio.Act3Sfx;
import com.echoesofthemind.audio.InstantSfxClip;
import com.echoesofthemind.audio.SfxPlayer;
import com.echoesofthemind.camera.CameraManager;
import com.echoesofthemind.input.InputHandler;
import com.echoesofthemind.world.Act3EntityStalker;
import com.echoesofthemind.world.Act3WorldBuilder;
import com.echoesofthemind.world.GlowstickManager;
import javafx.geometry.Point3D;

/** Act 3 beat logic — entry reveal, torch death, glowsticks, entity hunt + capture. */
public class Act3InteractionController {

    private enum EntryPhase {
        IDLE,
        DOOR_SLAM,
        REVEAL,
        TORCH_DYING,
        DARK
    }

    private enum DarkPhase {
        EXPLORING,
        ESCAPING,
        CAPTURE_HOLD,
        DEAD
    }

    private enum FixerState {
        ON_SHELF,
        PICKED_UP
    }

    private final Act3WorldBuilder world;
    private final GlowstickManager glowsticks;
    private final Act3EntityStalker entityStalker;
    private EntryPhase entryPhase = EntryPhase.IDLE;
    private DarkPhase darkPhase = DarkPhase.EXPLORING;
    private FixerState fixerState = FixerState.ON_SHELF;
    private double entryElapsedSec;
    private double captureElapsedSec;
    private double scareFlinchStrength;
    private double entityPendingVignettePulse;
    private boolean nailScrapePlayedThisApproach;
    private Runnable onEnterDarkness = () -> { };
    private Runnable onPlayerCaptured = () -> { };
    private Runnable onFixerPickedUp = () -> { };
    private Runnable onEscape = () -> { };
    private Runnable torchDyingStopper = () -> { };
    private SfxPlayer.ControllableLoop frightBreathingLoop;
    private SfxPlayer.ControllableLoop stalkFootstepsLoop;
    private SfxPlayer.ControllableLoop pursuitIntenseLoop;
    private InstantSfxClip captureScreamClip;
    private double frightBreathingElapsedSec;

    public Act3InteractionController(Act3WorldBuilder world) {
        this.world = world;
        this.glowsticks = new GlowstickManager(world.getWorldRoot());
        this.entityStalker = new Act3EntityStalker(world);
    }

    public void setOnEnterDarkness(Runnable onEnterDarkness) {
        this.onEnterDarkness = onEnterDarkness != null ? onEnterDarkness : () -> { };
    }

    public void setOnPlayerCaptured(Runnable onPlayerCaptured) {
        this.onPlayerCaptured = onPlayerCaptured != null ? onPlayerCaptured : () -> { };
    }

    public void setOnFixerPickedUp(Runnable onFixerPickedUp) {
        this.onFixerPickedUp = onFixerPickedUp != null ? onFixerPickedUp : () -> { };
    }

    public void setOnEscape(Runnable onEscape) {
        this.onEscape = onEscape != null ? onEscape : () -> { };
    }

    /** Called when fade-from-black completes — door slam SFX plays in GameSession. */
    public void beginEntrySequence() {
        entryPhase = EntryPhase.DOOR_SLAM;
        entryElapsedSec = 0;
        world.setEntityVisible(true);
        world.setEntityRevealLit(true);
    }

    /** Dev shortcut — skip to post-reveal darkness. */
    public void skipToDarkness() {
        resetDarkExploration();
        playTorchDeathLaugh();
        onEnterDarkness.run();
    }

    /** After GAME OVER — reset world state before replaying the entry beat. */
    public void restartForFullEntry() {
        stopTorchDyingSfx();
        stopFrightBreathing();
        stopStalkAudio();
        stopPursuitIntense();
        world.setEntityRevealLit(false);
        world.endEntityCapture();
        world.resetEntityPosition();
        world.setEntityVisible(true);
        world.setFixerBottleVisible(true);
        world.setExitCrackLit(false);
        entityStalker.resetForDarkness();
        entityStalker.setPursuitMode(false);
        glowsticks.prepareForDarkness();
        fixerState = FixerState.ON_SHELF;
        entryPhase = EntryPhase.IDLE;
        darkPhase = DarkPhase.EXPLORING;
        entryElapsedSec = 0;
        captureElapsedSec = 0;
        scareFlinchStrength = 0.0;
        entityPendingVignettePulse = 0.0;
        nailScrapePlayedThisApproach = false;
        prepareCaptureScream();
    }

    /** After GAME OVER — restart the dark exploration beat without replaying entry. */
    public void restartAfterDeath() {
        resetDarkExploration();
    }

    private void resetDarkExploration() {
        stopTorchDyingSfx();
        stopFrightBreathing();
        world.setEntityRevealLit(false);
        world.endEntityCapture();
        entryPhase = EntryPhase.DARK;
        entryElapsedSec = 0;
        darkPhase = DarkPhase.EXPLORING;
        fixerState = FixerState.ON_SHELF;
        captureElapsedSec = 0;
        scareFlinchStrength = 0.0;
        entityPendingVignettePulse = 0.0;
        nailScrapePlayedThisApproach = false;
        stopStalkAudio();
        stopPursuitIntense();
        world.setEntityVisible(true);
        world.setFixerBottleVisible(true);
        world.setExitCrackLit(false);
        entityStalker.setPursuitMode(false);
        glowsticks.prepareForDarkness();
        entityStalker.resetForDarkness();
        prepareCaptureScream();
    }

    private void stopTorchDyingSfx() {
        torchDyingStopper.run();
        torchDyingStopper = () -> { };
    }

    private void enterDarkness() {
        stopTorchDyingSfx();
        stopFrightBreathing();
        world.setEntityRevealLit(false);
        entryPhase = EntryPhase.DARK;
        entryElapsedSec = 0;
        darkPhase = DarkPhase.EXPLORING;
        fixerState = FixerState.ON_SHELF;
        captureElapsedSec = 0;
        scareFlinchStrength = 0.0;
        entityPendingVignettePulse = 0.0;
        nailScrapePlayedThisApproach = false;
        stopStalkAudio();
        stopPursuitIntense();
        glowsticks.prepareForDarkness();
        entityStalker.resetForDarkness();
        prepareCaptureScream();
        playTorchDeathLaugh();
        world.setFixerBottleVisible(true);
        world.setExitCrackLit(false);
        entityStalker.setPursuitMode(false);
        onEnterDarkness.run();
    }

    private void prepareCaptureScream() {
        captureScreamClip = Act3Sfx.prepareAct3Instant(
                Act3Constants.ENTITY_CAPTURE_SCREAM_SFX,
                Act3Constants.ENTITY_CAPTURE_SCREAM_VOLUME);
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

    private void playTorchDeathLaugh() {
        Act3Sfx.playAct3(
                Act3Constants.TORCH_DEATH_LAUGH_SFX,
                Act3Constants.TORCH_DEATH_LAUGH_VOLUME);
    }

    private void startFrightBreathing() {
        if (frightBreathingLoop != null) {
            return;
        }
        frightBreathingElapsedSec = 0.0;
        frightBreathingLoop = Act3Sfx.playAct2Looping(
                Act3Constants.FRIGHT_BREATHING_SFX,
                Act3Constants.FRIGHT_BREATHING_VOLUME);
        if (frightBreathingLoop != null) {
            frightBreathingLoop.setVolumeMultiplier(0.0);
        }
    }

    private void tickFrightBreathing(double deltaSec) {
        if (frightBreathingLoop == null) {
            return;
        }
        frightBreathingElapsedSec += deltaSec;
        frightBreathingLoop.setVolumeMultiplier(computeFrightBreathingVolume());
    }

    private double computeFrightBreathingVolume() {
        double totalSec = Act3Constants.REVEAL_SECONDS + Act3Constants.TORCH_DYING_SECONDS;
        double fadeIn = Act3Constants.FRIGHT_BREATHING_FADE_IN_SECONDS;
        double fadeOut = Act3Constants.FRIGHT_BREATHING_FADE_OUT_SECONDS;
        double t = frightBreathingElapsedSec;

        if (t < fadeIn) {
            return t / fadeIn;
        }
        if (t >= totalSec) {
            return 0.0;
        }
        if (t > totalSec - fadeOut) {
            return Math.max(0.0, (totalSec - t) / fadeOut);
        }
        return 1.0;
    }

    private void stopFrightBreathing() {
        if (frightBreathingLoop != null) {
            frightBreathingLoop.stop();
            frightBreathingLoop = null;
        }
        frightBreathingElapsedSec = 0.0;
    }

    private void startStalkFootsteps(boolean pursuit) {
        if (stalkFootstepsLoop != null) {
            return;
        }
        double baseVolume = pursuit
                ? Act3Constants.ENTITY_PURSUIT_FOOTSTEPS_MAX_VOLUME
                : Act3Constants.ENTITY_STALK_FOOTSTEPS_MAX_VOLUME;
        stalkFootstepsLoop = Act3Sfx.playAct2Looping(
                Act3Constants.ENTITY_STALK_FOOTSTEPS_SFX,
                baseVolume);
        if (stalkFootstepsLoop != null) {
            stalkFootstepsLoop.setVolumeMultiplier(0.0);
        }
    }

    private void stopStalkAudio() {
        if (stalkFootstepsLoop != null) {
            stalkFootstepsLoop.stop();
            stalkFootstepsLoop = null;
        }
    }

    private void startPursuitIntense() {
        stopPursuitIntense();
        pursuitIntenseLoop = Act3Sfx.playAct3Looping(
                Act3Constants.PURSUIT_INTENSE_SFX,
                Act3Constants.PURSUIT_INTENSE_VOLUME);
    }

    private void stopPursuitIntense() {
        if (pursuitIntenseLoop != null) {
            pursuitIntenseLoop.stop();
            pursuitIntenseLoop = null;
        }
    }

    private void tickStalkAudio(CameraManager camera) {
        if (darkPhase != DarkPhase.EXPLORING) {
            stopStalkAudio();
            return;
        }
        boolean pursuit = hasFixerBottle();
        boolean lightInFlight = glowsticks.hasLightInFlight();
        if (!entityStalker.isHunting(lightInFlight)) {
            stopStalkAudio();
            nailScrapePlayedThisApproach = false;
            return;
        }

        double dist = entityStalker.distanceToPlayer(camera.getX(), camera.getZ());
        double volume = computeStalkAudioVolume(dist, pursuit);
        if (volume <= 0.01) {
            stopStalkAudio();
            nailScrapePlayedThisApproach = false;
            return;
        }

        startStalkFootsteps(pursuit);
        if (stalkFootstepsLoop != null) {
            stalkFootstepsLoop.setVolumeMultiplier(volume);
        }

        if (!nailScrapePlayedThisApproach && dist <= Act3Constants.ENTITY_NEAR_DISTANCE) {
            nailScrapePlayedThisApproach = true;
            double nailVolume = pursuit
                    ? Act3Constants.ENTITY_PURSUIT_NAIL_VOLUME
                    : Act3Constants.ENTITY_STALK_NAIL_VOLUME;
            Act3Sfx.playAct2(Act3Constants.ENTITY_STALK_NAIL_SFX, nailVolume);
        }
    }

    private static double computeStalkAudioVolume(double distance, boolean pursuit) {
        double startDistance = pursuit
                ? Act3Constants.ENTITY_PURSUIT_FOOTSTEPS_START_DISTANCE
                : Act3Constants.ENTITY_STALK_AUDIO_START_DISTANCE;
        double fullDistance = pursuit
                ? Act3Constants.ENTITY_PURSUIT_FOOTSTEPS_FULL_DISTANCE
                : Act3Constants.ENTITY_STALK_AUDIO_FULL_DISTANCE;
        if (distance > startDistance) {
            return 0.0;
        }
        if (distance <= fullDistance) {
            return 1.0;
        }
        double span = startDistance - fullDistance;
        double t = (startDistance - distance) / span;
        double volume = t * t;
        if (pursuit) {
            volume = Math.max(Act3Constants.ENTITY_PURSUIT_FOOTSTEPS_MIN_VOLUME, volume);
        }
        return volume;
    }

    private void beginCapture(CameraManager camera) {
        darkPhase = DarkPhase.CAPTURE_HOLD;
        captureElapsedSec = 0;
        scareFlinchStrength = 1.0;
        entityPendingVignettePulse = Act3Constants.ENTITY_CAPTURE_VIGNETTE_PULSE;
        stopStalkAudio();
        stopPursuitIntense();

        double[] pose = computeCapturePose(camera);
        double towardX = camera.getX() - pose[0];
        double towardZ = camera.getZ() - pose[1];
        double len = Math.hypot(towardX, towardZ);
        if (len > 1e-6) {
            towardX /= len;
            towardZ /= len;
        } else {
            Point3D view = camera.getViewDirection();
            towardX = view.getX();
            towardZ = view.getZ();
        }

        world.setEntityCapturePose(pose[0], pose[1], towardX, towardZ, 1.28);
        fireCaptureScream();
        camera.triggerShake(
                Act3Constants.ENTITY_CAPTURE_FLINCH_SHAKE_INTENSITY,
                Act3Constants.ENTITY_CAPTURE_FLINCH_SHAKE_SECONDS);
    }

    private void tickCapture(CameraManager camera, double deltaSec) {
        captureElapsedSec += deltaSec;
        decayScareFlinch(deltaSec);
        double[] pose = computeCapturePose(camera);
        double towardX = camera.getX() - pose[0];
        double towardZ = camera.getZ() - pose[1];
        double len = Math.hypot(towardX, towardZ);
        if (len > 1e-6) {
            towardX /= len;
            towardZ /= len;
        }
        world.setEntityCapturePose(pose[0], pose[1], towardX, towardZ, 1.28);

        if (captureElapsedSec >= Act3Constants.ENTITY_CAPTURE_HOLD_SECONDS) {
            darkPhase = DarkPhase.DEAD;
            world.endEntityCapture();
            onPlayerCaptured.run();
        }
    }

    private void decayScareFlinch(double deltaSec) {
        if (scareFlinchStrength > 0.0) {
            scareFlinchStrength = Math.max(
                    0.0,
                    scareFlinchStrength - deltaSec * Act2Constants.ENTITY_JUMPSCARE_FLINCH_DECAY_RATE);
        }
    }

    private double[] computeCapturePose(CameraManager camera) {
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
        double holdDist = Math.min(Act3Constants.ENTITY_CAPTURE_FRONT_DISTANCE, wallAhead - 0.55);
        holdDist = Math.max(Act3Constants.ENTITY_CAPTURE_MIN_FRONT_DISTANCE, holdDist);
        return new double[] { px + viewX * holdDist, pz + viewZ * holdDist };
    }

    private static double rayDistanceToRoomEdge(double originX, double originZ, double dirX, double dirZ) {
        double margin = 0.75;
        double maxX = Act3Constants.ROOM_HALF_X - margin;
        double maxZ = Act3Constants.ROOM_HALF_Z - margin;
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

    public void tick(CameraManager camera, InputHandler input, double deltaSec) {
        if (entryPhase == EntryPhase.DARK) {
            switch (darkPhase) {
                case EXPLORING -> {
                    if (input.consumeInteractPressed()) {
                        if (hasFixerBottle()) {
                            tryEscapeThroughDoor(camera);
                        } else {
                            tryPickupFixer(camera);
                        }
                    }
                    glowsticks.tick(deltaSec, world.getColliders());
                    if (entityStalker.tick(
                            deltaSec,
                            camera.getX(),
                            camera.getZ(),
                            glowsticks.hasLightInFlight())) {
                        beginCapture(camera);
                    } else {
                        tickStalkAudio(camera);
                    }
                }
                case CAPTURE_HOLD -> tickCapture(camera, deltaSec);
                case ESCAPING -> { }
                case DEAD -> { }
            }
            return;
        }
        if (entryPhase == EntryPhase.IDLE) {
            return;
        }
        if (isInFrightBeat()) {
            tickFrightBreathing(deltaSec);
        }
        entryElapsedSec += deltaSec;
        switch (entryPhase) {
            case DOOR_SLAM -> {
                if (entryElapsedSec >= Act3Constants.ENTRANCE_DOOR_SLAM_SECONDS) {
                    entryPhase = EntryPhase.REVEAL;
                    entryElapsedSec = 0;
                    startFrightBreathing();
                }
            }
            case REVEAL -> {
                if (entryElapsedSec >= Act3Constants.REVEAL_SECONDS) {
                    entryPhase = EntryPhase.TORCH_DYING;
                    entryElapsedSec = 0;
                    world.setEntityRevealLit(false);
                    torchDyingStopper = Act3Sfx.playAct1Stoppable(
                            Act3Constants.TORCH_DYING_SFX,
                            Act3Constants.TORCH_DYING_SFX_VOLUME);
                }
            }
            case TORCH_DYING -> {
                if (entryElapsedSec >= Act3Constants.TORCH_DYING_SECONDS) {
                    enterDarkness();
                }
            }
            default -> {
            }
        }
    }

    public boolean tryThrowGlowstick(CameraManager camera) {
        if (entryPhase != EntryPhase.DARK || darkPhase != DarkPhase.EXPLORING) {
            return false;
        }
        return glowsticks.tryThrow(camera, world.getColliders());
    }

    public boolean isGlowstickOnCooldown() {
        return glowsticks.isOnCooldown();
    }

    public double getGlowstickCooldownSec() {
        return glowsticks.getCooldownRemainingSec();
    }

    public boolean hasGlowstickLightInFlight() {
        return glowsticks.hasLightInFlight();
    }

    public boolean isMovementBlocked() {
        return entryPhase == EntryPhase.DOOR_SLAM
                || entryPhase == EntryPhase.REVEAL
                || entryPhase == EntryPhase.TORCH_DYING
                || darkPhase != DarkPhase.EXPLORING;
    }

    public boolean isPlayerDead() {
        return entryPhase == EntryPhase.DARK && darkPhase == DarkPhase.DEAD;
    }

    public boolean isInCaptureHold() {
        return entryPhase == EntryPhase.DARK && darkPhase == DarkPhase.CAPTURE_HOLD;
    }

    /** Jumpscare hold, death screen, and post-escape end card — no mouse look. */
    public boolean isLookBlocked() {
        return isInCaptureHold() || isPlayerDead() || hasEscaped();
    }

    public double getScareFlinchStrength() {
        return scareFlinchStrength;
    }

    public double consumeEntityVignettePulse() {
        double pulse = entityPendingVignettePulse;
        entityPendingVignettePulse = 0.0;
        return pulse;
    }

    public boolean isInFrightBeat() {
        return entryPhase == EntryPhase.REVEAL || entryPhase == EntryPhase.TORCH_DYING;
    }

    public double getAtmospherePressure() {
        if (isInCaptureHold()) {
            return Act3Constants.ENTITY_CAPTURE_ATMOSPHERE_PRESSURE;
        }
        if (isInFrightBeat()) {
            return Act3Constants.FRIGHT_ATMOSPHERE_PRESSURE;
        }
        if (isInDarkPhase() && entityStalker.isHunting(!glowsticks.hasLightInFlight())) {
            return Act3Constants.ENTITY_HUNT_ATMOSPHERE_PRESSURE;
        }
        return 1.0;
    }

    public boolean isEntityNearPlayer(CameraManager camera) {
        return isInDarkPhase()
                && darkPhase == DarkPhase.EXPLORING
                && entityStalker.isNearPlayer(camera.getX(), camera.getZ());
    }

    public boolean hasFixerBottle() {
        return fixerState == FixerState.PICKED_UP;
    }

    public boolean canPickupFixer(CameraManager camera) {
        if (!isInDarkPhase() || darkPhase != DarkPhase.EXPLORING || fixerState != FixerState.ON_SHELF) {
            return false;
        }
        Act3WorldBuilder.FixerBottleAnchor anchor = world.getFixerAnchor();
        if (anchor == null) {
            return false;
        }
        return isAimedAt(
                anchor.x(),
                anchor.y(),
                anchor.z(),
                camera,
                Act3Constants.FIXER_INTERACT_DISTANCE,
                Act3Constants.FIXER_INTERACT_LOOK_DOT);
    }

    private boolean tryPickupFixer(CameraManager camera) {
        if (!canPickupFixer(camera)) {
            return false;
        }
        fixerState = FixerState.PICKED_UP;
        world.setFixerBottleVisible(false);
        world.setExitCrackLit(true);
        entityStalker.setPursuitMode(true);
        Act3Sfx.playAct2(Act3Constants.FIXER_PICKUP_SFX, Act3Constants.FIXER_PICKUP_VOLUME);
        startPursuitIntense();
        stopStalkAudio();
        onFixerPickedUp.run();
        return true;
    }

    public double distanceToEntranceDoor(double playerX, double playerZ) {
        Act3WorldBuilder.EntranceDoorAnchor anchor = world.getEntranceDoorAnchor();
        if (anchor == null) {
            return Double.MAX_VALUE;
        }
        double dx = anchor.x() - playerX;
        double dz = anchor.z() - playerZ;
        return Math.hypot(dx, dz);
    }

    public boolean isNearEntranceDoor(CameraManager camera) {
        return hasFixerBottle()
                && distanceToEntranceDoor(camera.getX(), camera.getZ()) <= Act3Constants.ENTRANCE_DOOR_NEAR_DISTANCE;
    }

    public boolean canEscapeThroughDoor(CameraManager camera) {
        if (!isInDarkPhase() || darkPhase != DarkPhase.EXPLORING || !hasFixerBottle()) {
            return false;
        }
        Act3WorldBuilder.EntranceDoorAnchor anchor = world.getEntranceDoorAnchor();
        if (anchor == null) {
            return false;
        }
        return isAimedAt(
                anchor.x(),
                anchor.y(),
                anchor.z(),
                camera,
                Act3Constants.ENTRANCE_DOOR_INTERACT_DISTANCE,
                Act3Constants.ENTRANCE_DOOR_INTERACT_LOOK_DOT);
    }

    private boolean tryEscapeThroughDoor(CameraManager camera) {
        if (!canEscapeThroughDoor(camera)) {
            return false;
        }
        darkPhase = DarkPhase.ESCAPING;
        stopStalkAudio();
        stopPursuitIntense();
        world.playEntranceDoorOpen();
        Act3Sfx.playAct2(
                Act3Constants.ENTRANCE_DOOR_OPEN_SFX,
                Act3Constants.ENTRANCE_DOOR_OPEN_VOLUME);
        onEscape.run();
        return true;
    }

    public boolean hasEscaped() {
        return entryPhase == EntryPhase.DARK && darkPhase == DarkPhase.ESCAPING;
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

    public boolean isEntityHunting() {
        return isInDarkPhase()
                && darkPhase == DarkPhase.EXPLORING
                && entityStalker.isHunting(!glowsticks.hasLightInFlight());
    }

    /** Inner-voice lines while the player stares at the Entity — hidden once the torch flickers. */
    public String getFrightRevealText() {
        if (entryPhase != EntryPhase.REVEAL) {
            return "";
        }
        String[] lines = Act3Constants.FRIGHT_REVEAL_LINES;
        double[] at = Act3Constants.FRIGHT_REVEAL_LINE_AT_SECONDS;
        String current = lines[0];
        for (int i = 0; i < lines.length && i < at.length; i++) {
            if (entryElapsedSec >= at[i]) {
                current = lines[i];
            }
        }
        return current;
    }

    public boolean isFlashlightAllowed() {
        return entryPhase != EntryPhase.DARK;
    }

    public boolean isInEntryPhase() {
        return entryPhase == EntryPhase.IDLE
                || entryPhase == EntryPhase.DOOR_SLAM
                || entryPhase == EntryPhase.REVEAL
                || entryPhase == EntryPhase.TORCH_DYING;
    }

    public boolean isInDarkPhase() {
        return entryPhase == EntryPhase.DARK;
    }

    public boolean isInRevealPhase() {
        return entryPhase == EntryPhase.REVEAL;
    }

    public boolean isInDoorSlamPhase() {
        return entryPhase == EntryPhase.DOOR_SLAM;
    }

    public boolean isInTorchDyingPhase() {
        return entryPhase == EntryPhase.TORCH_DYING;
    }

    /** Full torch when stable; hard blinks while dying; off in dark. */
    public double getTorchBrightnessMultiplier() {
        return switch (entryPhase) {
            case IDLE, DOOR_SLAM, REVEAL -> 1.0;
            case TORCH_DYING -> {
                double progress = entryElapsedSec / Act3Constants.TORCH_DYING_SECONDS;
                if (progress >= 1.0) {
                    yield 0.0;
                }
                double interval = Act3Constants.TORCH_DYING_BLINK_INTERVAL * (1.0 - progress * 0.25);
                boolean lit = ((int) (entryElapsedSec / Math.max(interval, 0.08)) % 2) == 0;
                if (!lit) {
                    yield 0.0;
                }
                yield Math.max(0.12, 1.0 - progress * 0.45);
            }
            default -> 0.0;
        };
    }
}
