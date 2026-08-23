package com.echoesofthemind.world;

import com.echoesofthemind.Act2Constants;
import com.echoesofthemind.GameConstants;
import com.echoesofthemind.assets.ObjLoader;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.PointLight;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.shape.VertexFormat;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Scale;
import javafx.util.Duration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Act 2 living room — shell, props, and localized lamp lights. */
public class Act2WorldBuilder {

    private static final Path ACT2 = Path.of("Assets", "Act-2");
    private static final Path ACT1 = Path.of("Assets", "Act-1");

    private static final Path DESK_PHOTO = ACT2.resolve("textures/wall_photo.jpg");
    private static final Path DESK_PHOTO_GLITCH = ACT2.resolve("distorted-family-photo.png");
    private static final Path DESK_PHOTO_GLITCH_FALLBACK = ACT2.resolve("textures/wall_photo_glitch.jpg");

    private final Group worldRoot = new Group();
    private final List<CollisionBounds> colliders = new ArrayList<>();

    private PointLight lamp1Light;
    private PointLight lamp2Light;
    private PhongMaterial deskPhotoMaterial;
    private DeskPhotoAnchor deskPhotoAnchor;
    private RadioAnchor radioAnchor;
    private TvAnchor tvAnchor;
    private ClockAnchor clockAnchor;
    private LampAnchor lamp1Anchor;
    private LampAnchor lamp2Anchor;
    private ChestAnchor chestAnchor;
    private StorehouseDoorAnchor storehouseDoorAnchor;
    private Group entityPassRoot;
    private Rotate entityPassRotate;
    private PointLight entityPassLight;
    private PointLight entityPassRimLight;
    private Rotate clockSpinRotate;
    private PointLight tvStaticLight;
    private Rotate bedroomDoorRotate;
    private Timeline bedroomDoorSlamTimeline;
    private Node lamp1Mesh;
    private Node lamp2Mesh;
    private boolean lamp1Popped;
    private boolean lamp2Popped;
    private Image normalPhotoImage;
    private Image glitchPhotoImage;
    private WritableImage photoBlendBuffer;

    public record DeskPhotoAnchor(double x, double y, double z) {
    }

    public record RadioAnchor(double x, double y, double z) {
    }

    public record TvAnchor(double x, double y, double z) {
    }

    public record ClockAnchor(double x, double y, double z) {
    }

    public record LampAnchor(int index, double x, double y, double z) {
    }

    public record ChestAnchor(double x, double y, double z) {
    }

    public record StorehouseDoorAnchor(double x, double y, double z) {
    }

    public Act2WorldBuilder() {
        buildLivingRoom();
    }

    public Group getWorldRoot() {
        return worldRoot;
    }

    public List<CollisionBounds> getColliders() {
        return Collections.unmodifiableList(colliders);
    }

    public PointLight getLamp1Light() {
        return lamp1Light;
    }

    public PointLight getLamp2Light() {
        return lamp2Light;
    }

    /** For the desk photo distortion overlay (Phase 2D). */
    public PhongMaterial getDeskPhotoMaterial() {
        return deskPhotoMaterial;
    }

    public DeskPhotoAnchor getDeskPhotoAnchor() {
        return deskPhotoAnchor;
    }

    public RadioAnchor getRadioAnchor() {
        return radioAnchor;
    }

    public TvAnchor getTvAnchor() {
        return tvAnchor;
    }

    public ClockAnchor getClockAnchor() {
        return clockAnchor;
    }

    public LampAnchor getLamp1Anchor() {
        return lamp1Anchor;
    }

    public LampAnchor getLamp2Anchor() {
        return lamp2Anchor;
    }

    public ChestAnchor getChestAnchor() {
        return chestAnchor;
    }

    public StorehouseDoorAnchor getStorehouseDoorAnchor() {
        return storehouseDoorAnchor;
    }

    public boolean isLampPopped(int lampIndex) {
        return lampIndex == 1 ? lamp1Popped : lamp2Popped;
    }

    public boolean areAllLampsPopped() {
        return lamp1Popped && lamp2Popped;
    }

    /** Door starts open; slams closed synced to the Act 1 → 2 transition SFX. */
    public void playBedroomDoorSlam() {
        if (bedroomDoorRotate == null) {
            return;
        }
        if (bedroomDoorSlamTimeline != null) {
            bedroomDoorSlamTimeline.stop();
        }
        bedroomDoorRotate.setAngle(Act2Constants.ACT2_BEDROOM_DOOR_OPEN_ANGLE);
        bedroomDoorSlamTimeline = new Timeline(
                new KeyFrame(
                        Duration.seconds(Act2Constants.ACT2_BEDROOM_DOOR_SLAM_SECONDS),
                        new KeyValue(bedroomDoorRotate.angleProperty(), 0.0, Interpolator.EASE_IN)));
        bedroomDoorSlamTimeline.play();
    }

    public void setBedroomDoorClosed() {
        if (bedroomDoorRotate != null) {
            bedroomDoorRotate.setAngle(0.0);
        }
    }

