package com.echoesofthemind.world;

import com.echoesofthemind.Act3Constants;
import com.echoesofthemind.GameConstants;
import com.echoesofthemind.audio.Act3Sfx;
import com.echoesofthemind.camera.CameraManager;
import javafx.geometry.Point3D;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.PointLight;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.Sphere;
import javafx.scene.transform.Rotate;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Chemical glowsticks — brief green flashes while airborne only.
 * Flight lights sit on {@code worldRoot} so JavaFX illuminates the whole storehouse.
 */
public final class GlowstickManager {

    private final Group worldRoot;
    private final List<FlyingGlowstick> inFlight = new ArrayList<>();
    private double sinceLastThrowSec;

    public GlowstickManager(Group worldRoot) {
        this.worldRoot = worldRoot;
    }

    public void prepareForDarkness() {
        // Unlimited throws once darkness begins.
    }

    public boolean isOnCooldown() {
        return false;
    }

    public double getCooldownRemainingSec() {
        return 0.0;
    }

    public boolean hasLightInFlight() {
        return !inFlight.isEmpty();
    }

    public boolean tryThrow(CameraManager camera, List<CollisionBounds> colliders) {
        if (sinceLastThrowSec < Act3Constants.GLOWSTICK_THROW_MIN_INTERVAL) {
            return false;
        }
        Point3D dir = camera.getViewDirection();
        if (dir.magnitude() < 1e-6) {
            return false;
        }
        dir = dir.normalize();

        double planarLen = Math.hypot(dir.getX(), dir.getZ());
        if (planarLen < 1e-6) {
            return false;
        }
        double planarX = dir.getX() / planarLen;
        double planarZ = dir.getZ() / planarLen;

        double originX = camera.getX() + planarX * Act3Constants.GLOWSTICK_THROW_ORIGIN_FORWARD;
        double originY = camera.getY()
                - Act3Constants.GLOWSTICK_THROW_ORIGIN_DOWN
                + Math.max(0.0, dir.getY()) * 0.25;
        double originZ = camera.getZ() + planarZ * Act3Constants.GLOWSTICK_THROW_ORIGIN_FORWARD;

        sinceLastThrowSec = 0.0;
        launchProjectile(originX, originY, originZ, dir, planarX, planarZ);
        Act3Sfx.playAct3(Act3Constants.GLOWSTICK_SNAP_SFX, Act3Constants.GLOWSTICK_SNAP_VOLUME);
        return true;
    }

    public void tick(double deltaSec, List<CollisionBounds> colliders) {
        sinceLastThrowSec += deltaSec;
        tickProjectiles(deltaSec, colliders);
    }

    private void tickProjectiles(double deltaSec, List<CollisionBounds> colliders) {
        Iterator<FlyingGlowstick> it = inFlight.iterator();
        while (it.hasNext()) {
            FlyingGlowstick projectile = it.next();
            projectile.elapsedSec += deltaSec;
            projectile.vy -= Act3Constants.GLOWSTICK_GRAVITY * deltaSec;

            projectile.x += projectile.vx * deltaSec;
            projectile.y += projectile.vy * deltaSec;
            projectile.z += projectile.vz * deltaSec;

            projectile.spinAngle += projectile.spinRate * deltaSec;
            syncProjectileTransform(projectile);

            boolean timedOut = projectile.elapsedSec >= Act3Constants.GLOWSTICK_MAX_FLIGHT_SECONDS;
            boolean hitFloor = projectile.y <= Act3Constants.GLOWSTICK_FLOOR_Y;
            boolean hitBounds = outOfRoom(projectile.x, projectile.z);
            boolean pastGrace = projectile.elapsedSec >= Act3Constants.GLOWSTICK_LAUNCH_GRACE_SECONDS;
            boolean hitProp = pastGrace && blockedAt(projectile.x, projectile.z, colliders);

            if (timedOut || hitFloor || hitBounds || hitProp) {
                removeProjectile(projectile);
                it.remove();
            }
        }
    }

