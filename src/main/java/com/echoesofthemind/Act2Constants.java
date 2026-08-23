package com.echoesofthemind;

/** Tuning for Act 2 — living room / hallway to the storehouse. */
public final class Act2Constants {

    private Act2Constants() {
    }

    public static final double ROOM_WIDTH = 14.0;
    public static final double ROOM_DEPTH = 10.0;
    public static final double WALL_HEIGHT = 3.0;
    public static final double WALL_THICKNESS = 0.2;

    public static final double ROOM_HALF_X = ROOM_WIDTH / 2.0;
    public static final double ROOM_HALF_Z = ROOM_DEPTH / 2.0;

    /** Spawn just inside the bedroom door, facing into the living room (+Z). */
    public static final double SPAWN_X = 0.0;
    public static final double SPAWN_Z = -3.35;
    public static final double SPAWN_YAW = 180.0;

    /** Colder, bluer ambient than the bedroom. */
    public static final double AMBIENT_LEVEL = 0.009;
    public static final double AMBIENT_R = 0.008;
    public static final double AMBIENT_G = 0.009;
    public static final double AMBIENT_B = 0.014;

    /**
     * When {@code true}, ceiling fill + bright ambient for layout tuning.
     * {@code false} = torch, lamp pools, vignette, and grain (Act 2 horror baseline).
     */
    public static final boolean PLACEMENT_DEBUG_LIGHT = false;
    public static final double DEBUG_AMBIENT = 0.48;
    public static final double DEBUG_CEILING_LIGHT_RANGE = 16.0;

    public static final double LAMP_WARM_R = 0.55;
    public static final double LAMP_WARM_G = 0.42;
    public static final double LAMP_WARM_B = 0.24;
    /** Tight pool on the lamp table only — must not reach TV / chest across the room. */
    public static final double LAMP_CONSTANT = 0.05;
    public static final double LAMP_LINEAR = 0.65;
    public static final double LAMP_QUADRATIC = 1.35;
    public static final double LAMP_RANGE = 1.6;

    /**
     * Lamp point lights live in the scene but stay off until the lamp-pop scare.
     * Keeps TV / chest from looking self-lit during normal exploration.
     */
    public static final boolean LAMP_POINT_LIGHTS_ENABLED = false;

    /** Stronger torch than Act 1 — larger living room, no chandelier. */
    public static final double FLASHLIGHT_R = 0.90;
    public static final double FLASHLIGHT_G = 0.80;
    public static final double FLASHLIGHT_B = 0.58;
    public static final double FLASHLIGHT_CONSTANT = 0.20;
    public static final double FLASHLIGHT_LINEAR = 0.22;
    public static final double FLASHLIGHT_QUADRATIC = 0.78;
    public static final double FLASHLIGHT_MAX_RANGE = 8.5;

    public static final double ACT2_WIND_VOLUME = 0.18;
    /** Faint room tone layered under the cold wind loop. */
    public static final double ACT2_ROOM_HUM_VOLUME = 0.07;
    public static final String ACT2_ROOM_HUM_SFX = "low room hum.wav";

    /** Textured OBJ albedo — lower than Act 1 so props don't glow in near-black ambient. */
    public static final double TEXTURE_DIFFUSE_LEVEL = 0.38;

    /** Desk photo — [E] story, then slow distortion on close. */
    public static final double PHOTO_INTERACT_DISTANCE = 2.8;
    public static final double PHOTO_INTERACT_LOOK_DOT = 0.42;
    public static final double PHOTO_DISTORT_SECONDS = 3.2;
    public static final double PHOTO_SLOWMO_SCALE = 0.18;
    public static final double PHOTO_DISTORT_SFX_VOLUME = 0.85;
    public static final String PHOTO_DISTORT_SFX = "ghost-whisper-breeze-whoosh.mp3";

    public static final String FAMILY_PHOTO_STORY =
            "The frame was always on the desk.\n\n"
                    + "Father said we had to smile — even when we didn't want to.\n\n"
                    + "I can't remember which face came last.\n\n"
                    + "(Press E to close)";