    /** Warm strobe on one table lamp during the pop scare (intensity 0–1). */
    public void setLampGlow(int lampIndex, double intensity, double flickerTimeSec) {
        PointLight light = lampIndex == 1 ? lamp1Light : lamp2Light;
        if (light == null || isLampPopped(lampIndex)) {
            return;
        }
        if (intensity <= 0.01) {
            light.setLightOn(false);
            return;
        }

        light.setConstantAttenuation(Act2Constants.LAMP_SCARE_CONSTANT);
        light.setLinearAttenuation(Act2Constants.LAMP_SCARE_LINEAR);
        light.setQuadraticAttenuation(Act2Constants.LAMP_SCARE_QUADRATIC);
        light.setMaxRange(Act2Constants.LAMP_SCARE_RANGE);

        double progress = Math.min(1.0, flickerTimeSec / Act2Constants.LAMP_FLICKER_SECONDS);
        double strobeHz = Act2Constants.LAMP_FLICKER_BASE_HZ + progress * Act2Constants.LAMP_FLICKER_RAMP_HZ;
        double strobe = Math.sin(flickerTimeSec * strobeHz * Math.PI * 2.0);
        double chaos = Math.sin(flickerTimeSec * 17.3) * Math.sin(flickerTimeSec * 29.7);
        double threshold = Act2Constants.LAMP_FLICKER_DUTY - progress * 0.55 + chaos * 0.12;
        boolean on = strobe > threshold;

        if (!on) {
            light.setLightOn(false);
            return;
        }

        double pulse = 0.62 + 0.38 * Math.sin(flickerTimeSec * 31.0);
        double level = Math.min(1.0, intensity * pulse * Act2Constants.LAMP_SCARE_BRIGHTNESS);
        light.setLightOn(true);
        light.setColor(Color.color(
                Math.min(1.0, Act2Constants.LAMP_WARM_R * level),
                Math.min(1.0, Act2Constants.LAMP_WARM_G * level),
                Math.min(1.0, Act2Constants.LAMP_WARM_B * level)));
    }

    /** Permanently kills a lamp's point light and shows a broken/dark mesh after the pop SFX. */
    public void popLamp(int lampIndex) {
        PointLight light = lampIndex == 1 ? lamp1Light : lamp2Light;
        Node mesh = lampIndex == 1 ? lamp1Mesh : lamp2Mesh;
        if (lampIndex == 1) {
            lamp1Popped = true;
        } else {
            lamp2Popped = true;
        }
        if (light != null) {
            light.setLightOn(false);
        }
        applyBrokenLampVisual(mesh, lampIndex);
    }

    private void applyBrokenLampVisual(Node mesh, int lampIndex) {
        if (mesh == null) {
            return;
        }
        double tiltX = lampIndex == 1 ? -34.0 : 28.0;
        double tiltZ = lampIndex == 1 ? 16.0 : -20.0;
        mesh.getTransforms().add(new Rotate(tiltX, Rotate.X_AXIS));
        mesh.getTransforms().add(new Rotate(tiltZ, Rotate.Z_AXIS));
        mesh.setTranslateY(mesh.getTranslateY() - 0.06);
        dimTexturedMaterials(mesh, 0.07);
    }

    /** Hidden until the one-shot wall-to-wall entity pass scare. */
    public void setEntityPassPose(
            double x,
            double y,
            double z,
            double yawDegrees,
            boolean visible,
            double towardPlayerX,
            double towardPlayerZ,
            double lightIntensity) {
        if (entityPassRoot == null) {
            return;
        }
        if (!visible) {
            entityPassRoot.setVisible(false);
            hideEntityPassLights();
            return;
        }

        entityPassRoot.setVisible(true);
        entityPassRoot.setTranslateX(x);
        entityPassRoot.setTranslateY(y);
        entityPassRoot.setTranslateZ(z);
        if (entityPassRotate != null) {
            entityPassRotate.setAngle(yawDegrees);
        }
        showEntityPassLightsAt(
                x,
                y,
                z,
                towardPlayerX,
                towardPlayerZ,
                lightIntensity);
    }

    public void setEntityPassPose(
            double x,
            double y,
            double z,
            double yawDegrees,
            boolean visible,
            double towardPlayerX,
            double towardPlayerZ) {
        setEntityPassPose(x, y, z, yawDegrees, visible, towardPlayerX, towardPlayerZ, 1.0);
    }

    public void setEntityPassPose(double x, double y, double z, double yawDegrees, boolean visible) {
        setEntityPassPose(x, y, z, yawDegrees, visible, 0, 1, 1.0);
    }

    /** Kills entity pass light and any buildup lamp strobes left behind. */
    public void endEntityJumpscareScareLights() {
        hideEntityPassLights();
        if (entityPassRoot != null) {
            entityPassRoot.setVisible(false);
        }
        forceLampOff(1);
        forceLampOff(2);
    }

