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

    /** Max triangles for room furniture OBJs (blocks Chest-box.obj ≈ 500k). */
    public static final int MAX_OBJ_FACES = 30_000;

    /** Stricter cap for small clue props — keeps clue placement lightweight. */
    public static final int MAX_CLUE_OBJ_FACES = 12_000;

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

    /** Barely-there ambient — keeps silhouettes in pitch black, not flat room fill. */
    public static final double AMBIENT_LEVEL = 0.012;

    /** Matte surfaces: no specular hotspots (wood, walls, furniture in darkness). */
    public static final double MATERIAL_SPECULAR = 0.0;
    public static final double MATERIAL_SPECULAR_POWER = 1.0;

    /** Slightly dims textured albedo so objects don't read as bright under the torch. */
    public static final double TEXTURE_DIFFUSE_LEVEL = 0.72;

    /** Flashlight — tight pool around the player; corners fall off to black. */
    public static final double FLASHLIGHT_R = 0.78;
    public static final double FLASHLIGHT_G = 0.70;
    public static final double FLASHLIGHT_B = 0.52;

    public static final double FLASHLIGHT_CONSTANT_ATTENUATION = 0.35;
    public static final double FLASHLIGHT_LINEAR_ATTENUATION = 0.30;
    public static final double FLASHLIGHT_QUADRATIC_ATTENUATION = 1.05;

    public static final double FLASHLIGHT_MAX_RANGE = 6.5;

    /** Hand-held offset from the camera (world units). */
    public static final double FLASHLIGHT_FORWARD_OFFSET = 0.38;
    public static final double FLASHLIGHT_DOWN_OFFSET = 0.24;

    /** Subtle torch flicker (fraction of base color). */
    public static final double FLASHLIGHT_MICRO_FLICKER_AMP = 0.06;

    /** Chandelier — warm pool under the ceiling fixture, not whole-room fill. */
    public static final double CHANDELIER_LIGHT_R = 0.92;
    public static final double CHANDELIER_LIGHT_G = 0.76;
    public static final double CHANDELIER_LIGHT_B = 0.42;
    public static final double CHANDELIER_LIGHT_CONSTANT = 0.22;
    public static final double CHANDELIER_LIGHT_LINEAR = 0.24;
    public static final double CHANDELIER_LIGHT_QUADRATIC = 0.62;
    public static final double CHANDELIER_LIGHT_RANGE = 7.0;

    /** Slow 180° chair turn — moving-a-chair.mp3 stretched to this length. */
    public static final double CHAIR_HORROR_TURN_SECONDS = 6.0;

    /** Box 3 bulb flicker duration — failing-lightbulb.wav stops when this ends. */
    public static final double BULB_FLICKER_SECONDS = 3.0;

    /** Desk projector flash after Box 4 (seconds). */
    public static final double PROJECTOR_FLASH_SECONDS = 5.5;

    /** Whisper stretched to this length — synced with the projector flash. */
    public static final double WHISPER_PLAY_SECONDS = 3.5;

    public static final double WHISPER_VOLUME = 2.0;

    /** How long the door-rattle sfx plays before cutting off. */
    public static final double DOOR_LOCKED_SFX_SECONDS = 1.4;

    /** Minimum gap between door-rattle plays (ms). */
    public static final long DOOR_LOCKED_SFX_COOLDOWN_MS = 1600;

    /** Looping wind ambience — sits under SFX, not overpowering. */
    public static final double AMBIENT_WIND_VOLUME = 0.22;

    /** Screen-edge darkening (0 = none, 1 = opaque black). */
    public static final double VIGNETTE_EDGE_OPACITY = 0.89;
    public static final double VIGNETTE_MID_OPACITY = 0.18;

    /** Animated film grain overlay. */
    public static final double FILM_GRAIN_OPACITY = 0.15;
    public static final int FILM_GRAIN_DOTS_PER_FRAME = 12_000;
    public static final long FILM_GRAIN_INTERVAL_NS = 50_000_000L;

    /** Subtle continuous chandelier brightness wobble (fraction of base color). */
    public static final double CHANDELIER_MICRO_FLICKER_AMP = 0.04;

    /** UI / clue panel SFX (no dedicated paper clip — heavy-book at low volume). */
    public static final double PAPER_SFX_VOLUME = 0.38;

    /** Wrong combination dial feedback. */
    public static final double WRONG_LOCK_SFX_SECONDS = 0.55;
    public static final long WRONG_LOCK_SFX_COOLDOWN_MS = 450;

    /** Short whisper after the final Act 1 chest closes. */
    public static final double ACT1_COMPLETE_WHISPER_SECONDS = 4.0;
    public static final double ACT1_COMPLETE_WHISPER_VOLUME = 1.15;

    /** HUD hint after trying the door post–Act 1. */
    public static final long DOOR_HINT_DISPLAY_MS = 5500;
}
