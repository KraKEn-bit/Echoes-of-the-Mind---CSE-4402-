package com.echoesofthemind.core;

import com.echoesofthemind.Act2Constants;
import com.echoesofthemind.Act3Constants;
import com.echoesofthemind.Act4Constants;
import com.echoesofthemind.GameConstants;
import com.echoesofthemind.audio.Act2Sfx;
import com.echoesofthemind.audio.Act3Sfx;
import com.echoesofthemind.audio.AmbientAudio;
import com.echoesofthemind.audio.SfxPlayer;
import com.echoesofthemind.camera.CameraManager;
import com.echoesofthemind.input.InputHandler;
import com.echoesofthemind.interaction.Act2InteractionController;
import com.echoesofthemind.interaction.Act3InteractionController;
import com.echoesofthemind.interaction.Act4InteractionController;
import com.echoesofthemind.interaction.InteractionController;
import com.echoesofthemind.puzzle.PuzzleProgress;
import com.echoesofthemind.ui.HudOverlay;
import com.echoesofthemind.ui.ScreenFadeOverlay;
import com.echoesofthemind.world.Act2WorldBuilder;
import com.echoesofthemind.world.Act3WorldBuilder;
import com.echoesofthemind.world.Act4WorldBuilder;
import com.echoesofthemind.world.WorldBuilder;
import javafx.animation.AnimationTimer;
import javafx.scene.AmbientLight;
import javafx.scene.Group;
import javafx.scene.PointLight;
import javafx.scene.Scene;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

/** Owns the view stack and transitions between acts. */
public class GameSession {

    private final StackPane viewStack = new StackPane();
    private final Group scene3D = new Group();
    private final SubScene subScene;
    private final HudOverlay hud = new HudOverlay();
    private final ScreenFadeOverlay fade = new ScreenFadeOverlay();
    private final CameraManager camera = new CameraManager();
    private final InputHandler input = new InputHandler();
    private final PointLight flashlight = createFlashlight();
    private final AmbientLight ambient = new AmbientLight(Color.color(
            GameConstants.AMBIENT_LEVEL,
            GameConstants.AMBIENT_LEVEL * 0.9,
            GameConstants.AMBIENT_LEVEL * 1.1));

    private final Group worldSlot = new Group();

    private AnimationTimer activeLoop;
    private InteractionController act1Interaction;
    private boolean inAct2;
    private boolean inAct3;
    private boolean inAct4;
    private boolean transitioning;

    /** Which act loads on startup. Full game always starts at Act 1. */
    public enum StartAct {
        ACT1,
        /** Skip Act 1 for layout / horror tuning — transition code stays in {@link #beginTransitionToAct2()}. */
        ACT2_DEV,
        /** Skip to Act 3 storehouse — entry slam + torch reveal play on start. */
        ACT3_DEV,
        /** Skip to Act 4 darkroom — post-escape pour-fix beat. */
        ACT4_DEV
    }

    public GameSession() {
        this(StartAct.ACT1);
    }

    public GameSession(StartAct startAct) {
        scene3D.getChildren().addAll(ambient, flashlight, worldSlot, camera.getCameraRig());

        subScene = new SubScene(
                scene3D,
                GameConstants.VIEW_WIDTH,
                GameConstants.VIEW_HEIGHT,
                true,
                SceneAntialiasing.BALANCED);
        subScene.setFill(Color.BLACK);
        subScene.setCamera(camera.getCamera());
        subScene.widthProperty().bind(viewStack.widthProperty());
        subScene.heightProperty().bind(viewStack.heightProperty());

        viewStack.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        viewStack.getChildren().addAll(subScene, hud.getRoot(), fade.getRoot());
        StackPane.setAlignment(hud.getRoot(), javafx.geometry.Pos.CENTER);
        hud.getRoot().prefWidthProperty().bind(viewStack.widthProperty());
        hud.getRoot().prefHeightProperty().bind(viewStack.heightProperty());
        hud.getRoot().setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        StackPane.setAlignment(fade.getRoot(), javafx.geometry.Pos.CENTER);
        fade.getRoot().prefWidthProperty().bind(viewStack.widthProperty());
        fade.getRoot().prefHeightProperty().bind(viewStack.heightProperty());
        fade.getRoot().setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        if (startAct == StartAct.ACT2_DEV) {
            mountAct2Direct();
        } else if (startAct == StartAct.ACT3_DEV) {
            mountAct3Direct();
        } else if (startAct == StartAct.ACT4_DEV) {
            mountAct4Direct();
        } else {
            mountAct1();
        }
    }