    private void showEntityPassLightsAt(
            double x,
            double y,
            double z,
            double towardPlayerX,
            double towardPlayerZ,
            double lightIntensity) {
        double level = Math.max(0.35, Math.min(1.35, lightIntensity));
        double keyOffset = Act2Constants.ENTITY_JUMPSCARE_PASS_FRONT_KEY_OFFSET;
        double fillOffset = Act2Constants.ENTITY_JUMPSCARE_PASS_FRONT_FILL_OFFSET;
        if (entityPassLight != null) {
            entityPassLight.setTranslateX(x + towardPlayerX * keyOffset);
            entityPassLight.setTranslateY(y + Act2Constants.ENTITY_JUMPSCARE_PASS_LIGHT_HEIGHT);
            entityPassLight.setTranslateZ(z + towardPlayerZ * keyOffset);
            entityPassLight.setConstantAttenuation(
                    Act2Constants.ENTITY_JUMPSCARE_PASS_LIGHT_CONSTANT / level);
            entityPassLight.setLightOn(true);
        }

        if (entityPassRimLight != null) {
            entityPassRimLight.setTranslateX(x + towardPlayerX * fillOffset);
            entityPassRimLight.setTranslateY(y + Act2Constants.ENTITY_JUMPSCARE_PASS_FILL_HEIGHT);
            entityPassRimLight.setTranslateZ(z + towardPlayerZ * fillOffset);
            entityPassRimLight.setConstantAttenuation(
                    Act2Constants.ENTITY_JUMPSCARE_PASS_RIM_CONSTANT / level);
            entityPassRimLight.setLightOn(true);
        }
    }

    private void hideEntityPassLights() {
        if (entityPassLight != null) {
            entityPassLight.setLightOn(false);
            entityPassLight.setTranslateY(-100);
        }
        if (entityPassRimLight != null) {
            entityPassRimLight.setLightOn(false);
            entityPassRimLight.setTranslateY(-100);
        }
    }

    private void forceLampOff(int lampIndex) {
        PointLight light = lampIndex == 1 ? lamp1Light : lamp2Light;
        if (light != null && !isLampPopped(lampIndex)) {
            light.setLightOn(false);
        }
    }

    /** Both lamps strobe during entity buildup — foreshadows the pop scare without killing them. */
    public void setEntityBuildupLampStrobe(double flickerTimeSec) {
        if (!lamp1Popped) {
            setLampGlow(1, 1.0, flickerTimeSec);
        }
        if (!lamp2Popped) {
            setLampGlow(2, 1.0, flickerTimeSec + 0.17);
        }
    }

    public void clearEntityBuildupLampStrobe() {
        forceLampOff(1);
        forceLampOff(2);
    }

    /** Y-axis spin on the clock face during the 3:15 scare (degrees). */
    public void setClockSpinAngle(double degreesY) {
        if (clockSpinRotate != null) {
            clockSpinRotate.setAngle(degreesY);
        }
    }

    /** Flickering glow on the CRT during the static scare (intensity 0–1). */
    public void setTvStaticGlow(double intensity, double flickerTimeSec) {
        if (tvStaticLight == null) {
            return;
        }
        if (intensity <= 0.01) {
            tvStaticLight.setLightOn(false);
            return;
        }
        double flicker = 0.78
                + 0.22 * (Math.sin(flickerTimeSec * 29.0) * 0.6 + Math.sin(flickerTimeSec * 13.7) * 0.4);
        double level = Math.max(0.0, Math.min(1.0, intensity * flicker));
        tvStaticLight.setLightOn(true);
        tvStaticLight.setColor(Color.color(0.72 * level, 0.78 * level, 0.92 * level));
    }

    /**
     * Cross-fades the desk photo texture (0 = normal, 1 = distorted).
     * JavaFX 3D ignores Group opacity — we blend pixels on the diffuse map instead.
     */
    public void setPhotoDistortProgress(double progress) {
        if (deskPhotoMaterial == null || normalPhotoImage == null || glitchPhotoImage == null) {
            return;
        }
        double t = Math.max(0.0, Math.min(1.0, progress));
        double level = Act2Constants.TEXTURE_DIFFUSE_LEVEL;
        if (t <= 0.0) {
            deskPhotoMaterial.setDiffuseMap(normalPhotoImage);
        } else if (t >= 1.0) {
            deskPhotoMaterial.setDiffuseMap(glitchPhotoImage);
        } else {
            blendPhotoFrames(normalPhotoImage, glitchPhotoImage, t, photoBlendBuffer);
            deskPhotoMaterial.setDiffuseMap(photoBlendBuffer);
        }
        deskPhotoMaterial.setDiffuseColor(Color.color(level, level, level));
    }

    public boolean isPhotoDistortReady() {
        return deskPhotoMaterial != null && normalPhotoImage != null && glitchPhotoImage != null;
    }

    /** Distorted photo asset path (primary). */
    public static Path getDeskPhotoGlitchPath() {
        return DESK_PHOTO_GLITCH;
    }

