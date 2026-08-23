package com.echoesofthemind.world;

import com.echoesofthemind.Act2Constants;
import com.echoesofthemind.Act3Constants;
import com.echoesofthemind.GameConstants;
import com.echoesofthemind.assets.ObjLoader;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.PointLight;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.MeshView;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Scale;
import javafx.util.Duration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Act 3 storehouse interior — cluttered, pitch-black after the entry reveal. */
public class Act3WorldBuilder {

    private static final Path ACT1 = Path.of("Assets", "Act-1");
    private static final Path ACT2 = Path.of("Assets", "Act-2");

    private final Group worldRoot = new Group();
    private final List<CollisionBounds> colliders = new ArrayList<>();

    private Rotate entranceDoorRotate;
    private Timeline entranceDoorSlamTimeline;
    private Group entityRoot;
    private Rotate entityRotate;
    private PointLight entityRevealKeyLight;
    private PointLight entityRevealRimLight;
    private double entityX = Act3Constants.ENTITY_X;
    private double entityZ = Act3Constants.ENTITY_Z;
    private FixerBottleAnchor fixerAnchor;
    private Node fixerBottleRoot;
    private EntranceDoorAnchor entranceDoorAnchor;
    private PointLight exitCrackLight;

    public Act3WorldBuilder() {
        buildStorehouse();
        placeEntity();
    }

    public Group getWorldRoot() {
        return worldRoot;
    }

    public List<CollisionBounds> getColliders() {
        return Collections.unmodifiableList(colliders);
    }

    /** Door starts open; slams closed on Act 2 → 3 entry (synced to door-slam-heavy.wav). */
    public void playEntranceDoorSlam() {
        if (entranceDoorRotate == null) {
            return;
        }
        if (entranceDoorSlamTimeline != null) {
            entranceDoorSlamTimeline.stop();
        }
        entranceDoorRotate.setAngle(Act3Constants.ENTRANCE_DOOR_OPEN_ANGLE);
        entranceDoorSlamTimeline = new Timeline(
                new KeyFrame(
                        Duration.seconds(Act3Constants.ENTRANCE_DOOR_SLAM_SECONDS),
                        new KeyValue(entranceDoorRotate.angleProperty(), 0.0, Interpolator.EASE_IN)));
        entranceDoorSlamTimeline.play();
    }

    /** Dev entry — skip the slam animation. */
    public void setEntranceDoorClosed() {
        if (entranceDoorRotate != null) {
            entranceDoorRotate.setAngle(0.0);
        }
    }

    public record EntranceDoorAnchor(double x, double y, double z) {
    }

    public EntranceDoorAnchor getEntranceDoorAnchor() {
        return entranceDoorAnchor;
    }

    /** Warm spill under the entrance — guides the return sprint after the fixer is taken. */
    public void setExitCrackLit(boolean lit) {
        if (exitCrackLight != null) {
            exitCrackLight.setLightOn(lit);
        }
    }

    public void playEntranceDoorOpen() {
        if (entranceDoorRotate == null) {
            return;
        }
        if (entranceDoorSlamTimeline != null) {
            entranceDoorSlamTimeline.stop();
        }
        entranceDoorSlamTimeline = new Timeline(
                new KeyFrame(
                        Duration.seconds(0.55),
                        new KeyValue(
                                entranceDoorRotate.angleProperty(),
                                Act3Constants.ENTRANCE_DOOR_OPEN_ANGLE,
                                Interpolator.EASE_OUT)));
        entranceDoorSlamTimeline.play();
    }

    public void setEntityVisible(boolean visible) {
        if (entityRoot != null) {
            entityRoot.setVisible(visible);
        }
    }