    public StackPane getViewStack() {
        return viewStack;
    }

    public void start(Scene scene) {
        input.attach(scene, subScene);
        if (activeLoop != null) {
            activeLoop.start();
        }
    }

    public void requestPointerLock() {
        javafx.application.Platform.runLater(input::requestPointerLock);
    }

    public boolean isInAct2() {
        return inAct2;
    }

    public boolean isInAct3() {
        return inAct3;
    }

    public boolean isInAct4() {
        return inAct4;
    }

    private void mountAct1() {
        stopActiveLoop();
        inAct2 = false;
        inAct3 = false;
        inAct4 = false;
        act4Loop = null;
        AmbientAudio.stopWindLoop();
        AmbientAudio.stopAct4Bgm();
        hud.resetAtmosphere();
        hud.prepareAct4Finale();
        setAct1Ambient();
        applyAct1FlashlightMode();
        flashlight.setLightOn(true);
        flashlight.setColor(Color.color(
                GameConstants.FLASHLIGHT_R,
                GameConstants.FLASHLIGHT_G,
                GameConstants.FLASHLIGHT_B));
        camera.setRoomBounds(GameConstants.ROOM_HALF_SIZE, GameConstants.ROOM_HALF_SIZE);

        WorldBuilder world = new WorldBuilder();
        worldSlot.getChildren().setAll(world.getWorldRoot());

        PuzzleProgress puzzle = new PuzzleProgress();
        act1Interaction = new InteractionController(world, puzzle);
        act1Interaction.setOnLeaveBedroom(this::beginTransitionToAct2);

        camera.setColliders(world.getColliders());
        camera.setSpawn(0, 1.5, 0);

        activeLoop = new GameLoop(camera, input, act1Interaction, hud, flashlight, world);
        activeLoop.start();
    }

    private Act2WorldBuilder act2World;

    /** Dev entry — same world as post-transition Act 2, without playing Act 1 first. */
    private void mountAct2Direct() {
        mountAct2();
        if (act2World != null) {
            act2World.setBedroomDoorClosed();
        }
        AmbientAudio.startAct2Ambience();
        if (activeLoop instanceof Act2GameLoop act2Loop) {
            act2Loop.showEntryHint();
        }
    }

    private void mountAct2() {
        inAct2 = true;
        inAct3 = false;
        inAct4 = false;
        AmbientAudio.stopAct4Bgm();
        camera.setRoomBounds(Act2Constants.ROOM_HALF_X, Act2Constants.ROOM_HALF_Z);

        Act2WorldBuilder world = new Act2WorldBuilder();
        act2World = world;
        worldSlot.getChildren().setAll(world.getWorldRoot());

        setAct2Ambient();
        applyAct2FlashlightMode();
        flashlight.setColor(Color.color(
                Act2Constants.FLASHLIGHT_R,
                Act2Constants.FLASHLIGHT_G,
                Act2Constants.FLASHLIGHT_B));
        camera.setColliders(world.getColliders());
        camera.setSpawn(Act2Constants.SPAWN_X, Act2Constants.SPAWN_Z, Act2Constants.SPAWN_YAW);

        stopActiveLoop();
        Act2InteractionController interaction = new Act2InteractionController(world);
        interaction.setOnStorehouseExit(this::beginTransitionToAct3);
        activeLoop = new Act2GameLoop(camera, input, hud, flashlight, interaction);
        activeLoop.start();
    }

    private Act3WorldBuilder act3World;
    private Act3InteractionController act3Interaction;
    private Act3GameLoop act3Loop;
    private boolean act3RetryPending;
    private boolean act3EscapeEndVisible;

    private void mountAct3() {
        inAct2 = false;
        inAct3 = true;
        inAct4 = false;
        AmbientAudio.stopAct4Bgm();
        camera.setRoomBounds(Act3Constants.ROOM_HALF_X, Act3Constants.ROOM_HALF_Z);

        Act3WorldBuilder world = new Act3WorldBuilder();
        act3World = world;
        worldSlot.getChildren().setAll(world.getWorldRoot());

        setAct3RevealAmbient();
        applyAct3FlashlightMode();
        flashlight.setLightOn(true);
        flashlight.setColor(Color.color(
                Act3Constants.FLASHLIGHT_R,
                Act3Constants.FLASHLIGHT_G,
                Act3Constants.FLASHLIGHT_B));

        camera.setColliders(world.getColliders());
        camera.setSpawn(Act3Constants.SPAWN_X, Act3Constants.SPAWN_Z, Act3Constants.SPAWN_YAW);

        stopActiveLoop();
        Act3InteractionController interaction = new Act3InteractionController(world);
        act3Interaction = interaction;
        interaction.setOnEnterDarkness(this::enterAct3Darkness);
        interaction.setOnPlayerCaptured(this::handleAct3PlayerCaptured);
        interaction.setOnEscape(this::beginTransitionToAct4);
        Act3GameLoop loop = new Act3GameLoop(camera, input, hud, flashlight, interaction);
        loop.setOnRetryAfterDeath(this::retryAct3FullEntry);
        act3Loop = loop;
        activeLoop = loop;
        activeLoop.start();
    }

