package com.echoesofthemind.camera;

import com.echoesofthemind.GameConstants;
import com.echoesofthemind.world.CollisionBounds;
import javafx.geometry.Point3D;
import javafx.scene.Group;
import javafx.scene.PerspectiveCamera;
import javafx.scene.transform.Rotate;

import java.util.Collections;
import java.util.List;

/**
 * First-person camera: translate → yaw → pitch → camera.
 *
 * JavaFX {@link PerspectiveCamera} looks along +Z with Y-down in view space.
 * A fixed 180° X rotation on the camera converts that to a normal Y-up FPS view
 * looking along -Z — without this, the whole room appears upside-down on the ceiling.
 */
public class CameraManager {

    private final Group cameraRig = new Group();
    private final Group yawPivot = new Group();
    private final Group pitchPivot = new Group();
    private final PerspectiveCamera camera = new PerspectiveCamera(true);

    private List<CollisionBounds> colliders = Collections.emptyList();

    private double roomHalfX = GameConstants.ROOM_HALF_SIZE;
    private double roomHalfZ = GameConstants.ROOM_HALF_SIZE;

    private double posX;
    private double posY = GameConstants.EYE_HEIGHT;
    private double posZ;

    private double yawDegrees;
    private double pitchDegrees;
    private double shakeOffsetX;
    private double shakeOffsetY;
    private double shakeIntensity;
    private double shakeDurationRemaining;

    private final java.util.Random shakeRng = new java.util.Random();

    public CameraManager() {
        camera.setNearClip(0.1);
        camera.setFarClip(1000.0);
        camera.setFieldOfView(70);

        // Y-down/+Z camera → Y-up looking down -Z (fixes "furniture on ceiling")
        camera.getTransforms().add(new Rotate(180, Rotate.X_AXIS));

        pitchPivot.getChildren().add(camera);
        yawPivot.getChildren().add(pitchPivot);
        cameraRig.getChildren().add(yawPivot);

        yawPivot.setRotationAxis(Rotate.Y_AXIS);
        pitchPivot.setRotationAxis(Rotate.X_AXIS);

        syncTransforms();
    }

    public Group getCameraRig() {
        return cameraRig;
    }

    public PerspectiveCamera getCamera() {
        return camera;
    }

    public double getX() {
        return posX;
    }

    public double getY() {
        return posY;
    }

    public double getZ() {
        return posZ;
    }

    public void setColliders(List<CollisionBounds> colliders) {
        this.colliders = colliders != null ? colliders : Collections.emptyList();
    }

    public void setRoomBounds(double halfX, double halfZ) {
        this.roomHalfX = halfX;
        this.roomHalfZ = halfZ;
        clampInsideRoom();
        syncTransforms();
    }

    public void setSpawn(double x, double z, double yaw) {
        posX = x;
        posZ = z;
        posY = GameConstants.EYE_HEIGHT;
        yawDegrees = yaw;
        pitchDegrees = 0;
        syncTransforms();
    }

    /** Instantly aim at a world point — used for scripted scare framing. */
    public void snapLookAt(double targetX, double targetY, double targetZ) {
        double dx = targetX - posX;
        double dy = targetY - posY;
        double dz = targetZ - posZ;
        yawDegrees = Math.toDegrees(Math.atan2(dx, dz));
        double horizontal = Math.hypot(dx, dz);
        if (horizontal > 1e-6) {
            pitchDegrees = Math.toDegrees(Math.atan2(dy, horizontal));
        } else {
            pitchDegrees = 0;
        }
        pitchDegrees = Math.max(-GameConstants.MAX_PITCH, Math.min(GameConstants.MAX_PITCH, pitchDegrees));
        syncTransforms();
    }

    public void applyMouseLook(double deltaPixelsX, double deltaPixelsY) {
        yawDegrees -= deltaPixelsX * GameConstants.MOUSE_SENSITIVITY;
        // After the camera's fixed 180° X, mouse-Y sign matches natural look
        pitchDegrees -= deltaPixelsY * GameConstants.MOUSE_SENSITIVITY;
        pitchDegrees = Math.max(-GameConstants.MAX_PITCH, Math.min(GameConstants.MAX_PITCH, pitchDegrees));
        syncTransforms();
    }