    /** Key + rim lights between player and Entity — on during reveal, off in darkness. */
    public void setEntityRevealLit(boolean lit) {
        if (entityRevealKeyLight == null || entityRevealRimLight == null) {
            return;
        }
        if (!lit) {
            entityRevealKeyLight.setLightOn(false);
            entityRevealRimLight.setLightOn(false);
            return;
        }
        double towardX = Act3Constants.SPAWN_X - Act3Constants.ENTITY_X;
        double towardZ = Act3Constants.SPAWN_Z - Act3Constants.ENTITY_Z;
        double len = Math.hypot(towardX, towardZ);
        if (len > 1e-6) {
            towardX /= len;
            towardZ /= len;
        } else {
            towardZ = -1.0;
        }

        double ex = Act3Constants.ENTITY_X;
        double ey = Act3Constants.ENTITY_Y;
        double ez = Act3Constants.ENTITY_Z;

        entityRevealKeyLight.setTranslateX(ex + towardX * Act3Constants.ENTITY_REVEAL_KEY_OFFSET);
        entityRevealKeyLight.setTranslateY(ey + Act3Constants.ENTITY_REVEAL_KEY_HEIGHT);
        entityRevealKeyLight.setTranslateZ(ez + towardZ * Act3Constants.ENTITY_REVEAL_KEY_OFFSET);
        entityRevealKeyLight.setLightOn(true);

        entityRevealRimLight.setTranslateX(ex + towardX * Act3Constants.ENTITY_REVEAL_RIM_OFFSET);
        entityRevealRimLight.setTranslateY(ey + Act3Constants.ENTITY_REVEAL_RIM_HEIGHT);
        entityRevealRimLight.setTranslateZ(ez + towardZ * Act3Constants.ENTITY_REVEAL_RIM_OFFSET);
        entityRevealRimLight.setLightOn(true);
    }

    public double getEntityX() {
        return entityX;
    }

    public double getEntityZ() {
        return entityZ;
    }

    public void resetEntityPosition() {
        setEntityPosition(Act3Constants.ENTITY_X, Act3Constants.ENTITY_Z);
        if (entityRotate != null) {
            entityRotate.setAngle(Act3Constants.ENTITY_YAW);
        }
    }

    public void setEntityPosition(double x, double z) {
        entityX = x;
        entityZ = z;
        if (entityRoot != null) {
            entityRoot.setTranslateX(x);
            entityRoot.setTranslateZ(z);
        }
    }

    /** Turn the mesh to face the player while stalking. */
    public void setEntityFacingPlayer(double playerX, double playerZ) {
        if (entityRotate == null) {
            return;
        }
        double dx = playerX - entityX;
        double dz = playerZ - entityZ;
        if (Math.hypot(dx, dz) > 1e-4) {
            entityRotate.setAngle(Math.toDegrees(Math.atan2(dx, dz)));
        }
    }

    /** Face-on capture pose with harsh key + rim (reuses reveal lights). */
    public void setEntityCapturePose(
            double x,
            double z,
            double towardPlayerX,
            double towardPlayerZ,
            double lightIntensity) {
        if (entityRoot == null || entityRevealKeyLight == null || entityRevealRimLight == null) {
            return;
        }
        setEntityPosition(x, z);
        entityRoot.setVisible(true);
        double yaw = Math.toDegrees(Math.atan2(-towardPlayerX, -towardPlayerZ))
                + Act2Constants.ENTITY_JUMPSCARE_MESH_YAW_OFFSET;
        if (entityRotate != null) {
            entityRotate.setAngle(yaw);
        }

        double level = Math.max(0.35, Math.min(1.35, lightIntensity));
        double keyOffset = Act2Constants.ENTITY_JUMPSCARE_PASS_FRONT_KEY_OFFSET;
        double fillOffset = Act2Constants.ENTITY_JUMPSCARE_PASS_FRONT_FILL_OFFSET;
        double y = Act2Constants.ENTITY_JUMPSCARE_PASS_HEIGHT;

        entityRevealKeyLight.setTranslateX(x + towardPlayerX * keyOffset);
        entityRevealKeyLight.setTranslateY(y + Act2Constants.ENTITY_JUMPSCARE_PASS_LIGHT_HEIGHT);
        entityRevealKeyLight.setTranslateZ(z + towardPlayerZ * keyOffset);
        entityRevealKeyLight.setConstantAttenuation(
                Act2Constants.ENTITY_JUMPSCARE_PASS_LIGHT_CONSTANT / level);
        entityRevealKeyLight.setLightOn(true);

        entityRevealRimLight.setTranslateX(x + towardPlayerX * fillOffset);
        entityRevealRimLight.setTranslateY(y + Act2Constants.ENTITY_JUMPSCARE_PASS_FILL_HEIGHT);
        entityRevealRimLight.setTranslateZ(z + towardPlayerZ * fillOffset);
        entityRevealRimLight.setConstantAttenuation(
                Act2Constants.ENTITY_JUMPSCARE_PASS_RIM_CONSTANT / level);
        entityRevealRimLight.setLightOn(true);
    }

