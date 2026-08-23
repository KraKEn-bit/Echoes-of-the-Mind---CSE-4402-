package com.echoesofthemind;

/** Tuning for Act 3 — pitch-black storehouse infiltration. */
public final class Act3Constants {

    private Act3Constants() {
    }

    /** Wide storehouse — infiltration in, sprint back out during the later chase beat. */
    public static final double ROOM_WIDTH = 16.0;
    public static final double ROOM_DEPTH = 12.0;
    public static final double WALL_HEIGHT = 3.0;
    public static final double WALL_THICKNESS = 0.2;

    public static final double ROOM_HALF_X = ROOM_WIDTH / 2.0;
    public static final double ROOM_HALF_Z = ROOM_DEPTH / 2.0;

    /** Just inside the entrance — door slams shut behind the player. */
    public static final double SPAWN_X = 0.0;
    public static final double SPAWN_Z = -4.85;
    public static final double SPAWN_YAW = 180.0;

    /** Torch stays on after the door slam so the player can read the room and spot the Entity. */
    public static final double REVEAL_SECONDS = 5.0;
    /** Hard on/off flicker — matched to failing-lightbulb.wav (~3s). */
    public static final double TORCH_DYING_SECONDS = GameConstants.BULB_FLICKER_SECONDS;
    public static final double TORCH_DYING_BLINK_INTERVAL = 0.16;

    /** Same hinged-door slam as Act 1 → Act 2 bedroom entry. */
    public static final double ENTRANCE_DOOR_OPEN_ANGLE = 86.0;
    public static final double ENTRANCE_DOOR_SLAM_SECONDS = 0.62;
    public static final String ENTRANCE_DOOR_SLAM_SFX = "door-slam-heavy.wav";
    public static final double ENTRANCE_DOOR_SLAM_VOLUME = 1.0;

    public static final String TORCH_DYING_SFX = "failing-lightbulb.wav";
    public static final double TORCH_DYING_SFX_VOLUME = 0.72;

    /** Plays once the torch dies and the storehouse goes pitch black. */
    public static final String TORCH_DEATH_LAUGH_SFX = "evil-laugh-08.wav";
    public static final double TORCH_DEATH_LAUGH_VOLUME = 0.72;

    /** Player roots to the spot — movement locked through reveal and torch death. */
    public static final String FRIGHT_BREATHING_SFX = Act2Constants.CHASE_BREATHING_SFX;
    public static final double FRIGHT_BREATHING_VOLUME = 0.68;
    public static final double FRIGHT_BREATHING_FADE_IN_SECONDS = 1.2;
    public static final double FRIGHT_BREATHING_FADE_OUT_SECONDS = 1.4;
    public static final double FRIGHT_ATMOSPHERE_PRESSURE = 1.08;
    /** Act 3 — softer film grain and torch wobble than Act 2 baseline. */
    public static final double FILM_GRAIN_SCALE = 0.62;
    public static final double FLASHLIGHT_MICRO_FLICKER_AMP = 0.032;
    public static final String[] FRIGHT_REVEAL_LINES = {
            "It's… standing there.",
            "Don't move. Don't breathe.",
            "It knows I'm here."
    };
    /** When each inner-voice line appears during the reveal beat. */
    public static final double[] FRIGHT_REVEAL_LINE_AT_SECONDS = { 0.0, 1.7, 3.5 };

    /** Entity stands mid-room — visible during the reveal beat. */
    public static final double ENTITY_X = 0.0;
    public static final double ENTITY_Y = 0.0;
    public static final double ENTITY_Z = 2.4;
    public static final double ENTITY_YAW = 180.0;

    /** Front-lit key + rim so the Entity reads during the reveal beat (not a black silhouette). */
    public static final double ENTITY_REVEAL_KEY_OFFSET = 0.9;
    public static final double ENTITY_REVEAL_RIM_OFFSET = 1.3;
    public static final double ENTITY_REVEAL_KEY_HEIGHT = 1.6;
    public static final double ENTITY_REVEAL_RIM_HEIGHT = 1.05;
    public static final double ENTITY_REVEAL_KEY_RANGE = 9.5;
    public static final double ENTITY_REVEAL_RIM_RANGE = 8.5;
    public static final double ENTITY_REVEAL_KEY_R = 0.92;
    public static final double ENTITY_REVEAL_KEY_G = 0.82;
    public static final double ENTITY_REVEAL_KEY_B = 0.72;

    /** Torch during reveal — same feel as Act 2. */
    public static final double FLASHLIGHT_R = Act2Constants.FLASHLIGHT_R;
    public static final double FLASHLIGHT_G = Act2Constants.FLASHLIGHT_G;
    public static final double FLASHLIGHT_B = Act2Constants.FLASHLIGHT_B;
    public static final double FLASHLIGHT_CONSTANT = Act2Constants.FLASHLIGHT_CONSTANT;
    public static final double FLASHLIGHT_LINEAR = Act2Constants.FLASHLIGHT_LINEAR;
    public static final double FLASHLIGHT_QUADRATIC = Act2Constants.FLASHLIGHT_QUADRATIC;
    public static final double FLASHLIGHT_MAX_RANGE = Act2Constants.FLASHLIGHT_MAX_RANGE;

