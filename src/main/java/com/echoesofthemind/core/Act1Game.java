package com.echoesofthemind.core;

import com.echoesofthemind.GameConstants;
import com.echoesofthemind.camera.CameraManager;
import com.echoesofthemind.input.InputHandler;
import com.echoesofthemind.interaction.InteractionController;
import com.echoesofthemind.puzzle.PuzzleProgress;
import com.echoesofthemind.ui.HudOverlay;
import com.echoesofthemind.world.WorldBuilder;
import javafx.scene.AmbientLight;
import javafx.scene.Group;
import javafx.scene.PointLight;
import javafx.scene.Scene;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;


public class Act1Game {

    private final StackPane viewStack = new StackPane();
    private final SubScene subScene;
    private final HudOverlay hud = new HudOverlay();
    private final InputHandler inputHandler = new InputHandler();
    private final GameLoop gameLoop;

    public Act1Game() {
        WorldBuilder worldBuilder = new WorldBuilder();
        CameraManager cameraManager = new CameraManager();
        PuzzleProgress puzzleProgress = new PuzzleProgress();
        InteractionController interaction = new InteractionController(worldBuilder, puzzleProgress);

        AmbientLight ambient = new AmbientLight(
                Color.color(GameConstants.AMBIENT_LEVEL, GameConstants.AMBIENT_LEVEL * 0.9, GameConstants.AMBIENT_LEVEL * 1.1));
        PointLight flashlight = new PointLight(Color.color(
                GameConstants.FLASHLIGHT_R,
                GameConstants.FLASHLIGHT_G,
                GameConstants.FLASHLIGHT_B));
        flashlight.setConstantAttenuation(GameConstants.FLASHLIGHT_CONSTANT_ATTENUATION);
        flashlight.setLinearAttenuation(GameConstants.FLASHLIGHT_LINEAR_ATTENUATION);
        flashlight.setQuadraticAttenuation(GameConstants.FLASHLIGHT_QUADRATIC_ATTENUATION);
        flashlight.setMaxRange(GameConstants.FLASHLIGHT_MAX_RANGE);

        Group scene3D = new Group();
        scene3D.getChildren().addAll(
                ambient,
                flashlight,
                worldBuilder.getWorldRoot(),
                cameraManager.getCameraRig());

        subScene = new SubScene(
                scene3D,
                GameConstants.VIEW_WIDTH,
                GameConstants.VIEW_HEIGHT,
                true,
                SceneAntialiasing.BALANCED);
        subScene.setFill(Color.BLACK);
        subScene.setCamera(cameraManager.getCamera());

        cameraManager.setColliders(worldBuilder.getColliders());
        
        cameraManager.setSpawn(0, 1.5, 0);

        viewStack.getChildren().addAll(subScene, hud.getRoot());
        StackPane.setAlignment(hud.getRoot(), javafx.geometry.Pos.CENTER);
        hud.getRoot().setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        gameLoop = new GameLoop(cameraManager, inputHandler, interaction, hud, flashlight, worldBuilder);
    }

    public StackPane getViewStack() {
        return viewStack;
    }

    public void start(Scene scene) {
        inputHandler.attach(scene, subScene);
        gameLoop.start();
    }

    public void requestPointerLock() {
        javafx.application.Platform.runLater(inputHandler::requestPointerLock);
    }
}