    public void endEntityCapture() {
        setEntityRevealLit(false);
    }

    private void buildStorehouse() {
        double halfX = Act3Constants.ROOM_HALF_X;
        double halfZ = Act3Constants.ROOM_HALF_Z;
        double h = Act3Constants.WALL_HEIGHT;
        double t = Act3Constants.WALL_THICKNESS;

        PhongMaterial floorMat = material(Color.web("#12100e"));
        PhongMaterial wallMat = material(Color.web("#1a1612"));
        PhongMaterial ceilingMat = material(Color.web("#080706"));
        PhongMaterial woodMat = material(Color.web("#322820"));
        PhongMaterial propMat = material(Color.web("#181410"));
        PhongMaterial boxMat = material(Color.web("#252018"));

        Box floor = new Box(Act3Constants.ROOM_WIDTH, 0.14, Act3Constants.ROOM_DEPTH);
        floor.setMaterial(floorMat);
        worldRoot.getChildren().add(floor);

        Box ceiling = new Box(Act3Constants.ROOM_WIDTH, 0.1, Act3Constants.ROOM_DEPTH);
        ceiling.setMaterial(ceilingMat);
        ceiling.setTranslateY(h);
        worldRoot.getChildren().add(ceiling);

        worldRoot.getChildren().add(wall(wallMat, Act3Constants.ROOM_WIDTH, h, t, 0, h / 2, -halfZ));
        worldRoot.getChildren().add(wall(wallMat, Act3Constants.ROOM_WIDTH, h, t, 0, h / 2, halfZ));
        worldRoot.getChildren().add(wall(wallMat, t, h, Act3Constants.ROOM_DEPTH, -halfX, h / 2, 0));
        worldRoot.getChildren().add(wall(wallMat, t, h, Act3Constants.ROOM_DEPTH, halfX, h / 2, 0));

        placeEntranceDoor(woodMat, halfZ);

        // Clutter along the walls — center lane kept open for infiltration + chase sprint.
        place(propMat, new Prop("wooden_chair.obj", ACT1, -6.4, 0, -1.8, 35, 0.82, true, 20_000));
        place(propMat, new Prop("wooden_chair.obj", ACT1, 6.1, 0, -2.4, -20, 0.78, true, 20_000));
        place(boxMat, new Prop("Office_Box.obj", ACT1, -5.8, 0, 0.6, 12, 0.62, true, 18_000));
        place(boxMat, new Prop("Office_Box.obj", ACT1, 5.5, 0, 0.2, -18, 0.58, true, 18_000));
        place(boxMat, new Prop("Office_Box.obj", ACT1, -4.6, 0, 3.4, 8, 0.60, true, 18_000));
        place(boxMat, new Prop("Office_Box.obj", ACT1, 4.8, 0, 2.8, -12, 0.55, true, 18_000));
        place(boxMat, new Prop("Office_Box.obj", ACT1, -6.0, 0, 4.6, 22, 0.58, true, 18_000));
        place(boxMat, new Prop("Office_Box.obj", ACT1, 6.2, 0, 4.2, -28, 0.56, true, 18_000));

        // Back shelf area — fixer bottle on the left; rust can as set dressing.
        double shelfH = place(woodMat, new Prop("wooden_desk.obj", ACT1, 0, 0, halfZ - 0.65, 0, 0.68, true, 25_000));
        placeFixerBottle(boxMat, shelfH + 0.04, halfZ - 0.65);
        place(boxMat, new Prop("Rust_Patrol_Can.obj", ACT1, 0.42, shelfH + 0.04, halfZ - 0.62, -15, 0.26, false, 12_000));
    }