    /** Dev entry — same entry beat as the Act 2 → 3 transition. */
    private void mountAct3Direct() {
        mountAct3();
        triggerAct3EntryBeat();
    }

    private void triggerAct3EntryBeat() {
        if (act3World != null) {
            act3World.playEntranceDoorSlam();
        }
        Act3Sfx.playAct2(
                Act3Constants.ENTRANCE_DOOR_SLAM_SFX,
                Act3Constants.ENTRANCE_DOOR_SLAM_VOLUME);
        if (activeLoop instanceof Act3GameLoop act3Loop) {
            act3Loop.beginEntrySequence();
        }
    }

    private void enterAct3Darkness() {
        setAct3DarkAmbient();
        flashlight.setLightOn(false);
        if (activeLoop instanceof Act3GameLoop act3Loop) {
            act3Loop.showTransientHint(Act3Constants.DARK_HINT_MS, Act3Constants.DARK_HINT);
        }
    }

    private void handleAct3PlayerCaptured() {
        input.releasePointerLock();
        hud.setGameOverVisible(false);
        fade.fadeToBlack(Act3Constants.ENTITY_CAPTURE_FADE_SECONDS, () -> {
            fade.snapClear();
            hud.setGameOverVisible(true);
            Act3Sfx.playAct2(
                    Act3Constants.GAME_OVER_MUSIC_SFX,
                    Act3Constants.GAME_OVER_MUSIC_VOLUME);
        });
    }

    private void beginTransitionToAct4() {
        if (transitioning) {
            return;
        }
        transitioning = true;
        input.releasePointerLock();
        SfxPlayer.stopAll();
        fade.fadeToBlack(Act4Constants.ACT3_TO_ACT4_FADE_SECONDS, () -> {
            act3EscapeEndVisible = false;
            if (act3Loop != null) {
                act3Loop.setEscapeEndScreenVisible(false);
            }
            hud.setNotePanelVisible(false);
            hud.setInteractHintVisible(false);
            mountAct4();
            fade.fadeFromBlack(Act2Constants.SCREEN_FADE_SECONDS, () -> {
                transitioning = false;
                if (activeLoop instanceof Act4GameLoop act4Loop) {
                    act4Loop.beginArrivalSequence();
                }
                requestPointerLock();
            });
        });
    }

    private Act4WorldBuilder act4World;
    private Act4GameLoop act4Loop;

    private void mountAct4() {
        inAct2 = false;
        inAct3 = false;
        inAct4 = true;

        AmbientAudio.stopWindLoop();
        AmbientAudio.startAct4Bgm();

        Act4WorldBuilder world = new Act4WorldBuilder();
        act4World = world;
        worldSlot.getChildren().setAll(world.getWorldRoot());

        setAct4DarkroomAmbient();
        flashlight.setLightOn(false);

        camera.setRoomBounds(Act4Constants.ROOM_HALF, Act4Constants.ROOM_HALF);
        camera.setColliders(world.getColliders());
        camera.setSpawn(Act4Constants.SPAWN_X, Act4Constants.SPAWN_Z, Act4Constants.SPAWN_YAW);

        stopActiveLoop();
        Act4InteractionController interaction = new Act4InteractionController(world);
        Act4GameLoop loop = new Act4GameLoop(camera, input, hud, interaction);
        loop.setOnRetry(this::retryAct4);
        loop.setFinaleHost(new Act4GameLoop.FinaleHost() {
            @Override
            public void beginBlackout() {
                AmbientAudio.stopAct4Bgm();
            }

            @Override
            public void tickBlackoutFlicker(double level, double flickerTimeSec) {
                act4World.setDarkroomLightLevel(level, flickerTimeSec);
                ambient.setColor(Color.color(
                        Act4Constants.DARKROOM_AMBIENT_R * level,
                        Act4Constants.DARKROOM_AMBIENT_G * level,
                        Act4Constants.DARKROOM_AMBIENT_B * level));
            }

            @Override
            public void enterBlackoutSilence() {
                act4World.setDarkroomLightsEnabled(false);
                ambient.setColor(Color.BLACK);
                fade.fadeToBlack(1.1, null);
            }

            @Override
            public void revealJumpscare() {
                fade.fadeFromBlack(Act4Constants.ACT4_JUMPSCARE_REVEAL_FADE_SECONDS, null);
            }

            @Override
            public void beginFinaleCard(Runnable whenReadyForReveal) {
                fade.fadeToBlack(Act4Constants.ACT4_FINALE_FADE_TO_BLACK_SECONDS, () ->
                        fade.fadeFromBlack(
                                Act4Constants.ACT4_FINALE_FADE_FROM_BLACK_SECONDS,
                                whenReadyForReveal));
            }
        });
        act4Loop = loop;
        activeLoop = loop;
        activeLoop.start();
    }