    private void launchProjectile(
            double x,
            double y,
            double z,
            Point3D dir,
            double planarX,
            double planarZ) {
        double speed = Act3Constants.GLOWSTICK_THROW_SPEED;

        Sphere sphere = new Sphere(Act3Constants.GLOWSTICK_PROJECTILE_RADIUS);
        sphere.setMaterial(glowstickMaterial(1.2));
        sphere.setCullFace(CullFace.NONE);

        Rotate spin = new Rotate(0, Rotate.Z_AXIS);
        Group meshRoot = new Group(sphere);
        meshRoot.getTransforms().add(spin);

        PointLight flightLight = createFlightLight();

        worldRoot.getChildren().addAll(meshRoot, flightLight);

        FlyingGlowstick projectile = new FlyingGlowstick(
                meshRoot,
                flightLight,
                spin,
                x,
                y,
                z,
                planarX * speed,
                dir.getY() * speed + 2.0,
                planarZ * speed,
                420.0 + Math.random() * 180.0);
        inFlight.add(projectile);
        syncProjectileTransform(projectile);
    }

    private void removeProjectile(FlyingGlowstick projectile) {
        projectile.light.setLightOn(false);
        worldRoot.getChildren().removeAll(projectile.meshRoot, projectile.light);
    }

    private void syncProjectileTransform(FlyingGlowstick projectile) {
        double y = Math.max(projectile.y, Act3Constants.GLOWSTICK_FLOOR_Y);
        projectile.meshRoot.setTranslateX(projectile.x);
        projectile.meshRoot.setTranslateY(y);
        projectile.meshRoot.setTranslateZ(projectile.z);
        projectile.light.setTranslateX(projectile.x);
        projectile.light.setTranslateY(y + 0.08);
        projectile.light.setTranslateZ(projectile.z);
        projectile.spin.setAngle(projectile.spinAngle);
    }

    private static PointLight createFlightLight() {
        PointLight light = new PointLight(Color.color(
                Act3Constants.GLOWSTICK_FLIGHT_R,
                Act3Constants.GLOWSTICK_FLIGHT_G,
                Act3Constants.GLOWSTICK_FLIGHT_B));
        light.setConstantAttenuation(Act3Constants.GLOWSTICK_FLIGHT_CONSTANT);
        light.setLinearAttenuation(Act3Constants.GLOWSTICK_FLIGHT_LINEAR);
        light.setQuadraticAttenuation(Act3Constants.GLOWSTICK_FLIGHT_QUADRATIC);
        light.setMaxRange(Act3Constants.GLOWSTICK_FLIGHT_RANGE);
        light.setLightOn(true);
        return light;
    }

    private static PhongMaterial glowstickMaterial(double level) {
        PhongMaterial mat = new PhongMaterial(Color.color(
                Math.min(1.0, Act3Constants.GLOWSTICK_FLIGHT_R * level * 1.4),
                Math.min(1.0, Act3Constants.GLOWSTICK_FLIGHT_G * level * 1.1),
                Math.min(1.0, Act3Constants.GLOWSTICK_FLIGHT_B * level * 1.2)));
        mat.setSpecularColor(Color.color(0.55, 0.65, 0.38));
        mat.setSpecularPower(24.0);
        return mat;
    }

    private static boolean outOfRoom(double x, double z) {
        double margin = GameConstants.PLAYER_RADIUS + 0.2;
        return Math.abs(x) > Act3Constants.ROOM_HALF_X - margin
                || Math.abs(z) > Act3Constants.ROOM_HALF_Z - margin;
    }

    private static boolean blockedAt(double x, double z, List<CollisionBounds> colliders) {
        if (colliders == null) {
            return false;
        }
        double probe = Act3Constants.GLOWSTICK_LANDING_PROBE_RADIUS;
        for (CollisionBounds box : colliders) {
            if (box.overlapsCircle(x, z, probe)) {
                return true;
            }
        }
        return false;
    }

    private static final class FlyingGlowstick {
        private final Group meshRoot;
        private final PointLight light;
        private final Rotate spin;
        private double x;
        private double y;
        private double z;
        private double vx;
        private double vy;
        private double vz;
        private double spinAngle;
        private final double spinRate;
        private double elapsedSec;

        private FlyingGlowstick(
                Group meshRoot,
                PointLight light,
                Rotate spin,
                double x,
                double y,
                double z,
                double vx,
                double vy,
                double vz,
                double spinRate) {
            this.meshRoot = meshRoot;
            this.light = light;
            this.spin = spin;
            this.x = x;
            this.y = y;
            this.z = z;
            this.vx = vx;
            this.vy = vy;
            this.vz = vz;
            this.spinRate = spinRate;
        }
    }
}