    public record FixerBottleAnchor(double x, double y, double z) {
    }

    public FixerBottleAnchor getFixerAnchor() {
        return fixerAnchor;
    }

    public void setFixerBottleVisible(boolean visible) {
        if (fixerBottleRoot != null) {
            fixerBottleRoot.setVisible(visible);
        }
    }

    private void placeFixerBottle(PhongMaterial mat, double shelfTopY, double shelfZ) {
        Prop prop = new Prop(
                "canister.obj",
                ACT1,
                Act3Constants.FIXER_BOTTLE_X,
                shelfTopY,
                shelfZ,
                0,
                0.22,
                false,
                12_000);
        try {
            ObjLoader.LoadedMesh loaded = ObjLoader.load(
                    prop.assetRoot().resolve(prop.file()),
                    mat.getDiffuseColor(),
                    prop.clipMinZ(),
                    prop.clipMaxZ(),
                    prop.maxFaces(),
                    prop.forceFlatMaterial());
            applyFlatMaterial(loaded.root, mat);

            double uniformScale = uniformScaleFor(loaded, prop.targetSize(), prop.scaleMode());
            loaded.root.getTransforms().add(new Scale(uniformScale, uniformScale, uniformScale, 0, 0, 0));

            double worldH = loaded.height * uniformScale;
            if (prop.rotation() != 0) {
                loaded.root.getTransforms().add(new Rotate(prop.rotation(), Rotate.Y_AXIS));
            }
            if (loaded.root instanceof MeshView meshView) {
                meshView.setCullFace(CullFace.BACK);
            }

            loaded.root.setTranslateX(prop.x());
            loaded.root.setTranslateY(prop.y());
            loaded.root.setTranslateZ(prop.z());
            fixerBottleRoot = loaded.root;
            fixerAnchor = new FixerBottleAnchor(prop.x(), prop.y() + worldH * 0.55, prop.z());
            worldRoot.getChildren().add(fixerBottleRoot);
        } catch (IOException e) {
            System.err.println("Act 3 could not load fixer bottle " + prop.file() + ": " + e.getMessage());
            fixerAnchor = new FixerBottleAnchor(
                    Act3Constants.FIXER_BOTTLE_X,
                    shelfTopY + 0.12,
                    shelfZ);
        }
    }

    private void placeEntity() {
        entityRotate = new Rotate(Act3Constants.ENTITY_YAW, Rotate.Y_AXIS);
        entityRoot = new Group();
        entityRoot.getTransforms().add(entityRotate);
        entityRoot.setTranslateX(Act3Constants.ENTITY_X);
        entityRoot.setTranslateY(Act3Constants.ENTITY_Y);
        entityRoot.setTranslateZ(Act3Constants.ENTITY_Z);
        entityRoot.setVisible(false);

        if (!tryLoadEntityMesh(entityRoot)) {
            buildProceduralEntitySilhouette(entityRoot);
        }

        entityRevealKeyLight = createEntityRevealLight(
                Act3Constants.ENTITY_REVEAL_KEY_R,
                Act3Constants.ENTITY_REVEAL_KEY_G,
                Act3Constants.ENTITY_REVEAL_KEY_B,
                Act3Constants.ENTITY_REVEAL_KEY_RANGE,
                0.14,
                0.22,
                0.48);
        entityRevealRimLight = createEntityRevealLight(0.84, 0.78, 0.72, Act3Constants.ENTITY_REVEAL_RIM_RANGE, 0.12, 0.16, 0.36);

        worldRoot.getChildren().add(entityRoot);
        worldRoot.getChildren().addAll(entityRevealKeyLight, entityRevealRimLight);
    }