    /**
     * Radio — one SFX per visit, unlocked as other beats complete (not one long sequence).
     * Clip 0: after photo. Clip 1: after TV. Clip 2: after clock scare.
     */
    public static final double RADIO_INTERACT_DISTANCE = 2.6;
    public static final double RADIO_INTERACT_LOOK_DOT = 0.38;
    public static final double RADIO_LOOP_CLIP_SECONDS = 6.0;
    public static final double RADIO_ONE_SHOT_CLIP_SECONDS = 5.5;
    public static final double RADIO_PLAYING_AMBIENT_DUCK = 0.04;
    public static final double RADIO_CLIP_1_VOLUME = 0.72;
    public static final double RADIO_CLIP_2_VOLUME = 0.58;
    public static final double RADIO_CREEPY_VOLUME = 0.64;
    public static final String RADIO_CLIP_1_SFX = "reverse-voice-1.wav";
    public static final String RADIO_CLIP_2_SFX = "reverse-voice-2.wav";
    public static final String RADIO_CREEPY_SFX = "radio-creepy-sound.wav";
    public static final int RADIO_CLIP_COUNT = 3;

    /** CRT TV — [E] after first radio visit; static burst + screen flicker. */
    public static final double TV_INTERACT_DISTANCE = 3.2;
    public static final double TV_INTERACT_LOOK_DOT = 0.32;
    public static final double TV_STATIC_SECONDS = 5.5;
    public static final double TV_STATIC_VOLUME = 0.68;
    public static final double TV_STATIC_LIGHT_RANGE = 2.4;
    public static final String TV_STATIC_SFX = "TV static white noise burst.mp3";
    public static final String TV_POWER_ON_SFX = "old-tc-turn-on.mp3";
    public static final double TV_POWER_ON_VOLUME = 0.55;

    /** Grandfather clock — [E] after TV; hands spin backward, stop on 3:15, iron clang. */
    public static final double CLOCK_INTERACT_DISTANCE = 3.4;
    public static final double CLOCK_INTERACT_LOOK_DOT = 0.34;
    public static final double CLOCK_SPIN_SECONDS = 4.5;
    public static final double CLOCK_SLOWMO_SCALE = 0.28;
    /** Rest pose after the scare — clock faces the wall again (3:15 is in the note/SFX, not mesh rotation). */
    public static final double CLOCK_REST_Y_ANGLE = 0.0;
    public static final double CLOCK_TICK_VOLUME = 0.62;
    public static final double CLOCK_GEAR_VOLUME = 0.48;
    public static final double CLOCK_CLANG_VOLUME = 0.82;
    public static final String CLOCK_TICK_SFX = "fast ticking clock.wav";
    public static final String CLOCK_GEAR_SFX = "clock gear grind wind.mp3";
    public static final String CLOCK_CLANG_SFX = "metal clang strike bell.mp3";
    public static final String CLOCK_DONE_NOTE =
            "The hands freeze at 3:15.\n\n"
                    + "The same time from the photograph.\n\n"
                    + "(Press E to close)";

    /** Table lamps — [E] after all radio clips; flicker, buzz, glass pop, light dies. */
    public static final double LAMP_INTERACT_DISTANCE = 2.4;
    public static final double LAMP_INTERACT_LOOK_DOT = 0.40;
    public static final double LAMP_FLICKER_SECONDS = 2.4;
    public static final double LAMP_FLICKER_BASE_HZ = 4.5;
    public static final double LAMP_FLICKER_RAMP_HZ = 10.0;
    /** Strobe threshold — lower = more time lit; drops as pop nears for erratic bursts. */
    public static final double LAMP_FLICKER_DUTY = 0.08;
    /** Brighter pool only while the pop scare is running — normal lamps stay off otherwise. */
    public static final double LAMP_SCARE_BRIGHTNESS = 2.35;
    public static final double LAMP_SCARE_CONSTANT = 0.22;
    public static final double LAMP_SCARE_LINEAR = 0.42;
    public static final double LAMP_SCARE_QUADRATIC = 0.72;
    public static final double LAMP_SCARE_RANGE = 2.5;
    public static final double LAMP_POP_VOLUME = 0.78;
    public static final double LAMP_BUZZ_VOLUME = 0.52;
    public static final String LAMP_POP_SFX = "Light Bulb Pop Burst glass.wav";
    public static final String LAMP_BUZZ_SFX = "electrical buzz flicker.mp3";