    /** Enough ambient to read silhouettes under the torch during reveal. */
    public static final double REVEAL_AMBIENT_R = 0.008;
    public static final double REVEAL_AMBIENT_G = 0.009;
    public static final double REVEAL_AMBIENT_B = 0.014;

    /** After torch death — suffocating black. */
    public static final double DARK_AMBIENT_R = 0.002;
    public static final double DARK_AMBIENT_G = 0.002;
    public static final double DARK_AMBIENT_B = 0.003;

    public static final long DARK_HINT_MS = 7000;
    public static final String DARK_HINT =
            "[ Q ] Throw a glowstick — the room lights up only while it flies.";

    /** In-flight flash only — unlimited throws, no cooldown. */
    public static final double GLOWSTICK_THROW_MIN_INTERVAL = 0.32;

    public static final double GLOWSTICK_THROW_SPEED = 10.5;
    public static final double GLOWSTICK_GRAVITY = 14.0;
    public static final double GLOWSTICK_FLOOR_Y = 0.12;
    public static final double GLOWSTICK_PROJECTILE_RADIUS = 0.075;
    public static final double GLOWSTICK_THROW_ORIGIN_FORWARD = 0.42;
    public static final double GLOWSTICK_THROW_ORIGIN_DOWN = 0.2;
    public static final double GLOWSTICK_MAX_FLIGHT_SECONDS = 3.5;
    public static final double GLOWSTICK_LAUNCH_GRACE_SECONDS = 0.14;
    public static final double GLOWSTICK_LANDING_PROBE_RADIUS = 0.38;

    /** Harsh green emission while the stick is airborne. */
    public static final double GLOWSTICK_FLIGHT_R = 0.38;
    public static final double GLOWSTICK_FLIGHT_G = 1.0;
    public static final double GLOWSTICK_FLIGHT_B = 0.42;
    public static final double GLOWSTICK_FLIGHT_CONSTANT = 0.22;
    public static final double GLOWSTICK_FLIGHT_LINEAR = 0.28;
    public static final double GLOWSTICK_FLIGHT_QUADRATIC = 0.52;
    public static final double GLOWSTICK_FLIGHT_RANGE = 9.5;

    public static final String GLOWSTICK_SNAP_SFX = "chemical light crack.mp3";
    public static final double GLOWSTICK_SNAP_VOLUME = 0.48;

    public static final int MAX_ENTITY_FACES = 18_000;
    public static final double ENTITY_PROCEDURAL_SCALE = 1.18;
    public static final double ENTITY_RADIUS = 0.42;

    /** After darkness — brief pause before the Entity begins hunting. */
    public static final double ENTITY_STALK_DELAY_SECONDS = 2.8;
    /** Planar speed while the storehouse is unlit. */
    public static final double ENTITY_STALK_SPEED = 1.22;
    /** Jumpscare fires when the Entity closes within this range (~1.4 m). */
    public static final double ENTITY_CATCH_DISTANCE = 1.42;
    public static final double ENTITY_HUNT_ATMOSPHERE_PRESSURE = 1.12;
    public static final double ENTITY_NEAR_DISTANCE = 3.6;
    public static final String ENTITY_NEAR_HINT = "It's close.";

    /** Footsteps / scrape ramp up as the Entity closes in during darkness. */
    public static final String ENTITY_STALK_FOOTSTEPS_SFX = Act2Constants.CHASE_FOOTSTEPS_SFX;
    public static final double ENTITY_STALK_FOOTSTEPS_MAX_VOLUME = 0.76;
    public static final double ENTITY_STALK_AUDIO_START_DISTANCE = 8.5;
    public static final double ENTITY_STALK_AUDIO_FULL_DISTANCE = 2.4;
    /** Louder, always-on stalk steps during the fixer sprint — cuts through Intense.WAV. */
    public static final double ENTITY_PURSUIT_FOOTSTEPS_MAX_VOLUME = 0.94;
    public static final double ENTITY_PURSUIT_FOOTSTEPS_MIN_VOLUME = 0.42;
    public static final double ENTITY_PURSUIT_FOOTSTEPS_START_DISTANCE = 14.0;
    public static final double ENTITY_PURSUIT_FOOTSTEPS_FULL_DISTANCE = 4.2;
    public static final double ENTITY_PURSUIT_NAIL_VOLUME = 0.58;
    public static final String ENTITY_STALK_NAIL_SFX = Act2Constants.ENTITY_JUMPSCARE_NAIL_SFX;
    public static final double ENTITY_STALK_NAIL_VOLUME = 0.42;