    private PointLight createEntityRevealLight(
            double r,
            double g,
            double b,
            double range,
            double constant,
            double linear,
            double quadratic) {
        PointLight light = new PointLight(Color.color(r, g, b));
        light.setConstantAttenuation(constant);
        light.setLinearAttenuation(linear);
        light.setQuadraticAttenuation(quadratic);
        light.setMaxRange(range);
        light.setLightOn(false);
        return light;
    }

    private void placeEntranceDoor(PhongMaterial woodMat, double halfZ) {
        double doorZ = -halfZ + 0.14;
        Prop prop = new Prop("Wooden_Door.obj", ACT1, 0, 0, doorZ, 0, 2.05, true, 30_000);
        try {
            ObjLoader.LoadedMesh loaded = ObjLoader.load(
                    prop.assetRoot().resolve(prop.file()),
                    woodMat.getDiffuseColor(),
                    prop.clipMinZ(),
                    prop.clipMaxZ(),
                    prop.maxFaces(),
                    prop.forceFlatMaterial());
            applyFlatMaterial(loaded.root, woodMat);

            double uniformScale = uniformScaleFor(loaded, prop.targetSize(), prop.scaleMode());
            loaded.root.getTransforms().add(new Scale(uniformScale, uniformScale, uniformScale, 0, 0, 0));

            double worldW = loaded.width * uniformScale;
            double worldH = loaded.height * uniformScale;
            double worldD = loaded.depth * uniformScale;

            if (loaded.root instanceof MeshView meshView) {
                meshView.setCullFace(CullFace.BACK);
            }

            loaded.root.setTranslateX(worldW / 2.0);

            entranceDoorRotate = new Rotate(Act3Constants.ENTRANCE_DOOR_OPEN_ANGLE, Rotate.Y_AXIS);
            Group doorPivot = new Group(loaded.root);
            doorPivot.getTransforms().add(entranceDoorRotate);
            doorPivot.setTranslateX(-worldW / 2.0);
            doorPivot.setTranslateZ(doorZ);
            worldRoot.getChildren().add(doorPivot);
            entranceDoorAnchor = new EntranceDoorAnchor(0, worldH * 0.45, doorZ);

            exitCrackLight = new PointLight(Color.color(
                    Act3Constants.EXIT_CRACK_LIGHT_R,
                    Act3Constants.EXIT_CRACK_LIGHT_G,
                    Act3Constants.EXIT_CRACK_LIGHT_B));
            exitCrackLight.setConstantAttenuation(0.28);
            exitCrackLight.setLinearAttenuation(0.38);
            exitCrackLight.setQuadraticAttenuation(0.72);
            exitCrackLight.setMaxRange(Act3Constants.EXIT_CRACK_LIGHT_RANGE);
            exitCrackLight.setTranslateX(Act3Constants.ENTRANCE_DOOR_X);
            exitCrackLight.setTranslateY(0.14);
            exitCrackLight.setTranslateZ(doorZ + 0.12);
            exitCrackLight.setLightOn(false);
            worldRoot.getChildren().add(exitCrackLight);

            registerCollider(0, doorZ, worldW, worldD, 0);
        } catch (IOException e) {
            System.err.println("Act 3 could not load entrance door: " + e.getMessage());
        }
    }