    private void buildLivingRoom() {
        double halfX = Act2Constants.ROOM_HALF_X;
        double halfZ = Act2Constants.ROOM_HALF_Z;
        double h = Act2Constants.WALL_HEIGHT;
        double t = Act2Constants.WALL_THICKNESS;

        PhongMaterial floorMat = material(Color.web("#181410"));
        PhongMaterial wallMat = material(Color.web("#221c16"));
        PhongMaterial ceilingMat = material(Color.web("#0c0a08"));
        PhongMaterial woodMat = material(Color.web("#3a2e24"));
        PhongMaterial darkWoodMat = material(Color.web("#2a2218"));
        PhongMaterial metalMat = material(Color.web("#2e2a26"));
        PhongMaterial propMat = material(Color.web("#1a1612"));
        PhongMaterial horrorPropMat = material(Color.web("#0d0b09"));
        PhongMaterial bookshelfMat = material(Color.web("#3f3226"));
        PhongMaterial oldSofaMat = material(Color.web("#45362c"));
        PhongMaterial officeSofaMat = material(Color.web("#2e2a26"));
        PhongMaterial abandonedMat = material(Color.web("#4a3a2e"));

        Box floor = new Box(Act2Constants.ROOM_WIDTH, 0.14, Act2Constants.ROOM_DEPTH);
        floor.setMaterial(floorMat);
        worldRoot.getChildren().add(floor);

        Box ceiling = new Box(Act2Constants.ROOM_WIDTH, 0.1, Act2Constants.ROOM_DEPTH);
        ceiling.setMaterial(ceilingMat);
        ceiling.setTranslateY(h);
        worldRoot.getChildren().add(ceiling);

        worldRoot.getChildren().add(wall(wallMat, Act2Constants.ROOM_WIDTH, h, t, 0, h / 2, -halfZ));
        worldRoot.getChildren().add(wall(wallMat, Act2Constants.ROOM_WIDTH, h, t, 0, h / 2, halfZ));
        worldRoot.getChildren().add(wall(wallMat, t, h, Act2Constants.ROOM_DEPTH, -halfX, h / 2, 0));
        worldRoot.getChildren().add(wall(wallMat, t, h, Act2Constants.ROOM_DEPTH, halfX, h / 2, 0));

        // Bedroom door — behind spawn; hinged so it can slam shut on Act 1 entry.
        placeBedroomDoor(woodMat, halfZ);

        // --- Act-1 props duplicated into Act 2 (read-only from Assets/Act-1/) ---
        place(bookshelfMat, new Prop("wooden_bookshelf.obj", ACT1, 5.4, 0, -halfZ + 0.85, 0, 2.62, true, 30_000));
        place(abandonedMat, Prop.wideClipped(
                "abandoned_furn-2.obj", ACT1, -5, 0, 4.5, 90, 2.15, 2.2, null, -6.05));

        // --- TV corner (left wall): stand + TV + side table + lamp ---
        double tvStandX = -6.25;
        double tvStandZ = 0.55;
        double tvStandH = place(darkWoodMat, new Prop("wooden_desk.obj", ACT1, tvStandX, 0, tvStandZ, 90, 0.74, true, 25_000));
        double tvPropH = place(horrorPropMat, Prop.matte("old_TV.obj", ACT2, tvStandX, tvStandH + 0.03, tvStandZ, 90, 0.95, true, 20_000));
        tvAnchor = new TvAnchor(tvStandX, tvStandH + 0.03 + tvPropH * 0.42, tvStandZ);
        tvStaticLight = createTvStaticLight(tvAnchor.x(), tvAnchor.y(), tvAnchor.z());
        worldRoot.getChildren().add(tvStaticLight);

        // TV + two office sofas — triangle, seat fronts toward the screen.
        double tvSofaSize = 2.35;
        double tvSofaSpread = 1.55;
        double tvSofaExtraAngle = 24;
        double tvSofaBackX = -2.55;
        double tvSofaBackZ = tvStandZ - tvSofaSpread;
        double tvSofaFrontX = -2.85;
        double tvSofaFrontZ = tvStandZ + tvSofaSpread;
        place(officeSofaMat, Prop.longSide(
                "Office_Sofa.obj", ACT1, tvSofaBackX, 0, tvSofaBackZ,
                tvSofaYawToward(tvSofaBackX, tvSofaBackZ, tvStandX, tvStandZ) + tvSofaExtraAngle,
                tvSofaSize, true, 25_000));
        place(officeSofaMat, Prop.longSide(
                "Office_Sofa.obj", ACT1, tvSofaFrontX, 0, tvSofaFrontZ,
                tvSofaYawToward(tvSofaFrontX, tvSofaFrontZ, tvStandX, tvStandZ) - tvSofaExtraAngle,
                tvSofaSize, true, 25_000));

        // Coffee table — centroid of TV + two sofas.
        double tvCoffeeTableX = (tvStandX + tvSofaBackX + tvSofaFrontX) / 3.0;
        double tvCoffeeTableZ = (tvStandZ + tvSofaBackZ + tvSofaFrontZ) / 3.0;
        place(darkWoodMat, new Prop(
                "Wooden_Coffee_Table.obj", ACT2, tvCoffeeTableX, 0, tvCoffeeTableZ, 0, 0.88, true,
                Act2Constants.MAX_COFFEE_TABLE_FACES));

        double tvLampTableX = -5.6;
        double tvLampTableZ = -1.5;
        double tvLampTableH = place(darkWoodMat, new Prop("wooden_desk.obj", ACT1, tvLampTableX, 0, tvLampTableZ, 18, 0.58, true, 25_000));
        PlacedMesh lamp1Placed = placeMesh(propMat, Prop.matte(
                "Table_Lamp-1.obj", ACT2, tvLampTableX, tvLampTableH + 0.02, tvLampTableZ, 18, 0.98, false, 12_000));
        double lamp1H = lamp1Placed.height();
        lamp1Mesh = lamp1Placed.root();
        lamp1Anchor = new LampAnchor(1, tvLampTableX, tvLampTableH + lamp1H * 0.62, tvLampTableZ);

        // --- Sofa corner (right): larger sofa, radio on square side table, second lamp ---
        double sofaX = 6.4;
        double sofaZ = 0.1;
        place(oldSofaMat, Prop.longSide("Old_Sofa.obj", ACT1, sofaX, 0, sofaZ, -90, 2.55, true, 25_000));

        double radioTableX = 6.45;
        double radioTableZ = 4;
        double radioTableH = place(darkWoodMat, new Prop("wooden_desk.obj", ACT1, radioTableX, 0, radioTableZ, -90, 0.70, true, 25_000));
        double radioPropH = place(metalMat, new Prop("vintage_RADIO.obj", ACT2, radioTableX, radioTableH + 0.04, radioTableZ, -90, 0.38, false, 12_000));
        radioAnchor = new RadioAnchor(radioTableX, radioTableH + 0.04 + radioPropH * 0.45, radioTableZ);

        double sofaLampTableX = 6.3;
        double sofaLampTableZ = 2.3;
        double sofaLampTableH = place(darkWoodMat, new Prop("wooden_desk.obj", ACT1, sofaLampTableX, 0, sofaLampTableZ, 188, 0.64, true, 25_000));
        PlacedMesh lamp2Placed = placeMesh(propMat, Prop.matte(
                "Table_Lamp2.obj", ACT2, sofaLampTableX, sofaLampTableH + 0.02, sofaLampTableZ, 188, 1.05, false, 15_000));
        double lamp2H = lamp2Placed.height();
        lamp2Mesh = lamp2Placed.root();
        lamp2Anchor = new LampAnchor(2, sofaLampTableX, sofaLampTableH + lamp2H * 0.62, sofaLampTableZ);

        // Grandfather-scale clock (bookshelf height) on back-left wall.
        placeClock(metalMat, -3.5, -4.5, 2.62);

        // Desk + picture frames — between bedroom door and bookshelf (on floor, not in wall).
        double backWallDeskX = 2.7;
        double backWallDeskZ = -4.5;
        double backWallDeskH = place(darkWoodMat, new Prop(
                "wooden_desk.obj", ACT1, backWallDeskX, 0, backWallDeskZ, 0, 0.74, true, 25_000));
        placeDeskFramedPhoto(darkWoodMat, backWallDeskX, backWallDeskH + 0.02, backWallDeskZ - 0.08, 0);

        // Storehouse end: puzzle chest (padlock — wired in Act2InteractionController).
        double chestX = 4;
        double chestZ = 3.85;
        double chestH = place(horrorPropMat, Prop.matte(
                "CHESTbox.obj", ACT2, chestX, 0, chestZ, -160, 0.72, true, Act2Constants.MAX_CHEST_FACES));
        chestAnchor = new ChestAnchor(chestX, chestH * 0.42, chestZ);

        // Storehouse door — far (+Z) wall; duplicate of the bedroom door mesh.
        double storehouseDoorZ = halfZ - 0.14;
        double storehouseDoorH = place(woodMat, new Prop(
                "Wooden_Door.obj", ACT1, 0, 0, storehouseDoorZ, 180, 2.05, true, 30_000));
        storehouseDoorAnchor = new StorehouseDoorAnchor(0, storehouseDoorH * 0.5, storehouseDoorZ);

        placeEntityPassSilhouette(horrorPropMat);

        lamp1Light = createLampLight(tvLampTableX, tvLampTableH + lamp1H + 0.06, tvLampTableZ);
        lamp2Light = createLampLight(sofaLampTableX, sofaLampTableH + lamp2H + 0.06, sofaLampTableZ);
        lamp1Light.setLightOn(false);
        lamp2Light.setLightOn(false);
        worldRoot.getChildren().addAll(lamp1Light, lamp2Light);

        if (Act2Constants.PLACEMENT_DEBUG_LIGHT) {
            addPlacementDebugFill(h);
        }
    }