    private void mountAct4Direct() {
        mountAct4();
        fade.snapClear();
        if (act4Loop != null) {
            act4Loop.beginArrivalSequence();
        }
    }

    private void retryAct4() {
        if (!inAct4 || act4Loop == null || transitioning) {
            return;
        }
        transitioning = true;
        input.releasePointerLock();
        stopActiveLoop();
        act4Loop = null;
        inAct4 = false;
        hud.prepareAct4Finale();
        hud.resetAtmosphere();
        hud.setNotePanelVisible(false);
        hud.setGameOverVisible(false);
        SfxPlayer.stopAll();
        AmbientAudio.stopWindLoop();
        AmbientAudio.stopAct4Bgm();
        fade.snapBlack();
        mountAct1();
        transitioning = false;
        fade.fadeFromBlack(Act4Constants.ACT4_RETRY_FADE_SECONDS, null);
    }

    private void retryAct3FullEntry() {
        if (!inAct3 || act3Interaction == null || act3Loop == null || transitioning || act3RetryPending) {
            return;
        }
        boolean fromGameOver = act3Interaction.isPlayerDead() && hud.isGameOverVisible();
        if (!fromGameOver && !act3EscapeEndVisible) {
            return;
        }

        act3RetryPending = true;
        act3EscapeEndVisible = false;
        act3Loop.setEscapeEndScreenVisible(false);
        hud.setGameOverVisible(false);
        hud.setNotePanelVisible(false);
        SfxPlayer.stopAll();
        fade.snapBlack();

        if (act3World != null) {
            act3World.setEntranceDoorClosed();
        }
        camera.setSpawn(Act3Constants.SPAWN_X, Act3Constants.SPAWN_Z, Act3Constants.SPAWN_YAW);
        act3Interaction.restartForFullEntry();
        setAct3RevealAmbient();
        applyAct3FlashlightMode();
        flashlight.setLightOn(true);
        flashlight.setColor(Color.color(
                Act3Constants.FLASHLIGHT_R,
                Act3Constants.FLASHLIGHT_G,
                Act3Constants.FLASHLIGHT_B));
        act3Loop.clearTransientHint();

        fade.fadeFromBlack(Act3Constants.ACT3_RETRY_FADE_SECONDS, () -> {
            act3RetryPending = false;
            triggerAct3EntryBeat();
            requestPointerLock();
        });
    }

    private void beginTransitionToAct3() {
        if (transitioning) {
            return;
        }
        transitioning = true;
        input.releasePointerLock();
        stopActiveLoop();
        AmbientAudio.duckAmbient(0.0);
        fade.fadeToBlack(Act2Constants.ACT3_EXIT_FADE_SECONDS, () -> {
            AmbientAudio.stopWindLoop();
            hud.setInteractHintVisible(false);
            mountAct3();
            fade.fadeFromBlack(Act2Constants.SCREEN_FADE_SECONDS, () -> {
                transitioning = false;
                triggerAct3EntryBeat();
                requestPointerLock();
            });
        });
    }

    private void beginTransitionToAct2() {
        if (transitioning || inAct2 || act1Interaction == null) {
            return;
        }
        transitioning = true;
        input.releasePointerLock();
        stopActiveLoop();

        Act2Sfx.play("wood door open.mp3");
        fade.fadeToBlack(() -> {
            AmbientAudio.stopWindLoop();
            mountAct2();
            fade.fadeFromBlack(() -> {
                transitioning = false;
                Act2Sfx.play("door-slam-heavy.wav");
                if (act2World != null) {
                    act2World.playBedroomDoorSlam();
                }
                AmbientAudio.startAct2Ambience();
                if (activeLoop instanceof Act2GameLoop act2Loop) {
                    act2Loop.showEntryHint();
                }
                requestPointerLock();
            });
        });
    }

