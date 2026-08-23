package com.echoesofthemind.world;

import com.echoesofthemind.Act2Constants;
import com.echoesofthemind.Act3Constants;
import com.echoesofthemind.Act4Constants;
import com.echoesofthemind.GameConstants;
import com.echoesofthemind.assets.ObjLoader;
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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Act 4 bedroom — safelight darkroom with desk, reel, and develop tray. */
public class Act4WorldBuilder {

    private static final Path ACT1 = Path.of("Assets", "Act-1");
    private static final Path ACT2 = Path.of("Assets", "Act-2");
    private static final Path ACT4 = Path.of("Assets", "Act-4");
    private static final Path DESK_PHOTO = ACT2.resolve("textures/wall_photo.jpg");
    private static final Path DESK_PHOTO_GLITCH = ACT2.resolve("distorted-family-photo.png");
    private static final Path DESK_PHOTO_GLITCH_FALLBACK = ACT2.resolve("textures/wall_photo_glitch.jpg");

    private final Group worldRoot = new Group();
    private final List<CollisionBounds> colliders = new ArrayList<>();

    private PointLight safelight;
    private PointLight trayGlowLight;
    private PointLight projectorLight;
    private DevelopTrayAnchor developTrayAnchor;
    private FilmReelAnchor filmReelAnchor;
    private DeskPhotoAnchor deskPhotoAnchor;
    private Group deskPhotoRoot;
    private PhongMaterial deskPhotoMaterial;
    private Image normalPhotoImage;
    private Image glitchPhotoImage;
    private WritableImage photoBlendBuffer;
    private double deskHeight;

    private Group entityRoot;
    private Rotate entityRotate;
    private PointLight entityRevealKeyLight;
    private PointLight entityRevealRimLight;

    public Act4WorldBuilder() {
        buildDarkroom();
    }

    public record DevelopTrayAnchor(double x, double y, double z) {
    }

    public record FilmReelAnchor(double x, double y, double z) {
    }

    public record DeskPhotoAnchor(double x, double y, double z) {
    }

    public Group getWorldRoot() {
        return worldRoot;
    }

    public List<CollisionBounds> getColliders() {
        return Collections.unmodifiableList(colliders);
    }

    public DevelopTrayAnchor getDevelopTrayAnchor() {
        return developTrayAnchor;
    }

    public FilmReelAnchor getFilmReelAnchor() {
        return filmReelAnchor;
    }

    public DeskPhotoAnchor getDeskPhotoAnchor() {
        return deskPhotoAnchor;
    }

    public void revealDeskPhoto() {
        if (deskPhotoRoot != null) {
            deskPhotoRoot.setVisible(true);
        }
    }

    public boolean isPhotoDistortReady() {
        return deskPhotoMaterial != null && normalPhotoImage != null && glitchPhotoImage != null;
    }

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

    /** Wall projection flicker while the reel plays. */
    public void setProjectorGlow(double intensity, double flickerTimeSec) {
        if (projectorLight == null) {
            return;
        }
        if (intensity <= 0.01) {
            projectorLight.setLightOn(false);
            return;
        }
        double flicker = 0.74
                + 0.26 * (Math.sin(flickerTimeSec * 24.0) * 0.55 + Math.sin(flickerTimeSec * 11.3) * 0.45);
        double level = Math.max(0.0, Math.min(1.0, intensity * flicker));
        projectorLight.setLightOn(true);
        projectorLight.setColor(Color.color(0.78 * level, 0.82 * level, 0.96 * level));
    }

    /** Tray chemistry glow after the fixer is poured into the flask. */
    public void setTrayDeveloping(boolean developing) {
        if (trayGlowLight != null) {
            trayGlowLight.setLightOn(developing);
        }
    }

    /** Cuts safelight and tray glow for the finale blackout beat. */
    public void setDarkroomLightsEnabled(boolean enabled) {
        if (safelight != null) {
            safelight.setLightOn(enabled);
            if (enabled) {
                safelight.setColor(Color.color(
                        Act4Constants.SAFELIGHT_R,
                        Act4Constants.SAFELIGHT_G,
                        Act4Constants.SAFELIGHT_B));
            }
        }
        if (!enabled && trayGlowLight != null) {
            trayGlowLight.setLightOn(false);
        }
        if (!enabled && projectorLight != null) {
            projectorLight.setLightOn(false);
        }
    }

