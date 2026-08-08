package com.echoesofthemind;


public final class GameConstants {

    private GameConstants() {
    }

    public static final int VIEW_WIDTH = 1280;
    public static final int VIEW_HEIGHT = 720;

    public static final double EYE_HEIGHT = 1.65;

    /** Movement speed in world-units per second. */
    public static final double MOVE_SPEED = 4.0;

    /** Mouse sensitivity (degrees per pixel). */
    public static final double MOUSE_SENSITIVITY = 0.12;

    /** Maximum up/down look in degrees. */
    public static final double MAX_PITCH = 85.0;

    public static final double MAX_INTERACT_DISTANCE = 2.5;

    /** Preferred hold distance when the player is far from the box. */
    public static final double INSPECT_HOLD_DISTANCE = 1.35;

    /** Closest the held box sits to the camera (prevents clipping into furniture when near). */
    public static final double INSPECT_HOLD_MIN_DISTANCE = 0.48;

    /** Stop the hold point this far before the box along the look ray. */
    public static final double INSPECT_HOLD_CLEARANCE = 0.18;

    public static final double ROOM_HALF_SIZE = 5.4;

    /** Player collision radius on the XZ floor plane (blocks walking through furniture). */
    public static final double PLAYER_RADIUS = 0.35;

    /** Very low ambient — unlit areas stay near black. */
    public static final double AMBIENT_LEVEL = 0.04;

    /** Matte surfaces: no specular hotspots (wood, walls, furniture in darkness). */
    public static final double MATERIAL_SPECULAR = 0.0;
    public static final double MATERIAL_SPECULAR_POWER = 1.0;

    /** Slightly dims textured albedo so objects don't read as bright under the torch. */
    public static final double TEXTURE_DIFFUSE_LEVEL = 0.72;

    /** Flashlight color — warm and subdued, not harsh white. */
    public static final double FLASHLIGHT_R = 0.62;
    public static final double FLASHLIGHT_G = 0.58;
    public static final double FLASHLIGHT_B = 0.48;

    public static final double FLASHLIGHT_CONSTANT_ATTENUATION = 1.2;
    public static final double FLASHLIGHT_LINEAR_ATTENUATION = 0.12;
    public static final double FLASHLIGHT_QUADRATIC_ATTENUATION = 0.35;

    public static final double FLASHLIGHT_MAX_RANGE = 10.0;

    /** Warm glow from the ceiling chandelier. */
    public static final double CHANDELIER_LIGHT_R = 0.85;
    public static final double CHANDELIER_LIGHT_G = 0.72;
    public static final double CHANDELIER_LIGHT_B = 0.45;
    public static final double CHANDELIER_LIGHT_CONSTANT = 1.0;
    public static final double CHANDELIER_LIGHT_LINEAR = 0.08;
    public static final double CHANDELIER_LIGHT_QUADRATIC = 0.12;
    public static final double CHANDELIER_LIGHT_RANGE = 14.0;
}
