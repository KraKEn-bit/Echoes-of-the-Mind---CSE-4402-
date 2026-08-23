package com.echoesofthemind.world;

import com.echoesofthemind.Act3Constants;

import java.util.List;

/** Act 3 Entity — frozen in glowstick light, hunts the player in darkness. */
public final class Act3EntityStalker {

    private final Act3WorldBuilder world;
    private double darkElapsedSec;
    private boolean pursuitMode;

    public Act3EntityStalker(Act3WorldBuilder world) {
        this.world = world;
    }

    public void resetForDarkness() {
        darkElapsedSec = 0.0;
        pursuitMode = false;
        world.resetEntityPosition();
    }

    public void setPursuitMode(boolean pursuitMode) {
        this.pursuitMode = pursuitMode;
    }

    public boolean tick(double deltaSec, double playerX, double playerZ, boolean lightInFlight) {
        darkElapsedSec += deltaSec;
        if (darkElapsedSec < Act3Constants.ENTITY_STALK_DELAY_SECONDS) {
            return false;
        }
        if (lightInFlight) {
            return false;
        }

        double ex = world.getEntityX();
        double ez = world.getEntityZ();
        double dx = playerX - ex;
        double dz = playerZ - ez;
        double dist = Math.hypot(dx, dz);
        if (dist <= Act3Constants.ENTITY_CATCH_DISTANCE) {
            return true;
        }

        double speed = Act3Constants.ENTITY_STALK_SPEED;
        if (pursuitMode) {
            speed *= Act3Constants.ENTITY_PURSUIT_SPEED_MULTIPLIER;
        }
        double step = Math.min(speed * deltaSec, dist - Act3Constants.ENTITY_CATCH_DISTANCE);
        double targetX = ex + (dx / dist) * step;
        double targetZ = ez + (dz / dist) * step;
        double[] resolved = resolveMove(ex, ez, targetX, targetZ, world.getColliders());
        world.setEntityPosition(resolved[0], resolved[1]);
        world.setEntityFacingPlayer(playerX, playerZ);
        return false;
    }

    public boolean isHunting(boolean lightInFlight) {
        return darkElapsedSec >= Act3Constants.ENTITY_STALK_DELAY_SECONDS && !lightInFlight;
    }

    public boolean isNearPlayer(double playerX, double playerZ) {
        double dx = playerX - world.getEntityX();
        double dz = playerZ - world.getEntityZ();
        return Math.hypot(dx, dz) <= Act3Constants.ENTITY_NEAR_DISTANCE;
    }

    public double distanceToPlayer(double playerX, double playerZ) {
        double dx = playerX - world.getEntityX();
        double dz = playerZ - world.getEntityZ();
        return Math.hypot(dx, dz);
    }

    private static double[] resolveMove(
            double fromX,
            double fromZ,
            double toX,
            double toZ,
            List<CollisionBounds> colliders) {
        double radius = Act3Constants.ENTITY_RADIUS;
        toX = clampRoomX(toX);
        toZ = clampRoomZ(toZ);

        if (!blocked(toX, toZ, radius, colliders)) {
            return new double[] { toX, toZ };
        }
        if (!blocked(toX, fromZ, radius, colliders)) {
            return new double[] { toX, fromZ };
        }
        if (!blocked(fromX, toZ, radius, colliders)) {
            return new double[] { fromX, toZ };
        }
        return new double[] { fromX, fromZ };
    }

    private static boolean blocked(double x, double z, double radius, List<CollisionBounds> colliders) {
        if (colliders == null) {
            return false;
        }
        for (CollisionBounds box : colliders) {
            if (box.overlapsCircle(x, z, radius)) {
                return true;
            }
        }
        return false;
    }

    private static double clampRoomX(double x) {
        double margin = Act3Constants.ENTITY_RADIUS + 0.15;
        return Math.max(-Act3Constants.ROOM_HALF_X + margin, Math.min(Act3Constants.ROOM_HALF_X - margin, x));
    }

    private static double clampRoomZ(double z) {
        double margin = Act3Constants.ENTITY_RADIUS + 0.15;
        return Math.max(-Act3Constants.ROOM_HALF_Z + margin, Math.min(Act3Constants.ROOM_HALF_Z - margin, z));
    }
}