    private void addPlacementDebugFill(double wallHeight) {
        PointLight ceilingFill = new PointLight(Color.color(0.92, 0.88, 0.82));
        ceilingFill.setConstantAttenuation(0.15);
        ceilingFill.setLinearAttenuation(0.04);
        ceilingFill.setQuadraticAttenuation(0.06);
        ceilingFill.setMaxRange(Act2Constants.DEBUG_CEILING_LIGHT_RANGE);
        ceilingFill.setTranslateY(wallHeight - 0.35);
        worldRoot.getChildren().add(ceilingFill);
    }

    private PointLight createLampLight(double x, double y, double z) {
        PointLight light = new PointLight(Color.color(
                Act2Constants.LAMP_WARM_R,
                Act2Constants.LAMP_WARM_G,
                Act2Constants.LAMP_WARM_B));
        if (Act2Constants.PLACEMENT_DEBUG_LIGHT) {
            light.setConstantAttenuation(0.25);
            light.setLinearAttenuation(0.05);
            light.setQuadraticAttenuation(0.08);
            light.setMaxRange(10.0);
        } else {
            light.setConstantAttenuation(Act2Constants.LAMP_CONSTANT);
            light.setLinearAttenuation(Act2Constants.LAMP_LINEAR);
            light.setQuadraticAttenuation(Act2Constants.LAMP_QUADRATIC);
            light.setMaxRange(Act2Constants.LAMP_RANGE);
        }
        light.setTranslateX(x);
        light.setTranslateY(y);
        light.setTranslateZ(z);
        return light;
    }