    private boolean tryLoadEntityMesh(Group root) {
        Path[] candidates = {
                ACT2.resolve("Entity.obj"),
                ACT1.resolve("Entity.obj"),
        };
        PhongMaterial mat = scareEntityMaterial();
        for (Path file : candidates) {
            if (!Files.isRegularFile(file)) {
                continue;
            }
            Prop prop = Prop.matte(
                    file.getFileName().toString(),
                    file.getParent(),
                    0,
                    0,
                    0,
                    0,
                    2.25,
                    false,
                    Act3Constants.MAX_ENTITY_FACES);
            try {
                ObjLoader.LoadedMesh loaded = ObjLoader.load(
                        prop.assetRoot().resolve(prop.file()),
                        mat.getDiffuseColor(),
                        prop.clipMinZ(),
                        prop.clipMaxZ(),
                        prop.maxFaces(),
                        true);
                applyFlatMaterial(loaded.root, mat);
                double uniformScale = uniformScaleFor(loaded, prop.targetSize(), prop.scaleMode());
                loaded.root.getTransforms().add(new Scale(
                        uniformScale * 1.35,
                        uniformScale * 1.12,
                        uniformScale * 1.55,
                        0,
                        0,
                        0));
                if (loaded.root instanceof MeshView meshView) {
                    meshView.setCullFace(CullFace.BACK);
                }
                root.getChildren().add(loaded.root);
                return true;
            } catch (IOException e) {
                System.err.println("Act 3 entity could not load " + file + ": " + e.getMessage());
            }
        }
        return false;
    }

    private void buildProceduralEntitySilhouette(Group root) {
        PhongMaterial bodyMat = scareEntityMaterial();
        double scale = Act3Constants.ENTITY_PROCEDURAL_SCALE;

        Box torso = new Box(0.82 * scale, 1.42 * scale, 0.48 * scale);
        torso.setMaterial(bodyMat);
        torso.setTranslateY(0.74 * scale);

        Box head = new Box(0.42 * scale, 0.42 * scale, 0.38 * scale);
        head.setMaterial(bodyMat);
        head.setTranslateY(1.66 * scale);

        Box shoulders = new Box(1.05 * scale, 0.28 * scale, 0.42 * scale);
        shoulders.setMaterial(bodyMat);
        shoulders.setTranslateY(1.34 * scale);

        Box leftArm = new Box(0.24 * scale, 1.08 * scale, 0.24 * scale);
        leftArm.setMaterial(bodyMat);
        leftArm.setTranslateX(-0.58 * scale);
        leftArm.setTranslateY(0.84 * scale);

        Box rightArm = new Box(0.24 * scale, 1.08 * scale, 0.24 * scale);
        rightArm.setMaterial(bodyMat);
        rightArm.setTranslateX(0.58 * scale);
        rightArm.setTranslateY(0.84 * scale);

        Box leftLeg = new Box(0.28 * scale, 0.98 * scale, 0.28 * scale);
        leftLeg.setMaterial(bodyMat);
        leftLeg.setTranslateX(-0.22 * scale);
        leftLeg.setTranslateY(0.08 * scale);

        Box rightLeg = new Box(0.28 * scale, 0.98 * scale, 0.28 * scale);
        rightLeg.setMaterial(bodyMat);
        rightLeg.setTranslateX(0.22 * scale);
        rightLeg.setTranslateY(0.08 * scale);

        root.getChildren().addAll(torso, shoulders, head, leftArm, rightArm, leftLeg, rightLeg);
    }

    private PhongMaterial scareEntityMaterial() {
        PhongMaterial mat = new PhongMaterial(Color.web("#8a7868"));
        mat.setSpecularColor(Color.web("#d8c8b0"));
        mat.setSpecularPower(12.0);
        return mat;
    }