    /** Safelight strobe while the room dies — level 0..1. */
    public void setDarkroomLightLevel(double level, double flickerTimeSec) {
        if (safelight == null) {
            return;
        }
        if (level <= 0.01) {
            safelight.setLightOn(false);
            if (trayGlowLight != null) {
                trayGlowLight.setLightOn(false);
            }
            if (projectorLight != null) {
                projectorLight.setLightOn(false);
            }
            return;
        }
        double pulse = 0.68 + 0.32 * (Math.sin(flickerTimeSec * 34.0) * 0.55
                + Math.sin(flickerTimeSec * 19.7) * 0.45);
        double scaled = Math.max(0.0, Math.min(1.0, level * pulse));
        safelight.setLightOn(scaled > 0.04);
        safelight.setColor(Color.color(
                Act4Constants.SAFELIGHT_R * scaled,
                Act4Constants.SAFELIGHT_G * scaled,
                Act4Constants.SAFELIGHT_B * scaled));
        if (trayGlowLight != null) {
            trayGlowLight.setLightOn(scaled > 0.22);
        }
        if (projectorLight != null) {
            projectorLight.setLightOn(false);
        }
    }

    /** Face-on capture pose with harsh key + rim. */
    public void setEntityCapturePose(
            double x,
            double z,
            double towardPlayerX,
            double towardPlayerZ,
            double lightIntensity) {
        if (entityRoot == null || entityRevealKeyLight == null || entityRevealRimLight == null) {
            return;
        }
        entityRoot.setTranslateX(x);
        entityRoot.setTranslateZ(z);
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
        if (entityRevealKeyLight != null) {
            entityRevealKeyLight.setLightOn(false);
        }
        if (entityRevealRimLight != null) {
            entityRevealRimLight.setLightOn(false);
        }
        if (entityRoot != null) {
            entityRoot.setVisible(false);
        }
    }

    private void buildDarkroom() {
        double half = Act4Constants.ROOM_HALF;
        double h = Act4Constants.WALL_HEIGHT;
        double t = Act4Constants.WALL_THICKNESS;

        PhongMaterial floorMat = flatMat(Color.web("#1a1410"));
        PhongMaterial wallMat = flatMat(Color.web("#241c18"));
        PhongMaterial ceilingMat = flatMat(Color.web("#100c0a"));
        PhongMaterial deskMat = flatMat(Color.web("#4a3020"));
        PhongMaterial bedMat = flatMat(Color.web("#2e2620"));
        PhongMaterial doorMat = flatMat(Color.web("#2a2018"));
        PhongMaterial propMat = flatMat(Color.web("#1e1814"));

        Box floor = new Box(Act4Constants.ROOM_SIZE, 0.15, Act4Constants.ROOM_SIZE);
        floor.setMaterial(floorMat);
        worldRoot.getChildren().add(floor);

        Box ceiling = new Box(Act4Constants.ROOM_SIZE, 0.1, Act4Constants.ROOM_SIZE);
        ceiling.setMaterial(ceilingMat);
        ceiling.setTranslateY(h);
        worldRoot.getChildren().add(ceiling);

        worldRoot.getChildren().add(wall(wallMat, Act4Constants.ROOM_SIZE, h, t, 0, h / 2, -half));
        worldRoot.getChildren().add(wall(wallMat, Act4Constants.ROOM_SIZE, h, t, 0, h / 2, half));
        worldRoot.getChildren().add(wall(wallMat, t, h, Act4Constants.ROOM_SIZE, -half, h / 2, 0));
        worldRoot.getChildren().add(wall(wallMat, t, h, Act4Constants.ROOM_SIZE, half, h / 2, 0));

        deskHeight = place(
                deskMat,
                new Prop(
                        "wooden_desk.obj",
                        Act4Constants.DESK_X,
                        0,
                        Act4Constants.DESK_Z,
                        0,
                        Act4Constants.DESK_TARGET_SIZE,
                        true,
                        25_000));
        place(bedMat, new Prop("Wooden_Bed.obj", -4.4, 0, -1.2, 90, 2.75, true, 25_000));
        place(doorMat, new Prop("Wooden_Door.obj", 1.5, 0, half - 0.12, 0, 2.15, true, 30_000));

        double reelX = Act4Constants.DESK_X + Act4Constants.DESK_REEL_X_OFFSET;
        double reelY = deskHeight + 0.02;
        double reelZ = Act4Constants.DESK_Z + Act4Constants.DESK_REEL_Z_OFFSET;
        double reelH = place(propMat, new Prop("film_reel.obj", reelX, reelY, reelZ, 18, 0.14, false, 12_000));
        filmReelAnchor = new FilmReelAnchor(reelX, reelY + reelH * 0.55, reelZ);

        double flaskX = Act4Constants.DESK_X;
        double flaskY = deskHeight + 0.02;
        double flaskZ = Act4Constants.DESK_Z + Act4Constants.DESK_FLASK_Z_OFFSET;
        double flaskH = placeDevelopFlasks(flaskX, flaskY, flaskZ);
        developTrayAnchor = new DevelopTrayAnchor(flaskX, flaskY + flaskH * 0.62, flaskZ);

        safelight = new PointLight(Color.color(
                Act4Constants.SAFELIGHT_R,
                Act4Constants.SAFELIGHT_G,
                Act4Constants.SAFELIGHT_B));
        safelight.setConstantAttenuation(Act4Constants.SAFELIGHT_CONSTANT);
        safelight.setLinearAttenuation(Act4Constants.SAFELIGHT_LINEAR);
        safelight.setQuadraticAttenuation(Act4Constants.SAFELIGHT_QUADRATIC);
        safelight.setMaxRange(Act4Constants.SAFELIGHT_RANGE);
        safelight.setTranslateX(Act4Constants.DESK_X - 0.38);
        safelight.setTranslateY(deskHeight + 0.88);
        safelight.setTranslateZ(Act4Constants.DESK_Z - 0.06);
        worldRoot.getChildren().add(safelight);

        trayGlowLight = new PointLight(Color.color(
                Act4Constants.TRAY_GLOW_R,
                Act4Constants.TRAY_GLOW_G,
                Act4Constants.TRAY_GLOW_B));
        trayGlowLight.setConstantAttenuation(0.22);
        trayGlowLight.setLinearAttenuation(0.28);
        trayGlowLight.setQuadraticAttenuation(0.55);
        trayGlowLight.setMaxRange(3.2);
        trayGlowLight.setTranslateX(developTrayAnchor.x());
        trayGlowLight.setTranslateY(developTrayAnchor.y());
        trayGlowLight.setTranslateZ(developTrayAnchor.z());
        trayGlowLight.setLightOn(false);
        worldRoot.getChildren().add(trayGlowLight);

        projectorLight = new PointLight(Color.color(0.78, 0.82, 0.96));
        projectorLight.setConstantAttenuation(0.28);
        projectorLight.setLinearAttenuation(0.18);
        projectorLight.setQuadraticAttenuation(0.42);
        projectorLight.setMaxRange(Act4Constants.REEL_PROJECTOR_LIGHT_RANGE);
        projectorLight.setTranslateX(Act4Constants.DESK_X - 0.35);
        projectorLight.setTranslateY(deskHeight + 0.62);
        projectorLight.setTranslateZ(Act4Constants.DESK_Z - 0.05);
        projectorLight.setLightOn(false);
        worldRoot.getChildren().add(projectorLight);

        PhongMaterial frameMat = flatMat(Color.web("#2a2018"));
        placeDeskFramedPhoto(
                frameMat,
                Act4Constants.DESK_X + Act4Constants.DESK_PHOTO_X_OFFSET,
                deskHeight + 0.02,
                Act4Constants.DESK_Z + Act4Constants.DESK_PHOTO_Z_OFFSET,
                0);
        placeFinaleEntity();
    }