    private PointLight createTvStaticLight(double x, double y, double z) {
        PointLight light = new PointLight(Color.color(0.75, 0.80, 0.92));
        light.setConstantAttenuation(0.10);
        light.setLinearAttenuation(0.48);
        light.setQuadraticAttenuation(1.05);
        light.setMaxRange(Act2Constants.TV_STATIC_LIGHT_RANGE);
        light.setTranslateX(x);
        light.setTranslateY(y);
        light.setTranslateZ(z);
        light.setLightOn(false);
        return light;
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
            double widthStretch,
            boolean forceFlatMaterial) {

        Prop(String file, Path root, double x, double y, double z, double rot, double size, boolean solid, int faces) {
            this(file, root, x, y, z, rot, size, solid, faces, ScaleMode.HEIGHT, null, null, 1, false);
        }

        /** Ignore OBJ texture — use the flat horror material passed to {@link #place}. */
        static Prop matte(String file, Path root, double x, double y, double z, double rot, double size, boolean solid, int faces) {
            return new Prop(file, root, x, y, z, rot, size, solid, faces, ScaleMode.HEIGHT, null, null, 1, true);
        }

        static Prop longSide(String file, Path root, double x, double y, double z, double rot, double size, boolean solid, int faces) {
            return new Prop(file, root, x, y, z, rot, size, solid, faces, ScaleMode.LONG_SIDE, null, null, 1, false);
        }

        static Prop clipped(String file, Path root, double x, double y, double z, double rot, double size, Double clipMinZ, Double clipMaxZ) {
            return new Prop(file, root, x, y, z, rot, size, true, 25_000, ScaleMode.HEIGHT, clipMinZ, clipMaxZ, 1, false);
        }

        static Prop wideClipped(
                String file,
                Path root,
                double x,
                double y,
                double z,
                double rot,
                double size,
                double widthStretch,
                Double clipMinZ,
                Double clipMaxZ) {
            return new Prop(file, root, x, y, z, rot, size, true, 25_000, ScaleMode.HEIGHT, clipMinZ, clipMaxZ, widthStretch, false);
        }
    }

    private enum ScaleMode {
        HEIGHT,
        LONG_SIDE
    }

    private void placeEntityPassSilhouette(PhongMaterial mat) {
        entityPassRotate = new Rotate(0, Rotate.Y_AXIS);
        entityPassRoot = new Group();
        entityPassRoot.getTransforms().add(entityPassRotate);
        entityPassRoot.setVisible(false);

        if (!tryLoadEntityMesh(mat, entityPassRoot)) {
            buildProceduralEntitySilhouette(entityPassRoot);
        }

        entityPassLight = createEntityPassLight(
                Act2Constants.ENTITY_JUMPSCARE_PASS_LIGHT_R,
                Act2Constants.ENTITY_JUMPSCARE_PASS_LIGHT_G,
                Act2Constants.ENTITY_JUMPSCARE_PASS_LIGHT_B,
                Act2Constants.ENTITY_JUMPSCARE_PASS_LIGHT_CONSTANT,
                Act2Constants.ENTITY_JUMPSCARE_PASS_LIGHT_LINEAR,
                Act2Constants.ENTITY_JUMPSCARE_PASS_LIGHT_QUADRATIC,
                Act2Constants.ENTITY_JUMPSCARE_PASS_LIGHT_RANGE);
        entityPassRimLight = createEntityPassLight(
                0.82,
                0.76,
                0.70,
                Act2Constants.ENTITY_JUMPSCARE_PASS_RIM_CONSTANT,
                Act2Constants.ENTITY_JUMPSCARE_PASS_RIM_LINEAR,
                Act2Constants.ENTITY_JUMPSCARE_PASS_RIM_QUADRATIC,
                Act2Constants.ENTITY_JUMPSCARE_PASS_RIM_RANGE);

        worldRoot.getChildren().add(entityPassRoot);
        worldRoot.getChildren().addAll(entityPassLight, entityPassRimLight);
    }

    private PointLight createEntityPassLight(
            double r,
            double g,
            double b,
            double constant,
            double linear,
            double quadratic,
            double range) {
        PointLight light = new PointLight(Color.color(r, g, b));
        light.setConstantAttenuation(constant);
        light.setLinearAttenuation(linear);
        light.setQuadraticAttenuation(quadratic);
        light.setMaxRange(range);
        light.setLightOn(false);
        light.setTranslateY(-100);
        return light;
    }

