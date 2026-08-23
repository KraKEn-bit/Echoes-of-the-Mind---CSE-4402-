package com.echoesofthemind.world;

import com.echoesofthemind.GameConstants;
import com.echoesofthemind.assets.ObjLoader;
import com.echoesofthemind.audio.SfxPlayer;
import com.echoesofthemind.puzzle.ClueId;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.PointLight;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.MeshView;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Scale;
import javafx.scene.transform.Translate;
import javafx.util.Duration;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Interpolator;
import javafx.animation.Timeline;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public class WorldBuilder {

    private final Group worldRoot = new Group();
    private final List<CollisionBounds> colliders = new ArrayList<>();
    private final List<InteractableBox> interactableBoxes = new ArrayList<>();

    private Box noteBox;
    private double noteCenterX;
    private double noteCenterY;
    private double noteCenterZ;
    private double noteWidth;
    private double noteHeight;
    private double noteDepth;

    private double doorCenterX;
    private double doorCenterY;
    private double doorCenterZ;
    private double doorHalfW;
    private double doorHalfH;
    private double doorHalfD;

    private Group horrorChairRoot;
    private PointLight chandelierLight;
    private double chandelierBaseR = GameConstants.CHANDELIER_LIGHT_R;
    private double chandelierBaseG = GameConstants.CHANDELIER_LIGHT_G;
    private double chandelierBaseB = GameConstants.CHANDELIER_LIGHT_B;
    private boolean bulbFlickerInProgress;
    private boolean libraryBulbTriggered;
    private boolean libraryChairPending;
    private boolean libraryChairTriggered;
    private PointLight projectorLight;
    private boolean filmHorrorPending;
    private boolean filmHorrorTriggered;

    private Box chandelierShadowPatch;
    private PhongMaterial chandelierShadowMat;
    private boolean act1CompleteWhisperPlayed;

    public WorldBuilder() {
        buildBedroom();
    }

    public Group getWorldRoot() {
        return worldRoot;
    }

    public List<CollisionBounds> getColliders() {
        return Collections.unmodifiableList(colliders);
    }

    public List<InteractableBox> getInteractableBoxes() {
        return Collections.unmodifiableList(interactableBoxes);
    }

    public Box getNoteBox() {
        return noteBox;
    }

    public double getNoteCenterX() {
        return noteCenterX;
    }

    public double getNoteCenterY() {
        return noteCenterY;
    }

    public double getNoteCenterZ() {
        return noteCenterZ;
    }

    public double getNoteWidth() {
        return noteWidth;
    }

    public double getNoteHeight() {
        return noteHeight;
    }

    public double getNoteDepth() {
        return noteDepth;
    }

    public double getDoorCenterX() {
        return doorCenterX;
    }

    public double getDoorCenterY() {
        return doorCenterY;
    }

    public double getDoorCenterZ() {
        return doorCenterZ;
    }

    public double getDoorHalfW() {
        return doorHalfW;
    }

    public double getDoorHalfH() {
        return doorHalfH;
    }

    public double getDoorHalfD() {
        return doorHalfD;
    }

    /**
     * Furniture placement — edit these fields only.
     * <ul>
     *   <li>{@code x, y, z} — position in metres (floor y = 0)</li>
     *   <li>{@code rotation} — Y-axis degrees (0, 90, 180, -90)</li>
     *   <li>{@code scale} — target size in metres (height, or longest side when scaleBy = LONG_SIDE)</li>
     *   <li>{@code stretchX / stretchZ} — extra width after scale (1 = none). At rotation 0: stretchX = along wall.
     *       At rotation ±90: stretchZ = along wall, stretchX = depth into room.</li>
     * </ul>
     */
    private static final class Prop {
        final String file;
        final double x;
        final double y;
        final double z;
        final double rotation;
        final double scale;
        final double stretchX;
        final double stretchZ;
        /** Applied after rotation — widens left/right on the wall (rotation unchanged). */
        final double widthStretch;
        final boolean solid;
        final ScaleBy scaleBy;
        final Double clipMinZ;
        final Double clipMaxZ;

        Prop(
                String file,
                double x,
                double y,
                double z,
                double rotation,
                double scale) {
            this(file, x, y, z, rotation, scale, 1, 1, 1, true, ScaleBy.HEIGHT, null, null);
        }

        /** Same as {@link #Prop(String, double, double, double, double, double)} with horizontal stretch. */
        static Prop wide(String file, double x, double y, double z, double rotation, double scale, double stretchX) {
            return new Prop(file, x, y, z, rotation, scale, stretchX, 1, 1, true, ScaleBy.HEIGHT, null, null);
        }

        /** Same as wide(), but only loads part of the OBJ (native Z clip). */
        static Prop wideClipped(String file, double x, double y, double z, double rotation, double scale,
                double stretchX, Double clipMinZ, Double clipMaxZ) {
            return new Prop(file, x, y, z, rotation, scale, stretchX, 1, 1, true, ScaleBy.HEIGHT, clipMinZ, clipMaxZ);
        }

        /** Scale by longest horizontal side (beds/sofas). */
        static Prop longSide(String file, double x, double y, double z, double rotation, double scale) {
            return new Prop(file, x, y, z, rotation, scale, 1, 1, 1, true, ScaleBy.LONG_SIDE, null, null);
        }

        /** Load only part of an OBJ (native Z clip). */
        static Prop clipped(String file, double x, double y, double z, double rotation, double scale,
                Double clipMinZ, Double clipMaxZ) {
            return new Prop(file, x, y, z, rotation, scale, 1, 1, 1, true, ScaleBy.HEIGHT, clipMinZ, clipMaxZ);
        }

        static Prop noCollider(String file, double x, double y, double z, double rotation, double scale) {
            return new Prop(file, x, y, z, rotation, scale, 1, 1, 1, false, ScaleBy.HEIGHT, null, null);
        }

        Prop(
                String file,
                double x,
                double y,
                double z,
                double rotation,
                double scale,
                double stretchX,
                double stretchZ) {
            this(file, x, y, z, rotation, scale, stretchX, stretchZ, 1, true, ScaleBy.HEIGHT, null, null);
        }

        Prop(
                String file,
                double x,
                double y,
                double z,
                double rotation,
                double scale,
                double stretchX,
                double stretchZ,
                double widthStretch,
                boolean solid,
                ScaleBy scaleBy,
                Double clipMinZ,
                Double clipMaxZ) {
            this.file = file;
            this.x = x;
            this.y = y;
            this.z = z;
            this.rotation = rotation;
            this.scale = scale;
            this.stretchX = stretchX;
            this.stretchZ = stretchZ;
            this.widthStretch = widthStretch;
            this.solid = solid;
            this.scaleBy = scaleBy;
            this.clipMinZ = clipMinZ;
            this.clipMaxZ = clipMaxZ;
        }
    }

    private enum ScaleBy {
        HEIGHT,
        LONG_SIDE
    }

    private void buildBedroom() {
        double roomSize = 12.0;
        double wallHeight = 3.2;
        double wallThickness = 0.2;
        double half = roomSize / 2.0;

        PhongMaterial floorMat = material(Color.web("#2c241c"));
        PhongMaterial wallMat = material(Color.web("#3a322c"));
        PhongMaterial ceilingMat = material(Color.web("#1a1614"));
        PhongMaterial deskMat = material(Color.web("#6e4a30"));
        PhongMaterial chairMat = material(Color.web("#5a3c28"));
        PhongMaterial bedMat = material(Color.web("#4e4034"));
        PhongMaterial bookshelfMat = material(Color.web("#3f3226"));
        PhongMaterial doorMat = material(Color.web("#35281e"));
        PhongMaterial abandonedMat = material(Color.web("#4a3a2e"));
        PhongMaterial oldSofaMat = material(Color.web("#45362c"));
        PhongMaterial officeSofaMat = material(Color.web("#2e2a26"));
        PhongMaterial chandelierMat = material(Color.web("#c9a84c"));
        PhongMaterial clueBoxMat = material(Color.web("#1c1612"));
        PhongMaterial clueChestMat = material(Color.web("#181410"));
        PhongMaterial clueMetalMat = material(Color.web("#222018"));
        PhongMaterial noteMat = material(Color.web("#e8d9a8"));

        Box floor = new Box(roomSize, 0.15, roomSize);
        floor.setMaterial(floorMat);
        floor.setTranslateY(0);
        worldRoot.getChildren().add(floor);

        addChandelierShadow(half);

        Box ceiling = new Box(roomSize, 0.1, roomSize);
        ceiling.setMaterial(ceilingMat);
        ceiling.setTranslateY(wallHeight);
        worldRoot.getChildren().add(ceiling);

        worldRoot.getChildren().add(wall(wallMat, roomSize, wallHeight, wallThickness, 0, wallHeight / 2, -half));
        worldRoot.getChildren().add(wall(wallMat, roomSize, wallHeight, wallThickness, 0, wallHeight / 2, half));
        worldRoot.getChildren().add(wall(wallMat, wallThickness, wallHeight, roomSize, -half, wallHeight / 2, 0));
        worldRoot.getChildren().add(wall(wallMat, wallThickness, wallHeight, roomSize, half, wallHeight / 2, 0));

        // --- Furniture: x, y, z | rotation° | scale (metres) ---
        double deskX = 0;
        double deskZ = -3.0;
        double deskHeight = place(deskMat, new Prop("wooden_desk.obj", deskX, 0, deskZ, 0, 1.12));
        horrorChairRoot = placeProp(chairMat, new Prop("wooden_chair.obj", 0, 0, -1.75, 180, 1.22)).root();
        place(bedMat, Prop.longSide("wooden_bed.obj", -4.6, 0, -1.5, 90, 2.90));
        place(bookshelfMat, new Prop("wooden_bookshelf.obj", 4.0, 0, -half + 0.75, 0, 2.62));
        place(bookshelfMat, new Prop("wooden_bookshelf.obj", half - 0.75, 0, 3.2, -90, 2.62));
        double doorX = 1.5;
        double doorZ = half - 0.12;
        double doorHeight = place(doorMat, new Prop("wooden_door.obj", doorX, 0, doorZ, 0, 2.15));
        doorCenterX = doorX;
        doorCenterY = doorHeight / 2.0;
        doorCenterZ = doorZ;
        doorHalfW = 0.48;
        doorHalfH = doorHeight / 2.0;
        doorHalfD = 0.12;
        place(abandonedMat, Prop.clipped("Abandoned_Furn.obj", -3.0, -2.3, 5, 90, 4.5, 2.0, null));
        place(abandonedMat, new Prop("abandoned_furn-2.obj", -2.0, 0, -half + 0.75, -90, 2.62, 1.0, 1.0, 2.2, true, ScaleBy.HEIGHT, null, -6.05));
        double oldSofaHeight = place(oldSofaMat, Prop.longSide("Old_Sofa.obj", -5.2, 0, half - 3.3, 90, 2.70));
        place(officeSofaMat, Prop.longSide("Office_Sofa.obj", half - 0.75, 0, -1, -90, 2.85));

        double chandelierScale = 1.00;
        double chandelierCeilingGap = 0.02;
        double chandelierY = wallHeight - chandelierScale - chandelierCeilingGap;
        place(chandelierMat, Prop.noCollider("Medieval_Chandelier.obj", 0, chandelierY, 0, 0, chandelierScale));

        PointLight chandelierLight = new PointLight(Color.color(
                GameConstants.CHANDELIER_LIGHT_R,
                GameConstants.CHANDELIER_LIGHT_G,
                GameConstants.CHANDELIER_LIGHT_B));
        this.chandelierLight = chandelierLight;
        chandelierBaseR = GameConstants.CHANDELIER_LIGHT_R;
        chandelierBaseG = GameConstants.CHANDELIER_LIGHT_G;
        chandelierBaseB = GameConstants.CHANDELIER_LIGHT_B;
        chandelierLight.setConstantAttenuation(GameConstants.CHANDELIER_LIGHT_CONSTANT);
        chandelierLight.setLinearAttenuation(GameConstants.CHANDELIER_LIGHT_LINEAR);
        chandelierLight.setQuadraticAttenuation(GameConstants.CHANDELIER_LIGHT_QUADRATIC);
        chandelierLight.setMaxRange(GameConstants.CHANDELIER_LIGHT_RANGE);
        chandelierLight.setTranslateX(0);
        chandelierLight.setTranslateY(chandelierY + chandelierScale * 0.42);
        chandelierLight.setTranslateZ(0);
        worldRoot.getChildren().add(chandelierLight);

        double oldSofaX = -5.2;
        double oldSofaZ = half - 3.3;
        double sofaSeatY = 0.48 * oldSofaHeight;
        double sofaCushionSpread = 0.20 * 2.70;

        double backShelfX = 4.0;
        double backShelfZ = -half + 0.75;
        double rightShelfX = half - 0.75;
        double rightShelfZ = 3.2;
        double shelfHalfDepth = 0.70;
        double shelfBoxLift = 0.02;
        double shelfY5 = 1.3;
        double shelfY6 = 1.1;
        double backBoxZ = backShelfZ - shelfHalfDepth * 0.38;
        double rightBoxX = rightShelfX + shelfHalfDepth * 0.36;

        // --- Act 1 clue chain (Stage 1: Box 1 opens; others show locked examine text) ---
        // Box 1 — Memory / locket (desk, unlocked)
        placeClueBox(ClueId.MEMORY_LOCKET, "Office_Box.obj", clueBoxMat,
                deskX + 0.55, deskHeight, deskZ + 0.08, 8, 0.11);

        // Box 2 — Clock rotary lock (right-wall shelf)
        placeClueBox(ClueId.CLOCK_BOX, "Office_Box.obj", clueBoxMat,
                rightBoxX, shelfY5 + shelfBoxLift - 0.17, rightShelfZ - 0.4, -90, 0.10);

        // Box 3 — Library chest (back-wall upper shelf)
        // Office_Box scaled up — Chest-box.obj is ~500k faces and kills FPS up close
        placeClueBox(ClueId.LIBRARY_BOX, "Office_Box.obj", clueChestMat,
                backShelfX - 0.3, shelfY6 + shelfBoxLift, backBoxZ, 0, 0.15);

        // Box 4 — Film reel (desk darkroom side)
        placeClueBox(ClueId.FILM_REEL, "Office_Box.obj", clueMetalMat,
                deskX - 0.55, deskHeight + 0.02, deskZ - 0.15, -15, 0.09);

        projectorLight = new PointLight(Color.color(0.72, 0.78, 0.95));
        projectorLight.setConstantAttenuation(0.6);
        projectorLight.setLinearAttenuation(0.04);
        projectorLight.setQuadraticAttenuation(0.08);
        projectorLight.setMaxRange(5.5);
        projectorLight.setTranslateX(deskX - 0.45);
        projectorLight.setTranslateY(deskHeight + 0.55);
        projectorLight.setTranslateZ(deskZ - 0.12);
        projectorLight.setLightOn(false);
        worldRoot.getChildren().add(projectorLight);

        // Boxes 5 & 6 — Dual-locked chests (sofa)
        placeClueBox(ClueId.SOFA_CHEST_A, "Office_Box.obj", clueChestMat,
                oldSofaX + 0.25, sofaSeatY, oldSofaZ - sofaCushionSpread, 10, 0.16);
        placeClueBox(ClueId.SOFA_CHEST_B, "Office_Box.obj", clueChestMat,
                oldSofaX + 0.25, sofaSeatY, oldSofaZ + sofaCushionSpread, -10, 0.16);

        noteWidth = 0.45;
        noteHeight = 0.06;
        noteDepth = 0.32;
        noteBox = new Box(noteWidth, noteHeight, noteDepth);
        noteBox.setMaterial(noteMat);
        noteBox.setCullFace(CullFace.NONE);

        noteCenterX = deskX;
        noteCenterY = deskHeight + noteHeight / 2.0;
        noteCenterZ = deskZ;

        noteBox.getTransforms().add(new Translate(noteCenterX, noteCenterY, noteCenterZ));
        worldRoot.getChildren().add(noteBox);
    }

    /** Dark floor patch from the chandelier toward the old sofa — Box 3 shadow clue. */
    private void addChandelierShadow(double half) {
        double oldSofaX = -5.2;
        double oldSofaZ = half - 3.3;
        double shadowLen = Math.hypot(oldSofaX, oldSofaZ);
        double centerX = oldSofaX * 0.42;
        double centerZ = oldSofaZ * 0.42;
        double angleDeg = Math.toDegrees(Math.atan2(oldSofaX, oldSofaZ));

        chandelierShadowMat = material(Color.color(0.10, 0.08, 0.06));
        chandelierShadowPatch = new Box(shadowLen * 0.88, 0.025, 1.05);
        chandelierShadowPatch.setMaterial(chandelierShadowMat);
        chandelierShadowPatch.setTranslateX(centerX);
        chandelierShadowPatch.setTranslateY(0.07);
        chandelierShadowPatch.setTranslateZ(centerZ);
        chandelierShadowPatch.getTransforms().add(new Rotate(angleDeg, Rotate.Y_AXIS));
        worldRoot.getChildren().add(chandelierShadowPatch);
    }

    /** Makes the floor shadow read clearly after the library chest note. */
    public void revealChandelierShadowClue() {
        if (chandelierShadowMat != null) {
            chandelierShadowMat.setDiffuseColor(Color.color(0.035, 0.028, 0.022));
        }
    }

    /** One whisper when the player closes the final Act 1 chest panel. */
    public void playAct1CompleteWhisper() {
        if (act1CompleteWhisperPlayed) {
            return;
        }
        act1CompleteWhisperPlayed = true;
        SfxPlayer.playSlowMoForDuration(
                "Stay-Inside_Whisper.wav",
                GameConstants.ACT1_COMPLETE_WHISPER_SECONDS,
                GameConstants.ACT1_COMPLETE_WHISPER_VOLUME);
    }

    /** Gentle continuous brightness wobble on the ceiling light. */
    public void tickChandelierMicroFlicker(double timeSec) {
        if (chandelierLight == null || bulbFlickerInProgress || !chandelierLight.isLightOn()) {
            return;
        }
        double amp = GameConstants.CHANDELIER_MICRO_FLICKER_AMP;
        double wobble = 1.0
                + amp * (Math.sin(timeSec * 5.1) * 0.6 + Math.sin(timeSec * 13.7 + 0.8) * 0.4);
        chandelierLight.setColor(Color.color(
                clamp01(chandelierBaseR * wobble),
                clamp01(chandelierBaseG * wobble),
                clamp01(chandelierBaseB * wobble)));
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    /** Bulb flicker when Box 3 opens. Chair horror is queued until the clue panel closes. */
    public void triggerLibraryBulbFlicker() {
        if (libraryBulbTriggered) {
            return;
        }
        libraryBulbTriggered = true;
        bulbFlickerInProgress = true;

        Runnable stopBulbSfx = SfxPlayer.playStoppable("failing-lightbulb.wav");

        if (chandelierLight != null) {
            Color dim = Color.color(
                    GameConstants.CHANDELIER_LIGHT_R * 0.12,
                    GameConstants.CHANDELIER_LIGHT_G * 0.12,
                    GameConstants.CHANDELIER_LIGHT_B * 0.12);

            double flickerMs = GameConstants.BULB_FLICKER_SECONDS * 1000.0;
            double stepMs = 175.0;
            List<KeyFrame> frames = new ArrayList<>();

            for (double t = 0; t < flickerMs; t += stepMs) {
                final boolean lit = ((int) (t / stepMs) % 2) == 0;
                frames.add(new KeyFrame(Duration.millis(t), e -> chandelierLight.setLightOn(lit)));
            }

            frames.add(new KeyFrame(Duration.millis(flickerMs), e -> {
                chandelierLight.setLightOn(true);
                chandelierLight.setColor(dim);
                chandelierBaseR = dim.getRed();
                chandelierBaseG = dim.getGreen();
                chandelierBaseB = dim.getBlue();
                bulbFlickerInProgress = false;
                stopBulbSfx.run();
            }));

            Timeline flicker = new Timeline(frames.toArray(KeyFrame[]::new));
            flicker.play();
        } else {
            Timeline stopSound = new Timeline(
                    new KeyFrame(Duration.seconds(GameConstants.BULB_FLICKER_SECONDS), e -> stopBulbSfx.run()));
            stopSound.play();
        }
    }

    public void queueLibraryChairHorror() {
        if (!libraryChairTriggered) {
            libraryChairPending = true;
        }
    }

    /** Slow chair turn + moving-a-chair.mp3 — runs after the player closes Box 3. */
    public void playPendingLibraryChairHorror() {
        if (!libraryChairPending || libraryChairTriggered || horrorChairRoot == null) {
            return;
        }
        libraryChairPending = false;
        libraryChairTriggered = true;

        Rotate spin = new Rotate(0, Rotate.Y_AXIS);
        horrorChairRoot.getTransforms().add(spin);

        Duration turnDuration = Duration.seconds(GameConstants.CHAIR_HORROR_TURN_SECONDS);
        Interpolator slowTurn = Interpolator.SPLINE(0.2, 0.0, 0.4, 1.0);
        Runnable stopChairSfx = SfxPlayer.playSlowMoForDuration(
                "moving-a-chair.mp3",
                GameConstants.CHAIR_HORROR_TURN_SECONDS);

        Timeline turn = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(spin.angleProperty(), 0)),
                new KeyFrame(turnDuration, e -> stopChairSfx.run(), new KeyValue(spin.angleProperty(), 180, slowTurn)));
        turn.play();
    }

    public void queueFilmHorror() {
        if (!filmHorrorTriggered) {
            filmHorrorPending = true;
        }
    }

    /** Whisper + desk projector flash after the player closes Box 4. */
    public void playPendingFilmHorror() {
        if (!filmHorrorPending || filmHorrorTriggered) {
            return;
        }
        filmHorrorPending = false;
        filmHorrorTriggered = true;

        SfxPlayer.playSlowMoForDuration(
                "Stay-Inside_Whisper.wav",
                GameConstants.WHISPER_PLAY_SECONDS);

        if (projectorLight == null) {
            return;
        }

        Color flashColor = Color.color(0.88, 0.90, 1.0);
        projectorLight.setColor(flashColor);
        projectorLight.setMaxRange(7.5);

        double flashMs = GameConstants.PROJECTOR_FLASH_SECONDS * 1000.0;
        double stepMs = 280.0;
        List<KeyFrame> frames = new ArrayList<>();

        for (double t = 0; t < flashMs - 350; t += stepMs) {
            final boolean lit = ((int) (t / stepMs) % 2) == 0;
            frames.add(new KeyFrame(Duration.millis(t), e -> projectorLight.setLightOn(lit)));
        }
        frames.add(new KeyFrame(Duration.millis(flashMs - 350), e -> projectorLight.setLightOn(true)));
        frames.add(new KeyFrame(Duration.millis(flashMs), e -> projectorLight.setLightOn(false)));

        Timeline flash = new Timeline(frames.toArray(KeyFrame[]::new));
        flash.play();
    }

    private record PlacedProp(Group root, double height) {}

    /** Loads and places one OBJ prop. Returns the prop height in metres (for stacking items on top). */
    private double place(PhongMaterial mat, Prop prop) {
        return placeProp(mat, prop).height();
    }

    private PlacedProp placeProp(PhongMaterial mat, Prop prop) {
        try {
            ObjLoader.LoadedMesh loaded = ObjLoader.load(
                    Path.of("Assets", "Act-1", prop.file),
                    mat.getDiffuseColor(),
                    prop.clipMinZ,
                    prop.clipMaxZ);
            if (!loaded.textured) {
                applyMaterial(loaded.root, mat);
            }

            double uniformScale = uniformScaleFor(loaded, prop.scale, prop.scaleBy);
            loaded.root.getTransforms().add(new Scale(uniformScale, uniformScale, uniformScale, 0, 0, 0));
            if (prop.stretchX != 1.0 || prop.stretchZ != 1.0) {
                loaded.root.getTransforms().add(new Scale(prop.stretchX, 1, prop.stretchZ, 0, 0, 0));
            }

            double worldW = loaded.width * uniformScale * prop.stretchX;
            double worldH = loaded.height * uniformScale;
            double worldD = loaded.depth * uniformScale * prop.stretchZ;

            if (prop.rotation != 0) {
                loaded.root.getTransforms().add(new Rotate(prop.rotation, Rotate.Y_AXIS));
            }

            Group propRoot = new Group(loaded.root);
            if (prop.widthStretch != 1.0) {
                propRoot.getTransforms().add(new Scale(prop.widthStretch, 1, 1, 0, 0, 0));
            }
            propRoot.setTranslateX(prop.x);
            propRoot.setTranslateY(prop.y);
            propRoot.setTranslateZ(prop.z);
            worldRoot.getChildren().add(propRoot);

            if (prop.solid) {
                double collW = worldW;
                double collD = worldD;
                if (Math.abs(Math.abs(prop.rotation) - 90) < 0.1) {
                    collD *= prop.widthStretch;
                } else {
                    collW *= prop.widthStretch;
                }
                registerCollider(prop.x, prop.z, collW, collD, prop.rotation);
            }
            return new PlacedProp(propRoot, worldH);
        } catch (IOException e) {
            System.err.println("Could not load " + prop.file + ", using placeholder box: " + e.getMessage());
            double w = prop.scale * 0.6;
            double d = prop.scale * 0.6;
            double h = prop.scaleBy == ScaleBy.HEIGHT ? prop.scale : prop.scale * 0.35;
            Box box = new Box(w, h, d);
            box.setMaterial(mat);
            Group fallbackRoot = new Group(box);
            fallbackRoot.setTranslateX(prop.x);
            fallbackRoot.setTranslateY(prop.y + h / 2.0);
            fallbackRoot.setTranslateZ(prop.z);
            worldRoot.getChildren().add(fallbackRoot);
            if (prop.solid) {
                registerCollider(prop.x, prop.z, w, d, prop.rotation);
            }
            return new PlacedProp(fallbackRoot, h);
        }
    }

    private double uniformScaleFor(ObjLoader.LoadedMesh loaded, double targetSize, ScaleBy scaleBy) {
        double nativeSize = switch (scaleBy) {
            case HEIGHT -> loaded.height;
            case LONG_SIDE -> Math.max(loaded.width, loaded.depth);
        };
        return targetSize / Math.max(nativeSize, 1e-6);
    }

    private void placeClueBox(
            ClueId clueId,
            String objFile,
            PhongMaterial mat,
            double x,
            double y,
            double z,
            double rotation,
            double targetHeightM) {
        try {
            ObjLoader.LoadedMesh loaded = ObjLoader.load(
                    Path.of("Assets", "Act-1", objFile),
                    mat.getDiffuseColor(),
                    null,
                    null,
                    GameConstants.MAX_CLUE_OBJ_FACES);
            // Flat dark material — the Office_Box albedo texture reads as a glowing quest marker.
            applyMaterial(loaded.root, mat);

            double uniformScale = targetHeightM / Math.max(loaded.height, 1e-6);
            loaded.root.getTransforms().add(new Scale(uniformScale, uniformScale, uniformScale, 0, 0, 0));

            double targetW = loaded.width * uniformScale;
            double targetH = loaded.height * uniformScale;
            double targetD = loaded.depth * uniformScale;

            if (rotation != 0) {
                loaded.root.getTransforms().add(new Rotate(rotation, Rotate.Y_AXIS));
            }
            if (loaded.root instanceof MeshView meshView) {
                meshView.setCullFace(CullFace.BACK);
            }
            loaded.root.setTranslateX(x);
            loaded.root.setTranslateY(y);
            loaded.root.setTranslateZ(z);
            worldRoot.getChildren().add(loaded.root);

            interactableBoxes.add(new InteractableBox(
                    loaded.root,
                    clueId,
                    x,
                    y + targetH / 2.0,
                    z,
                    targetW,
                    targetH,
                    targetD,
                    x,
                    y,
                    z));
        } catch (IOException e) {
            System.err.println("Could not load " + objFile + ": " + e.getMessage());
            double w = targetHeightM * 0.9;
            double h = targetHeightM;
            double d = targetHeightM * 0.75;
            Box fallback = new Box(w, h, d);
            fallback.setMaterial(mat);
            fallback.setTranslateX(x);
            fallback.setTranslateY(y + h / 2.0);
            fallback.setTranslateZ(z);
            worldRoot.getChildren().add(fallback);
            interactableBoxes.add(new InteractableBox(
                    fallback,
                    clueId,
                    x,
                    y + h / 2.0,
                    z,
                    w,
                    h,
                    d,
                    x,
                    y + h / 2.0,
                    z));
        }
    }

    private void applyMaterial(Node node, PhongMaterial mat) {
        if (node instanceof MeshView meshView) {
            meshView.setMaterial(mat);
            return;
        }
        if (node instanceof Group group) {
            for (Node child : group.getChildren()) {
                applyMaterial(child, mat);
            }
        }
    }

    private void registerCollider(double x, double z, double width, double depth, double yawDegrees) {
        double yaw = ((yawDegrees % 360) + 360) % 360;
        boolean swapAxes = Math.abs(yaw - 90) < 1 || Math.abs(yaw - 270) < 1;
        double halfW = (swapAxes ? depth : width) / 2.0;
        double halfD = (swapAxes ? width : depth) / 2.0;
        colliders.add(new CollisionBounds(x, z, halfW, halfD));
    }

    private Box wall(PhongMaterial mat, double w, double h, double d, double x, double y, double z) {
        Box wall = new Box(w, h, d);
        wall.setMaterial(mat);
        wall.setTranslateX(x);
        wall.setTranslateY(y);
        wall.setTranslateZ(z);
        return wall;
    }

    private PhongMaterial material(Color diffuse) {
        PhongMaterial m = new PhongMaterial();
        m.setDiffuseColor(diffuse);
        m.setSpecularColor(Color.color(
                GameConstants.MATERIAL_SPECULAR,
                GameConstants.MATERIAL_SPECULAR,
                GameConstants.MATERIAL_SPECULAR));
        m.setSpecularPower(GameConstants.MATERIAL_SPECULAR_POWER);
        return m;
    }

    private PhongMaterial texturedMaterial(Path texturePath, Color fallback) {
        PhongMaterial m = material(fallback);
        double level = GameConstants.TEXTURE_DIFFUSE_LEVEL;
        try {
            if (Files.isRegularFile(texturePath)) {
                Image image = new Image(texturePath.toUri().toString(), false);
                if (!image.isError()) {
                    m.setDiffuseMap(image);
                    m.setDiffuseColor(Color.color(level, level, level));
                }
            } else {
                System.err.println("Texture not found: " + texturePath.toAbsolutePath());
            }
        } catch (Exception e) {
            System.err.println("Failed to load texture " + texturePath + ": " + e.getMessage());
        }
        return m;
    }
}