    /** Face-on capture — Entity snaps in front of the player, then fade to black. */
    public static final double ENTITY_CAPTURE_FRONT_DISTANCE = 1.42;
    public static final double ENTITY_CAPTURE_MIN_FRONT_DISTANCE = 1.22;
    public static final double ENTITY_CAPTURE_HOLD_SECONDS = 2.2;
    public static final double ENTITY_CAPTURE_FADE_SECONDS = 2.0;
    public static final String ENTITY_CAPTURE_SCREAM_SFX = "jumpscare SCREAM/jumpscare SCREAM.WAV";
    public static final double ENTITY_CAPTURE_SCREAM_VOLUME = 0.72;
    public static final String GAME_OVER_MUSIC_SFX = Act2Constants.ENTITY_JUMPSCARE_STING_LAYER_SFX;
    public static final double GAME_OVER_MUSIC_VOLUME = 0.68;
    public static final String GAME_OVER_TITLE = "GAME OVER";
    public static final String ACT3_RETRY_HINT = "[ R ] Try again";
    /** @deprecated use {@link #ACT3_RETRY_HINT} */
    public static final String GAME_OVER_RETRY_HINT = ACT3_RETRY_HINT;
    public static final double ACT3_RETRY_FADE_SECONDS = Act2Constants.SCREEN_FADE_SECONDS;
    public static final double ENTITY_CAPTURE_ATMOSPHERE_PRESSURE = 1.55;
    public static final double ENTITY_CAPTURE_FLINCH_SHAKE_INTENSITY = 1.0;
    public static final double ENTITY_CAPTURE_FLINCH_SHAKE_SECONDS = 0.55;
    public static final double ENTITY_CAPTURE_VIGNETTE_PULSE = 1.0;

    public static final long ENTRY_HINT_MS = 5000;
    public static final String REVEAL_HINT = "Something is standing in the dark ahead.";

    /** Back shelf — fixer bottle pickup during the dark exploration beat. */
    public static final double FIXER_SHELF_Z = ROOM_HALF_Z - 0.65;
    public static final double FIXER_BOTTLE_X = -0.35;
    public static final double FIXER_INTERACT_DISTANCE = 2.6;
    public static final double FIXER_INTERACT_LOOK_DOT = 0.34;
    public static final String FIXER_PICKUP_HINT = "[ E ] Take the fixer bottle";
    public static final String FIXER_GOT_HINT = "Got the fixer.";
    public static final String FIXER_SECURED_HINT = "Fixer secured — get back to the entrance.";
    public static final long FIXER_GOT_HINT_MS = 4500;
    public static final String FIXER_PICKUP_SFX = Act2Constants.CHEST_UNLOCK_SFX;
    public static final double FIXER_PICKUP_VOLUME = 0.52;

    /** Entrance door — same wall you spawn against; slams shut on entry. */
    public static final double ENTRANCE_DOOR_X = 0.0;
    public static final double ENTRANCE_DOOR_Z = -ROOM_HALF_Z + 0.14;
    public static final double ENTRANCE_DOOR_INTERACT_DISTANCE = 3.2;
    public static final double ENTRANCE_DOOR_INTERACT_LOOK_DOT = 0.30;
    /** HUD switches to proximity guidance within this range. */
    public static final double ENTRANCE_DOOR_NEAR_DISTANCE = 5.0;
    public static final String ENTRANCE_DOOR_RETURN_HINT =
            "Retrace your steps to the entrance — the way you came in.";
    public static final String ENTRANCE_DOOR_NEAR_HINT =
            "The entrance is close — follow the light under the door.";
    public static final String ENTRANCE_DOOR_ESCAPE_HINT = "[ E ] Escape through the door";
    public static final String ENTRANCE_DOOR_OPEN_SFX = Act2Constants.STOREHOUSE_DOOR_OPEN_SFX;
    public static final double ENTRANCE_DOOR_OPEN_VOLUME = Act2Constants.STOREHOUSE_DOOR_OPEN_VOLUME;
    public static final double ESCAPE_FADE_SECONDS = 2.4;
    public static final String ESCAPE_END_MESSAGE =
            "You made it out of the storehouse.\n\nAct 4 — coming soon.";

    /** Entity closes faster once the fixer is taken — sprint back to the entrance. */
    public static final double ENTITY_PURSUIT_SPEED_MULTIPLIER = 1.7;

    /** Loops from fixer pickup until the player escapes through the entrance door. */
    public static final String PURSUIT_INTENSE_SFX = "Intense/Intense.WAV";
    public static final double PURSUIT_INTENSE_VOLUME = 0.74;

    /** Faint warm spill under the entrance door after the fixer is picked up. */
    public static final double EXIT_CRACK_LIGHT_R = 0.92;
    public static final double EXIT_CRACK_LIGHT_G = 0.68;
    public static final double EXIT_CRACK_LIGHT_B = 0.34;
    public static final double EXIT_CRACK_LIGHT_RANGE = 5.5;
}