    private boolean tryLoadEntityMesh(PhongMaterial mat, Group root) {
        Path[] candidates = {
                ACT2.resolve("Entity.obj"),
                ACT1.resolve("Entity.obj"),
        };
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
                    Act2Constants.MAX_ENTITY_PASS_FACES);
            try {
                ObjLoader.LoadedMesh loaded = ObjLoader.load(
                        prop.assetRoot().resolve(prop.file()),
                        mat.getDiffuseColor(),
                        prop.clipMinZ(),
                        prop.clipMaxZ(),
                        prop.maxFaces(),
                        true);
                applyFlatMaterial(loaded.root, scareEntityMaterial());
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
                System.err.println("Act 2 entity pass could not load " + file + ": " + e.getMessage());
            }
        }
        return false;
    }

    private void buildProceduralEntitySilhouette(Group root) {
        PhongMaterial bodyMat = scareEntityMaterial();
        double scale = Act2Constants.ENTITY_JUMPSCARE_PROCEDURAL_SCALE;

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
        PhongMaterial mat = new PhongMaterial(Color.web("#6a5848"));
        mat.setSpecularColor(Color.web("#c8b8a0"));
        mat.setSpecularPower(10.0);
        return mat;
    }

    private void placeBedroomDoor(PhongMaterial woodMat, double halfZ) {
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

            bedroomDoorRotate = new Rotate(Act2Constants.ACT2_BEDROOM_DOOR_OPEN_ANGLE, Rotate.Y_AXIS);
            Group doorPivot = new Group(loaded.root);
            doorPivot.getTransforms().add(bedroomDoorRotate);
            doorPivot.setTranslateX(-worldW / 2.0);
            doorPivot.setTranslateZ(doorZ);
            worldRoot.getChildren().add(doorPivot);

            registerCollider(0, doorZ, worldW, worldD, 0);
        } catch (IOException e) {
            System.err.println("Act 2 could not load bedroom door: " + e.getMessage());
        }
    }

    private void placeClock(PhongMaterial mat, double x, double z, double targetHeight) {
        Prop prop = new Prop("Old_CLOCK.obj", ACT2, x, 0, z, 0, targetHeight, true, 15_000);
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

            if (loaded.root instanceof MeshView meshView) {
                meshView.setCullFace(CullFace.BACK);
            }

            clockSpinRotate = new Rotate(0, Rotate.Y_AXIS);
            Group clockRoot = new Group(loaded.root);
            clockRoot.getTransforms().add(clockSpinRotate);
            clockRoot.setTranslateX(x);
            clockRoot.setTranslateY(0);
            clockRoot.setTranslateZ(z);
            worldRoot.getChildren().add(clockRoot);

            clockAnchor = new ClockAnchor(x, worldH * 0.52, z);
            registerCollider(x, z, worldW, worldD, 0);
        } catch (IOException e) {
            System.err.println("Act 2 could not load Old_CLOCK.obj: " + e.getMessage());
        }
    }

    private record PlacedMesh(double height, Node root) {
    }

    private double place(PhongMaterial mat, Prop prop) {
        return placeMesh(mat, prop).height();
    }

    private PlacedMesh placeMesh(PhongMaterial mat, Prop prop) {
        try {
            ObjLoader.LoadedMesh loaded = ObjLoader.load(
                    prop.assetRoot().resolve(prop.file()),
                    mat.getDiffuseColor(),
                    prop.clipMinZ(),
                    prop.clipMaxZ(),
                    prop.maxFaces(),
                    prop.forceFlatMaterial());
            if (loaded.textured && !prop.forceFlatMaterial()) {
                dimTexturedMaterials(loaded.root, Act2Constants.TEXTURE_DIFFUSE_LEVEL);
            } else {
                applyFlatMaterial(loaded.root, mat);
            }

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

            Node placed = loaded.root;
            if (prop.widthStretch() != 1.0) {
                Group propRoot = new Group(loaded.root);
                propRoot.getTransforms().add(new Scale(prop.widthStretch(), 1, 1, 0, 0, 0));
                placed = propRoot;
            }

            placed.setTranslateX(prop.x());
            placed.setTranslateY(prop.y());
            placed.setTranslateZ(prop.z());
            worldRoot.getChildren().add(placed);

            if (prop.solid()) {
                double collW = worldW;
                double collD = worldD;
                if (Math.abs(Math.abs(prop.rotation()) - 90) < 0.1) {
                    collD *= prop.widthStretch();
                } else {
                    collW *= prop.widthStretch();
                }
                registerCollider(prop.x(), prop.z(), collW, collD, prop.rotation());
            }
            return new PlacedMesh(worldH, placed);
        } catch (IOException e) {
            System.err.println("Act 2 could not load " + prop.file() + ": " + e.getMessage());
            return new PlacedMesh(0, null);
        }
    }

    private double uniformScaleFor(ObjLoader.LoadedMesh loaded, double targetSize, ScaleMode scaleMode) {
        double nativeSize = switch (scaleMode) {
            case HEIGHT -> loaded.height;
            case LONG_SIDE -> Math.max(loaded.width, loaded.depth);
        };
        return targetSize / Math.max(nativeSize, 1e-6);
    }

    private void dimTexturedMaterials(Node node, double level) {
        if (node instanceof MeshView meshView && meshView.getMaterial() instanceof PhongMaterial phong) {
            phong.setDiffuseColor(Color.color(level, level, level));
            phong.setSpecularColor(Color.color(
                    GameConstants.MATERIAL_SPECULAR,
                    GameConstants.MATERIAL_SPECULAR,
                    GameConstants.MATERIAL_SPECULAR));
            return;
        }
        if (node instanceof Group group) {
            for (Node child : group.getChildren()) {
                dimTexturedMaterials(child, level);
            }
        }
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

    private Box wall(PhongMaterial mat, double w, double height, double d, double x, double y, double z) {
        Box wall = new Box(w, height, d);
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

    /** Y rotation so an office sofa's seat faces toward the TV. */
    private static double tvSofaYawToward(double fromX, double fromZ, double toX, double toZ) {
        return Math.toDegrees(Math.atan2(toX - fromX, toZ - fromZ));
    }

    /**
     * One framed family photo on the desk — full image UVs (pic_frames.obj atlas crops the JPG).
     */
    private void placeDeskFramedPhoto(PhongMaterial frameMat, double x, double deskTopY, double z, double yawDeg) {
        if (!Files.isRegularFile(DESK_PHOTO)) {
            System.err.println("Act 2 desk photo missing: " + DESK_PHOTO);
            return;
        }

        Image photo = new Image(DESK_PHOTO.toUri().toString(), false);
        if (photo.isError()) {
            System.err.println("Act 2 could not load desk photo: " + DESK_PHOTO);
            return;
        }

        double aspect = photo.getWidth() / Math.max(photo.getHeight(), 1.0);
        double photoH = 0.42;
        double photoW = photoH * aspect;
        if (photoW > 0.56) {
            photoW = 0.56;
            photoH = photoW / aspect;
        }
        double border = 0.028;
        double frameDepth = 0.02;
        double totalH = photoH + border * 2.0;

        PhongMaterial photoMat = new PhongMaterial();
        photoMat.setDiffuseMap(photo);
        double level = Act2Constants.TEXTURE_DIFFUSE_LEVEL;
        photoMat.setDiffuseColor(Color.color(level, level, level));
        photoMat.setSpecularColor(Color.color(
                GameConstants.MATERIAL_SPECULAR,
                GameConstants.MATERIAL_SPECULAR,
                GameConstants.MATERIAL_SPECULAR));
        photoMat.setSpecularPower(GameConstants.MATERIAL_SPECULAR_POWER);
        deskPhotoMaterial = photoMat;
        normalPhotoImage = photo;
        deskPhotoAnchor = new DeskPhotoAnchor(x, deskTopY + totalH / 2.0, z);

        glitchPhotoImage = loadGlitchPhotoImage();
        if (glitchPhotoImage != null) {
            photoBlendBuffer = createBlendBuffer(normalPhotoImage);
        } else {
            System.err.println("Act 2 desk photo glitch missing — distortion beat disabled.");
        }

        Box frame = new Box(photoW + border * 2.0, totalH, frameDepth);
        frame.setMaterial(frameMat);

        MeshView photoMesh = createPhotoQuad(photoW, photoH, photoMat);
        photoMesh.setTranslateZ(frameDepth / 2.0 + 0.002);

        Group root = new Group(frame, photoMesh);
        root.setTranslateX(x);
        root.setTranslateY(deskTopY + totalH / 2.0);
        root.setTranslateZ(z);
        if (yawDeg != 0) {
            root.getTransforms().add(new Rotate(yawDeg, Rotate.Y_AXIS));
        }
        worldRoot.getChildren().add(root);
    }

    private static MeshView createPhotoQuad(double width, double height, PhongMaterial material) {
        float halfW = (float) (width / 2.0);
        float halfH = (float) (height / 2.0);
        TriangleMesh mesh = new TriangleMesh(VertexFormat.POINT_TEXCOORD);
        mesh.getPoints().addAll(
                -halfW, -halfH, 0f,
                halfW, -halfH, 0f,
                halfW, halfH, 0f,
                -halfW, halfH, 0f);
        mesh.getTexCoords().addAll(
                0f, 1f,
                1f, 1f,
                1f, 0f,
                0f, 0f);
        mesh.getFaces().addAll(
                0, 0, 1, 1, 2, 2,
                0, 0, 2, 2, 3, 3);
        MeshView view = new MeshView(mesh);
        view.setMaterial(material);
        view.setCullFace(CullFace.NONE);
        return view;
    }

    private static Image loadGlitchPhotoImage() {
        Path path = Files.isRegularFile(DESK_PHOTO_GLITCH)
                ? DESK_PHOTO_GLITCH
                : DESK_PHOTO_GLITCH_FALLBACK;
        if (!Files.isRegularFile(path)) {
            return null;
        }
        Image image = new Image(path.toUri().toString(), false);
        if (image.isError()) {
            System.err.println("Act 2 could not load desk photo glitch: " + path);
            return null;
        }
        return image;
    }

    private static WritableImage createBlendBuffer(Image reference) {
        int w = (int) Math.max(1, reference.getWidth());
        int h = (int) Math.max(1, reference.getHeight());
        int maxDim = 768;
        if (w > maxDim || h > maxDim) {
            double scale = maxDim / (double) Math.max(w, h);
            w = Math.max(1, (int) (w * scale));
            h = Math.max(1, (int) (h * scale));
        }
        return new WritableImage(w, h);
    }

    private static void blendPhotoFrames(Image normal, Image glitch, double t, WritableImage target) {
        int w = (int) target.getWidth();
        int h = (int) target.getHeight();
        PixelReader normalReader = normal.getPixelReader();
        PixelReader glitchReader = glitch.getPixelReader();
        PixelWriter writer = target.getPixelWriter();
        double normalW = normal.getWidth();
        double normalH = normal.getHeight();
        double glitchW = glitch.getWidth();
        double glitchH = glitch.getHeight();

        for (int y = 0; y < h; y++) {
            double ny = (y + 0.5) / h;
            int sy = (int) Math.min(normalH - 1, ny * normalH);
            int gy = (int) Math.min(glitchH - 1, ny * glitchH);
            for (int x = 0; x < w; x++) {
                double nx = (x + 0.5) / w;
                int sx = (int) Math.min(normalW - 1, nx * normalW);
                int gx = (int) Math.min(glitchW - 1, nx * glitchW);
                Color from = normalReader.getColor(sx, sy);
                Color to = glitchReader.getColor(gx, gy);
                writer.setColor(x, y, from.interpolate(to, t));
            }
        }
    }
}