    /** Storehouse chest — 3-digit padlock after both lamps pop; code callbacks photo + clock. */
    public static final double CHEST_INTERACT_DISTANCE = 2.9;
    public static final double CHEST_INTERACT_LOOK_DOT = 0.36;
    public static final int CHEST_COMBINATION = 315;
    public static final double CHEST_UNLOCK_VOLUME = 0.72;
    public static final double CHEST_OPEN_VOLUME = 0.65;
    public static final double CHEST_WRONG_VOLUME = 0.58;
    public static final String CHEST_UNLOCK_SFX = "padlock unlock.wav";
    public static final String CHEST_OPEN_SFX = "wooden chest open creak.mp3";
    public static final String CHEST_WRONG_SFX = "door shake.mp3";
    public static final String CHEST_LOCK_TITLE = "Padlock Dial";
    public static final String CHEST_LOCK_HINT =
            "Three digits — the same time the house keeps repeating.\n0–9 to dial · Esc to cancel";
    public static final String CHEST_LOCKED_NOTE =
            "A heavy padlock on rusted hasps.\n\n"
                    + "It won't turn yet. Something in this room still isn't finished.\n\n"
                    + "(Press E to close)";
    public static final String CHEST_REWARD_NOTE =
            "The hasps snap open.\n\n"
                    + "Inside: a cold iron key tagged STOREHOUSE.\n\n"
                    + "The door at the far end of the house waits for this.\n\n"
                    + "(Press E to close)";

    /** Post-chest chase — footsteps, rumble, whisper (breathing moved to post-entity jumpscare). */
    public static final double CHASE_FOOTSTEPS_SECONDS = 3.4;
    public static final double CHASE_FOOTSTEPS_PULSE = 0.62;
    public static final double CHASE_INTENSE_PULSE = 0.88;
    public static final double CHASE_BREATHING_SECONDS = 2.8;
    public static final double CHASE_INTENSE_SECONDS = 5.0;
    public static final double CHASE_WHISPER_SECONDS = 2.6;
    public static final double CHASE_BREATHING_SLOWMO = 0.62;
    public static final double CHASE_INTENSE_SLOWMO = 0.48;
    public static final double CHASE_FOOTSTEPS_VOLUME = 0.82;
    public static final double CHASE_BREATHING_VOLUME = 0.74;
    public static final double CHASE_WHISPER_VOLUME = 0.88;
    public static final double CHASE_RUMBLE_VOLUME = 0.58;
    public static final double CHASE_DOOR_HIT_VOLUME = 0.72;
    public static final double CHASE_DOOR_RATTLE_VOLUME = 0.65;
    public static final String CHASE_FOOTSTEPS_SFX = "running footsteps.mp3";
    public static final String CHASE_BREATHING_SFX = "Heavy Breathing.mp3";
    public static final String PAPER_NOTE_UNFOLD_SFX = "paper note unfold.mp3";
    public static final double PAPER_NOTE_UNFOLD_VOLUME = 0.52;
    public static final String CHASE_WHISPER_SFX = "ghost-you-better-run.mp3";
    public static final String CHASE_DOOR_HIT_SFX = "Heavy hit door from inside.wav";
    public static final String CHASE_DOOR_RATTLE_SFX = "door shake.mp3";
    public static final String CHASE_RUMBLE_SFX = "cinematic-deep-bass-rumble.mp3";

    /** Storehouse exit — wooden door on the far (+Z) wall. */
    public static final double STOREHOUSE_DOOR_INTERACT_DISTANCE = 3.2;
    public static final double STOREHOUSE_DOOR_INTERACT_LOOK_DOT = 0.34;
    public static final double STOREHOUSE_DOOR_OPEN_VOLUME = 0.7;
    public static final String STOREHOUSE_DOOR_OPEN_SFX = "wood door open.mp3";
    /** Cinematic Act 2 curtain — fade to black before the storehouse loads. */
    public static final double ACT3_EXIT_FADE_SECONDS = 2.0;