    private static Box wall(PhongMaterial mat, double w, double h, double t, double x, double y, double z) {
        Box box = new Box(w, h, t);
        box.setMaterial(mat);
        box.setTranslateX(x);
        box.setTranslateY(y);
        box.setTranslateZ(z);
        return box;
    }

    private static PhongMaterial flatMat(Color color) {
        PhongMaterial mat = new PhongMaterial(color);
        mat.setSpecularColor(Color.color(0.08, 0.07, 0.06));
        mat.setSpecularPower(GameConstants.MATERIAL_SPECULAR_POWER);
        return mat;
    }

    private double placeDevelopFlasks(double x, double y, double z) {
        try {
            ObjLoader.LoadedMesh loaded = ObjLoader.load(
                    ACT4.resolve(Act4Constants.DEVELOP_FLASK_OBJ),
                    Color.web("#7a7068"),
                    null,
                    null,
                    35_000,
                    false);

            double uniformScale = uniformScaleFor(loaded, Act4Constants.DEVELOP_FLASK_TARGET_SIZE);
            loaded.root.getTransforms().add(new Scale(uniformScale, uniformScale, uniformScale, 0, 0, 0));

            double worldH = loaded.height * uniformScale;
            if (loaded.root instanceof MeshView meshView) {
                meshView.setCullFace(CullFace.BACK);
            } else if (loaded.root instanceof Group group) {
                setCullFace(group);
            }

            loaded.root.setTranslateX(x);
            loaded.root.setTranslateY(y);
            loaded.root.setTranslateZ(z);
            worldRoot.getChildren().add(loaded.root);
            return worldH;
        } catch (IOException e) {
            System.err.println("Act 4 could not load develop flask: " + e.getMessage());
            developTrayAnchor = new DevelopTrayAnchor(x, y + 0.12, z);
            return 0;
        }
    }

    private static void setCullFace(Group group) {
        for (Node child : group.getChildren()) {
            if (child instanceof MeshView meshView) {
                meshView.setCullFace(CullFace.BACK);
            } else if (child instanceof Group nested) {
                setCullFace(nested);
            }
        }
    }