    /**
     * Look direction in scene space. Local +Z is forward after the Y-up fix rotate.
     */
    public Point3D getViewDirection() {
        syncTransforms();
        return camera.getLocalToSceneTransform().deltaTransform(0, 0, 1).normalize();
    }

    public void moveForward(double amount) {
        applyPlanarOffset(getPlanarForward(), amount);
    }

    public void moveBackward(double amount) {
        applyPlanarOffset(getPlanarForward(), -amount);
    }

    public void strafeLeft(double amount) {
        applyPlanarOffset(getPlanarRight(), -amount);
    }

    public void strafeRight(double amount) {
        applyPlanarOffset(getPlanarRight(), amount);
    }

    public void triggerShake(double intensity, double durationSec) {
        shakeIntensity = Math.max(shakeIntensity, Math.max(0.0, Math.min(1.0, intensity)));
        shakeDurationRemaining = Math.max(shakeDurationRemaining, durationSec);
    }

    public void tickShake(double deltaSec) {
        if (shakeDurationRemaining <= 0.0) {
            shakeIntensity = 0.0;
            shakeOffsetX = 0.0;
            shakeOffsetY = 0.0;
            syncTransforms();
            return;
        }
        shakeDurationRemaining -= deltaSec;
        double decay = Math.max(0.0, shakeDurationRemaining / 0.45);
        double amp = shakeIntensity * decay * 0.11;
        shakeOffsetX = (shakeRng.nextDouble() - 0.5) * amp;
        shakeOffsetY = (shakeRng.nextDouble() - 0.5) * amp * 0.65;
        syncTransforms();
    }

    private Point3D getPlanarForward() {
        syncTransforms();
        return planarNormalize(camera.getLocalToSceneTransform().deltaTransform(0, 0, 1));
    }

    /** Right-hand strafe axis on the floor (inverted to match Y-up camera fix). */
    private Point3D getPlanarRight() {
        Point3D forward = getPlanarForward();
        return new Point3D(-forward.getZ(), 0, forward.getX());
    }

    private Point3D planarNormalize(Point3D vector) {
        double x = vector.getX();
        double z = vector.getZ();
        double len = Math.hypot(x, z);
        if (len < 1e-8) {
            return new Point3D(0, 0, -1);
        }
        return new Point3D(x / len, 0, z / len);
    }

    private void applyPlanarOffset(Point3D axis, double amount) {
        double dx = axis.getX() * amount;
        double dz = axis.getZ() * amount;

        double nextX = posX + dx;
        if (!collides(nextX, posZ)) {
            posX = nextX;
        }
        double nextZ = posZ + dz;
        if (!collides(posX, nextZ)) {
            posZ = nextZ;
        }

        clampInsideRoom();
        syncTransforms();
    }

    private boolean collides(double x, double z) {
        double radius = GameConstants.PLAYER_RADIUS;
        for (CollisionBounds box : colliders) {
            if (box.overlapsCircle(x, z, radius)) {
                return true;
            }
        }
        return false;
    }

    private void clampInsideRoom() {
        double margin = GameConstants.PLAYER_RADIUS;
        posX = Math.max(-roomHalfX + margin, Math.min(roomHalfX - margin, posX));
        posZ = Math.max(-roomHalfZ + margin, Math.min(roomHalfZ - margin, posZ));
        posY = GameConstants.EYE_HEIGHT;
    }

    private void syncTransforms() {
        cameraRig.setTranslateX(posX + shakeOffsetX);
        cameraRig.setTranslateY(posY + shakeOffsetY);
        cameraRig.setTranslateZ(posZ);
        yawPivot.setRotate(yawDegrees);
        pitchPivot.setRotate(pitchDegrees);
    }
}