    /**
     * Entity pass jumpscare — once, after the third radio clip (post-clock creepy loop) ends.
     * Buildup → face-on reveal directly ahead → recedes into the dark.
     */
    public static final double ENTITY_JUMPSCARE_REVEAL_SECONDS = 4.54;
    /** Matches {@link #ENTITY_JUMPSCARE_REVEAL_SECONDS} — entity appears when the scream hits. */
    public static final double ENTITY_JUMPSCARE_BUILDUP_SECONDS = ENTITY_JUMPSCARE_REVEAL_SECONDS;
    /** Frozen reveal — entity pops directly in front of the player, face-on. */
    public static final double ENTITY_JUMPSCARE_HOLD_SECONDS = 1.15;
    /** Recedes into the dark ahead of the player after the hold. */
    public static final double ENTITY_JUMPSCARE_FLEE_SECONDS = 0.42;
    /** Fixed close distance — always in your face, not anchored to far props like the door. */
    public static final double ENTITY_JUMPSCARE_FRONT_DISTANCE = 1.48;
    public static final double ENTITY_JUMPSCARE_MIN_FRONT_DISTANCE = 1.25;
    /** Extra depth the entity retreats during flee, capped by room bounds. */
    public static final double ENTITY_JUMPSCARE_FLEE_DEPTH = 2.8;
    /** Tune if Entity.obj exports facing the wrong way (+180 common for Blender). */
    public static final double ENTITY_JUMPSCARE_MESH_YAW_OFFSET = 180.0;
    public static final double ENTITY_JUMPSCARE_HOLD_SLOWMO = 0.28;
    public static final double ENTITY_JUMPSCARE_FLEE_SLOWMO = 0.50;
    public static final double ENTITY_JUMPSCARE_AFTERMATH_SECONDS = 1.4;
    public static final double ENTITY_JUMPSCARE_BUILDUP_SLOWMO = 0.68;
    public static final double ENTITY_JUMPSCARE_PASS_HEIGHT = 0.0;
    public static final double ENTITY_JUMPSCARE_BUILDUP_VOLUME = 0.52;
    /** Full suspense → silence → scream track (single WAV, music-driven sync). */
    public static final String ENTITY_JUMPSCARE_SEQUENCE_SFX =
            "suspense+jumpscare momentum/suspense+jumpscare momentum.WAV";
    public static final double ENTITY_JUMPSCARE_SEQUENCE_VOLUME = 1.0;
    public static final double ENTITY_JUMPSCARE_SEQUENCE_SECONDS = 6.99;
    public static final double ENTITY_JUMPSCARE_BREATHING_SECONDS = 14.0;
    /** Volume ramps to zero over the final stretch of post-jumpscare breathing. */
    public static final double ENTITY_JUMPSCARE_BREATHING_FADE_SECONDS = 3.0;
    public static final double ENTITY_JUMPSCARE_AMBIENT_DUCK = 0.025;
    public static final double ENTITY_JUMPSCARE_AMBIENT_FADE_SECONDS = 2.4;
    public static final double ENTITY_JUMPSCARE_STING_VOLUME = 1.0;
    public static final double ENTITY_JUMPSCARE_STING_BASS_VOLUME = 0.82;
    public static final double ENTITY_JUMPSCARE_STING_BASS_SECONDS = 1.15;
    public static final double ENTITY_JUMPSCARE_STING_LAYER_VOLUME = 0.48;
    public static final double ENTITY_JUMPSCARE_NAIL_VOLUME = 0.55;
    public static final double ENTITY_JUMPSCARE_RADIO_BURST_VOLUME = 0.48;
    public static final double ENTITY_JUMPSCARE_BUILDUP_WIND_VOLUME = 0.025;
    public static final double ENTITY_JUMPSCARE_ATMOSPHERE_PRESSURE = 1.42;
    public static final double ENTITY_JUMPSCARE_PASS_VIGNETTE_PULSE = 1.0;
    public static final double ENTITY_JUMPSCARE_FLINCH_SHAKE_SECONDS = 0.42;
    public static final double ENTITY_JUMPSCARE_FLINCH_SHAKE_INTENSITY = 1.0;
    public static final double ENTITY_JUMPSCARE_FLINCH_DECAY_RATE = 1.85;
    public static final double ENTITY_JUMPSCARE_TORCH_FLASH_MULTIPLIER = 2.35;
    /** Torch boosted while the entity is on-screen. */
    public static final double ENTITY_JUMPSCARE_PASS_TORCH_MULTIPLIER = 1.22;
    public static final double ENTITY_JUMPSCARE_LIGHT_RAMP_START = 0.55;
    public static final double ENTITY_JUMPSCARE_LIGHT_RAMP_PEAK = 1.28;
    public static final double ENTITY_JUMPSCARE_PASS_LIGHT_RANGE = 6.2;
    public static final double ENTITY_JUMPSCARE_PASS_LIGHT_CONSTANT = 0.16;
    public static final double ENTITY_JUMPSCARE_PASS_LIGHT_LINEAR = 0.28;
    public static final double ENTITY_JUMPSCARE_PASS_LIGHT_QUADRATIC = 0.62;
    public static final double ENTITY_JUMPSCARE_PASS_LIGHT_R = 0.88;
    public static final double ENTITY_JUMPSCARE_PASS_LIGHT_G = 0.78;
    public static final double ENTITY_JUMPSCARE_PASS_LIGHT_B = 0.68;
    public static final double ENTITY_JUMPSCARE_PASS_RIM_RANGE = 5.5;
    public static final double ENTITY_JUMPSCARE_PASS_RIM_CONSTANT = 0.14;
    public static final double ENTITY_JUMPSCARE_PASS_RIM_LINEAR = 0.18;
    public static final double ENTITY_JUMPSCARE_PASS_RIM_QUADRATIC = 0.38;
    public static final double ENTITY_JUMPSCARE_PASS_LIGHT_HEIGHT = 1.55;
    public static final double ENTITY_JUMPSCARE_PASS_FILL_HEIGHT = 1.05;
    /** Lights sit between the player and entity so the front of the mesh is lit, not back-lit. */
    public static final double ENTITY_JUMPSCARE_PASS_FRONT_KEY_OFFSET = 0.85;
    public static final double ENTITY_JUMPSCARE_PASS_FRONT_FILL_OFFSET = 1.25;
    public static final double ENTITY_JUMPSCARE_PROCEDURAL_SCALE = 1.18;
    public static final String ENTITY_JUMPSCARE_BUILDUP_SFX = "scary-jumpscare-buildup.wav";
    public static final String ENTITY_JUMPSCARE_STING_SFX = "Jumpscare sound effect.mp3";
    public static final String ENTITY_JUMPSCARE_STING_LAYER_SFX = "old-school-horror-sting-the-shining-inspired.wav";
    public static final String ENTITY_JUMPSCARE_NAIL_SFX = "nail scratch.mp3";
    public static final int MAX_ENTITY_PASS_FACES = 18_000;

    public static final long ENTRY_HINT_MS = 6000;

    public static final double SCREEN_FADE_SECONDS = 1.35;

    /** Bedroom door behind Act 2 spawn — swings shut on entry from Act 1. */
    public static final double ACT2_BEDROOM_DOOR_OPEN_ANGLE = 86.0;
    public static final double ACT2_BEDROOM_DOOR_SLAM_SECONDS = 0.62;

    /** Heavy photo mesh — strict cap to protect FPS. */
    public static final int MAX_PHOTO_OBJ_FACES = 8_000;
    public static final int MAX_PHOTO_INDIANS_FACES = 65_000;
    public static final int MAX_COFFEE_TABLE_FACES = 22_000;
    public static final int MAX_CHEST_FACES = 45_000;
}