    private double place(PhongMaterial mat, Prop prop) {
        try {
            ObjLoader.LoadedMesh loaded = ObjLoader.load(
                    ACT1.resolve(prop.file()),
                    mat.getDiffuseColor(),
                    null,
                    null,
                    prop.maxFaces(),
                    true);
            applyFlat(loaded.root, mat);

            double uniformScale = uniformScaleFor(loaded, prop.targetSize());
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
                registerCollider(prop.x(), prop.z(), worldW, worldD, prop.rotation());
            }
            return worldH;
        } catch (IOException e) {
            System.err.println("Act 4 could not load " + prop.file() + ": " + e.getMessage());
            return 0;
        }
    }

    private static void applyFlat(Node root, PhongMaterial mat) {
        if (root instanceof MeshView meshView) {
            meshView.setMaterial(mat);
        } else if (root instanceof Group group) {
            for (Node child : group.getChildren()) {
                applyFlat(child, mat);
            }
        }
    }

    private static double uniformScaleFor(ObjLoader.LoadedMesh loaded, double targetSize) {
        double maxDim = Math.max(Math.max(loaded.width, loaded.height), loaded.depth);
        if (maxDim < 1e-6) {
            return 1.0;
        }
        return targetSize / maxDim;
    }

    private void registerCollider(double x, double z, double worldW, double worldD, double rotationDeg) {
        double collW = worldW;
        double collD = worldD;
        if (Math.abs(Math.abs(rotationDeg) - 90) < 0.1) {
            collW = worldD;
            collD = worldW;
        }
        colliders.add(new CollisionBounds(x, z, collW / 2.0, collD / 2.0));
    }

    private record Prop(
            String file,
            double x,
            double y,
            double z,
            double rotation,
            double targetSize,
            boolean solid,
            int maxFaces) {
    }

    private void placeDeskFramedPhoto(PhongMaterial frameMat, double x, double deskTopY, double z, double yawDeg) {
        if (!Files.isRegularFile(DESK_PHOTO)) {
            System.err.println("Act 4 desk photo missing: " + DESK_PHOTO);
            return;
        }

        Image photo = new Image(DESK_PHOTO.toUri().toString(), false);
        if (photo.isError()) {
            System.err.println("Act 4 could not load desk photo: " + DESK_PHOTO);
            return;
        }

        double aspect = photo.getWidth() / Math.max(photo.getHeight(), 1.0);
        double photoH = 0.36;
        double photoW = photoH * aspect;
        if (photoW > 0.48) {
            photoW = 0.48;
            photoH = photoW / aspect;
        }
        double border = 0.024;
        double frameDepth = 0.018;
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
            System.err.println("Act 4 desk photo glitch missing — distortion beat disabled.");
        }

        Box frame = new Box(photoW + border * 2.0, totalH, frameDepth);
        frame.setMaterial(frameMat);

        MeshView photoMesh = createPhotoQuad(photoW, photoH, photoMat);
        photoMesh.setTranslateZ(frameDepth / 2.0 + 0.002);

        deskPhotoRoot = new Group(frame, photoMesh);
        deskPhotoRoot.setTranslateX(x);
        deskPhotoRoot.setTranslateY(deskTopY + totalH / 2.0);
        deskPhotoRoot.setTranslateZ(z);
        deskPhotoRoot.setVisible(false);
        if (yawDeg != 0) {
            deskPhotoRoot.getTransforms().add(new Rotate(yawDeg, Rotate.Y_AXIS));
        }
        worldRoot.getChildren().add(deskPhotoRoot);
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
            System.err.println("Act 4 could not load desk photo glitch: " + path);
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

    private void placeFinaleEntity() {
        entityRotate = new Rotate(0, Rotate.Y_AXIS);
        entityRoot = new Group();
        entityRoot.getTransforms().add(entityRotate);
        entityRoot.setTranslateY(Act3Constants.ENTITY_Y);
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
        entityRevealRimLight = createEntityRevealLight(
                0.84, 0.78, 0.72, Act3Constants.ENTITY_REVEAL_RIM_RANGE, 0.12, 0.16, 0.36);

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
            try {
                ObjLoader.LoadedMesh loaded = ObjLoader.load(
                        file,
                        mat.getDiffuseColor(),
                        null,
                        null,
                        Act3Constants.MAX_ENTITY_FACES,
                        true);
                applyFlat(loaded.root, mat);
                double uniformScale = uniformScaleFor(loaded, 2.25);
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
                System.err.println("Act 4 entity could not load " + file + ": " + e.getMessage());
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

    private static PhongMaterial scareEntityMaterial() {
        PhongMaterial mat = new PhongMaterial(Color.web("#8a7868"));
        mat.setSpecularColor(Color.web("#d8c8b0"));
        mat.setSpecularPower(12.0);
        return mat;
    }
}