    private double place(PhongMaterial mat, Prop prop) {
        try {
            ObjLoader.LoadedMesh loaded = ObjLoader.load(
                    prop.assetRoot().resolve(prop.file()),
                    mat.getDiffuseColor(),
                    prop.clipMinZ(),
                    prop.clipMaxZ(),
                    prop.maxFaces(),
                    prop.forceFlatMaterial());
            applyFlatMaterial(loaded.root, mat);

            double uniformScale = uniformScaleFor(loaded, prop.targetSize(), prop.scaleMode());
            loaded.root.getTransforms().add(new Scale(uniformScale, uniformScale, uniformScale, 0, 0, 0));

            double worldW = loaded.width * uniformScale;
            double worldH = loaded.height * uniformScale;
            double worldD = loaded.depth * uniformScale;

            if (prop.rotation() != 0) {
                loaded.root.getTransforms().add(new Rotate(prop.rotation(), Rotate.Y_AXIS));
            }
            if (loaded.root instanceof MeshView meshView) {
                meshView.setCullFace(CullFace.BACK);
            }

            loaded.root.setTranslateX(prop.x());
            loaded.root.setTranslateY(prop.y());
            loaded.root.setTranslateZ(prop.z());
            worldRoot.getChildren().add(loaded.root);

            if (prop.solid()) {
                double collW = worldW;
                double collD = worldD;
                if (Math.abs(Math.abs(prop.rotation()) - 90) < 0.1) {
                    collW = worldD;
                    collD = worldW;
                }
                registerCollider(prop.x(), prop.z(), collW, collD, prop.rotation());
            }
            return worldH;
        } catch (IOException e) {
            System.err.println("Act 3 could not load " + prop.file() + ": " + e.getMessage());
            return 0;
        }
    }

    private record Prop(
            String file,
            Path assetRoot,
            double x,
            double y,
            double z,
            double rotation,
            double targetSize,
            boolean solid,
            int maxFaces,
            ScaleMode scaleMode,
            Double clipMinZ,
            Double clipMaxZ,
            boolean forceFlatMaterial) {

        Prop(String file, Path assetRoot, double x, double y, double z, double rot, double size, boolean solid, int faces) {
            this(file, assetRoot, x, y, z, rot, size, solid, faces, ScaleMode.HEIGHT, null, null, true);
        }

        static Prop matte(String file, Path root, double x, double y, double z, double rot, double size, boolean solid, int faces) {
            return new Prop(file, root, x, y, z, rot, size, solid, faces, ScaleMode.HEIGHT, null, null, true);
        }

        static Prop longSide(String file, Path root, double x, double y, double z, double rot, double size, boolean solid, int faces) {
            return new Prop(file, root, x, y, z, rot, size, solid, faces, ScaleMode.LONG_SIDE, null, null, true);
        }
    }

    private enum ScaleMode {
        HEIGHT,
        LONG_SIDE
    }

    private double uniformScaleFor(ObjLoader.LoadedMesh loaded, double targetSize, ScaleMode scaleMode) {
        double nativeSize = switch (scaleMode) {
            case HEIGHT -> loaded.height;
            case LONG_SIDE -> Math.max(loaded.width, loaded.depth);
        };
        return targetSize / Math.max(nativeSize, 1e-6);
    }

    private void applyFlatMaterial(Node node, PhongMaterial template) {
        if (node instanceof MeshView meshView) {
            PhongMaterial flat = new PhongMaterial();
            flat.setDiffuseColor(template.getDiffuseColor());
            flat.setSpecularColor(Color.color(
                    GameConstants.MATERIAL_SPECULAR,
                    GameConstants.MATERIAL_SPECULAR,
                    GameConstants.MATERIAL_SPECULAR));
            flat.setSpecularPower(GameConstants.MATERIAL_SPECULAR_POWER);
            meshView.setMaterial(flat);
            return;
        }
        if (node instanceof Group group) {
            for (Node child : group.getChildren()) {
                applyFlatMaterial(child, template);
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

    private static Box wall(PhongMaterial mat, double w, double h, double t, double x, double y, double z) {
        Box box = new Box(w, h, t);
        box.setMaterial(mat);
        box.setTranslateX(x);
        box.setTranslateY(y);
        box.setTranslateZ(z);
        return box;
    }

    private static PhongMaterial material(Color color) {
        PhongMaterial mat = new PhongMaterial(color);
        mat.setSpecularColor(Color.color(
                GameConstants.MATERIAL_SPECULAR,
                GameConstants.MATERIAL_SPECULAR,
                GameConstants.MATERIAL_SPECULAR));
        mat.setSpecularPower(GameConstants.MATERIAL_SPECULAR_POWER);
        return mat;
    }
}
