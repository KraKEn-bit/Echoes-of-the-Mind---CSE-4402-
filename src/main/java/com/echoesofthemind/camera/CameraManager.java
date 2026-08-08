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

    private double posX;
    private double posY = GameConstants.EYE_HEIGHT;
    private double posZ;

    private double yawDegrees;
    private double pitchDegrees;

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

    public void setSpawn(double x, double z, double yaw) {
        posX = x;
        posZ = z;
        posY = GameConstants.EYE_HEIGHT;
        yawDegrees = yaw;
        pitchDegrees = 0;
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
        double limit = GameConstants.ROOM_HALF_SIZE - GameConstants.PLAYER_RADIUS;
        posX = Math.max(-limit, Math.min(limit, posX));
        posZ = Math.max(-limit, Math.min(limit, posZ));
        posY = GameConstants.EYE_HEIGHT;
    }

    private void syncTransforms() {
        cameraRig.setTranslateX(posX);
        cameraRig.setTranslateY(posY);
        cameraRig.setTranslateZ(posZ);
        yawPivot.setRotate(yawDegrees);
        pitchPivot.setRotate(pitchDegrees);
    }
}