    private void stopActiveLoop() {
        if (activeLoop != null) {
            activeLoop.stop();
            activeLoop = null;
        }
    }

    private void setAct3RevealAmbient() {
        ambient.setColor(Color.color(
                Act3Constants.REVEAL_AMBIENT_R,
                Act3Constants.REVEAL_AMBIENT_G,
                Act3Constants.REVEAL_AMBIENT_B));
    }

    private void setAct3DarkAmbient() {
        ambient.setColor(Color.color(
                Act3Constants.DARK_AMBIENT_R,
                Act3Constants.DARK_AMBIENT_G,
                Act3Constants.DARK_AMBIENT_B));
    }

    private void setAct4DarkroomAmbient() {
        ambient.setColor(Color.color(
                Act4Constants.DARKROOM_AMBIENT_R,
                Act4Constants.DARKROOM_AMBIENT_G,
                Act4Constants.DARKROOM_AMBIENT_B));
    }

    private void setAct1Ambient() {
        ambient.setColor(Color.color(
                GameConstants.AMBIENT_LEVEL,
                GameConstants.AMBIENT_LEVEL * 0.9,
                GameConstants.AMBIENT_LEVEL * 1.1));
    }

    private void applyAct1FlashlightMode() {
        flashlight.setConstantAttenuation(GameConstants.FLASHLIGHT_CONSTANT_ATTENUATION);
        flashlight.setLinearAttenuation(GameConstants.FLASHLIGHT_LINEAR_ATTENUATION);
        flashlight.setQuadraticAttenuation(GameConstants.FLASHLIGHT_QUADRATIC_ATTENUATION);
        flashlight.setMaxRange(GameConstants.FLASHLIGHT_MAX_RANGE);
    }

    private void applyAct3FlashlightMode() {
        flashlight.setConstantAttenuation(Act3Constants.FLASHLIGHT_CONSTANT);
        flashlight.setLinearAttenuation(Act3Constants.FLASHLIGHT_LINEAR);
        flashlight.setQuadraticAttenuation(Act3Constants.FLASHLIGHT_QUADRATIC);
        flashlight.setMaxRange(Act3Constants.FLASHLIGHT_MAX_RANGE);
    }

    private void setAct2Ambient() {
        if (Act2Constants.PLACEMENT_DEBUG_LIGHT) {
            double level = Act2Constants.DEBUG_AMBIENT;
            ambient.setColor(Color.color(level, level * 0.96, level * 0.92));
            return;
        }
        ambient.setColor(Color.color(
                Act2Constants.AMBIENT_R,
                Act2Constants.AMBIENT_G,
                Act2Constants.AMBIENT_B));
    }

    private void applyAct2FlashlightMode() {
        if (Act2Constants.PLACEMENT_DEBUG_LIGHT) {
            flashlight.setConstantAttenuation(0.35);
            flashlight.setLinearAttenuation(0.06);
            flashlight.setQuadraticAttenuation(0.1);
            flashlight.setMaxRange(11.0);
            return;
        }
        flashlight.setConstantAttenuation(Act2Constants.FLASHLIGHT_CONSTANT);
        flashlight.setLinearAttenuation(Act2Constants.FLASHLIGHT_LINEAR);
        flashlight.setQuadraticAttenuation(Act2Constants.FLASHLIGHT_QUADRATIC);
        flashlight.setMaxRange(Act2Constants.FLASHLIGHT_MAX_RANGE);
    }

    private static PointLight createFlashlight() {
        PointLight light = new PointLight(Color.color(
                GameConstants.FLASHLIGHT_R,
                GameConstants.FLASHLIGHT_G,
                GameConstants.FLASHLIGHT_B));
        light.setConstantAttenuation(GameConstants.FLASHLIGHT_CONSTANT_ATTENUATION);
        light.setLinearAttenuation(GameConstants.FLASHLIGHT_LINEAR_ATTENUATION);
        light.setQuadraticAttenuation(GameConstants.FLASHLIGHT_QUADRATIC_ATTENUATION);
        light.setMaxRange(GameConstants.FLASHLIGHT_MAX_RANGE);
        return light;
    }
}
