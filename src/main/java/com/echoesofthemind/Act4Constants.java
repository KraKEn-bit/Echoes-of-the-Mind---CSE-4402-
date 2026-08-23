package com.echoesofthemind;

/** Tuning for Act 4 — darkroom return after the storehouse escape. */
public final class Act4Constants {

    private Act4Constants() {
    }

    /** Same footprint as Act 1 bedroom — converted into a makeshift darkroom. */
    public static final double ROOM_SIZE = 12.0;
    public static final double ROOM_HALF = ROOM_SIZE / 2.0;
    public static final double WALL_HEIGHT = 3.2;
    public static final double WALL_THICKNESS = 0.2;

    /** Just inside the bedroom door — burst in from the cold with the fixer. */
    public static final double SPAWN_X = 0.6;
    public static final double SPAWN_Z = 4.35;
    public static final double SPAWN_YAW = 180.0;

    public static final double DESK_X = 0.0;
    public static final double DESK_Z = -3.0;
    /** Enlarged desk so the print can sit behind the develop flasks. */
    public static final double DESK_TARGET_SIZE = 1.40;
    /** Flasks shifted toward the player; photo sits further back on the desk. */
    public static final double DESK_FLASK_Z_OFFSET = 0.14;
    public static final double DESK_PHOTO_X_OFFSET = 0.04;
    public static final double DESK_PHOTO_Z_OFFSET = -0.34;
    public static final double DESK_REEL_X_OFFSET = -0.50;
    public static final double DESK_REEL_Z_OFFSET = 0.10;

    /** Barely-there red ambient — safelight does the work. */
    public static final double DARKROOM_AMBIENT_R = 0.016;
    public static final double DARKROOM_AMBIENT_G = 0.003;
    public static final double DARKROOM_AMBIENT_B = 0.003;

    public static final double SAFELIGHT_R = 0.92;
    public static final double SAFELIGHT_G = 0.20;
    public static final double SAFELIGHT_B = 0.16;
    public static final double SAFELIGHT_CONSTANT = 0.18;
    public static final double SAFELIGHT_LINEAR = 0.22;
    public static final double SAFELIGHT_QUADRATIC = 0.48;
    public static final double SAFELIGHT_RANGE = 5.5;

    public static final double TRAY_GLOW_R = 0.55;
    public static final double TRAY_GLOW_G = 0.72;
    public static final double TRAY_GLOW_B = 0.88;

    public static final double ACT3_TO_ACT4_FADE_SECONDS = 2.6;
    public static final double ARRIVAL_LOCK_SECONDS = 2.4;
    public static final long ARRIVAL_HINT_MS = 6500;
    public static final String ARRIVAL_HINT =
            "The reel is still wet. Pour the fixer into the flask — now.";

    public static final double DEVELOP_FLASK_INTERACT_DISTANCE = 2.4;
    public static final double DEVELOP_FLASK_INTERACT_LOOK_DOT = 0.34;
    public static final String DEVELOP_FLASK_OBJ = "CHEMICAL_Flusks.obj";
    public static final double DEVELOP_FLASK_TARGET_SIZE = 0.24;
    public static final String POUR_FIXER_HINT = "[ E ] Pour the fixer into the flask";
    public static final String POUR_FIXER_GOT_HINT = "It's holding…";
    public static final long POUR_FIXER_GOT_HINT_MS = 4500;
    public static final double POUR_FIXER_SECONDS = 2.2;
    public static final String POUR_FIXER_SFX = "door-unlock.wav";
    public static final double POUR_FIXER_SFX_VOLUME = 0.38;

    public static final String STAGE1_COMPLETE_MESSAGE =
            "The fixer took.\n\nThe images are coming back.\n\n(Press E to close)";
    public static final String STAGE2_COMPLETE_MESSAGE =
            "The print is on the desk.\n\nLook at it.\n\n(Press E to close)";

    public static final String ACT4_FINALE_TITLE = "Echoes of the Mind";
    public static final String ACT4_FINALE_LINE_1 = "You developed the truth.";
    public static final String ACT4_FINALE_LINE_2 = "It was never in the tray.";
    public static final String ACT4_FINALE_LINE_3 = "It doesn't stay in the photograph.";
    public static final String ACT4_FINALE_LINE_4 = "It doesn't stay in the dark.";
    public static final String ACT4_FINALE_THREAT = "Wherever you go — it will find you.";
    public static final String ACT4_FINALE_END = "— The End —";
    public static final String ACT4_FINALE_RETRY_HINT = "[ R ] Play again — from the beginning";
    public static final double ACT4_FINALE_RETRY_DELAY_SECONDS = 1.6;
    public static final double ACT4_RETRY_FADE_SECONDS = Act2Constants.SCREEN_FADE_SECONDS;
    /** Screen fades before the slow text crawl begins. */
    public static final double ACT4_FINALE_FADE_TO_BLACK_SECONDS = 2.2;
    public static final double ACT4_FINALE_FADE_FROM_BLACK_SECONDS = 3.2;
    public static final double ACT4_FINALE_INITIAL_PAUSE_SECONDS = 1.0;
    public static final double ACT4_FINALE_LINE_FADE_SECONDS = 2.8;
    public static final double ACT4_FINALE_LINE_GAP_SECONDS = 1.5;

    public static final double DESK_PHOTO_INTERACT_DISTANCE = 2.6;
    public static final double DESK_PHOTO_INTERACT_LOOK_DOT = 0.38;
    public static final String EXAMINE_PHOTO_HINT = "[ E ] Look at the photograph";
    /** Whisper + photo distortion beat — stretched to fill this window. */
    public static final double PHOTO_DISTORT_SECONDS = 8.0;
    public static final double ACT4_REVERSE_WHISPER_VOLUME = 0.88;
    /** Safelight dies; hold in total silence before the entity hits. */
    public static final double BLACKOUT_FLICKER_SECONDS = 2.6;
    public static final double BLACKOUT_SILENCE_SECONDS = 2.8;
    public static final String BLACKOUT_FLICKER_SFX = "failing-lightbulb.wav";
    public static final double BLACKOUT_FLICKER_SFX_VOLUME = 0.62;
    public static final double ACT4_JUMPSCARE_HOLD_SECONDS = Act3Constants.ENTITY_CAPTURE_HOLD_SECONDS;
    public static final double ACT4_JUMPSCARE_REVEAL_FADE_SECONDS = 0.14;
    /** Auto-aim at the desk so the entity fills the screen regardless of mouse look. */
    public static final double ACT4_JUMPSCARE_LOOK_Y = 1.58;
    public static final double ACT4_JUMPSCARE_ENTITY_DISTANCE = 1.36;
    public static final double ACT4_FINALE_STING_VOLUME = 0.72;
    public static final String ACT4_FINALE_STING =
            Act2Constants.ENTITY_JUMPSCARE_STING_LAYER_SFX;
    public static final long ACT4_FINALE_HINT_MS = 5500;
    public static final String PHOTO_DISTORT_HINT = "That's not your face.";

    public static final double REEL_INTERACT_DISTANCE = 2.5;
    public static final double REEL_INTERACT_LOOK_DOT = 0.36;
    public static final String WATCH_REEL_HINT = "[ E ] Watch the reel";
    /** Projector spins up before the first frame fades in. */
    public static final double REEL_PROJECTOR_WARMUP_SECONDS = 2.9;
    /** Reel-change fade — slow appear, synced to screen-change SFX. */
    public static final double REEL_TRANSITION_SECONDS = 2.1;
    public static final double REEL_FRAME_1_SECONDS = 9.0;
    public static final double REEL_FRAME_2_SECONDS = 9.5;
    public static final double REEL_FRAME_3_SECONDS = 9.0;
    public static final double REEL_FRAME_4_SECONDS = 10.5;
    public static final String REEL_FRAME_1_IMAGE = "Assets/Act-2/textures/wall_photo.jpg";
    public static final String REEL_FRAME_2_IMAGE = "Assets/Act-2/creepy faimily photo.jpg";
    public static final String REEL_FRAME_3_IMAGE = "Assets/Act-4/door.png";
    public static final String REEL_FRAME_4_IMAGE = "Assets/Act-4/Entity.png";
    public static final String REEL_FRAME_1_CAPTION =
            "That summer — before anyone stopped coming home.\n"
                    + "Father made you stand in a row and smile like nothing was wrong.\n"
                    + "You kept this frame on the desk so you wouldn't have to say who was missing.\n"
                    + "The reel was always going to start here.";
    public static final String REEL_FRAME_2_CAPTION =
            "Three fifteen wasn't a time on a clock.\n"
                    + "It was the minute the back door opened and never shut right again.\n"
                    + "The radio wasn't warning you — it was replaying the night you ran.\n"
                    + "Look closer. One of those smiles isn't yours anymore.";
    public static final String REEL_FRAME_3_CAPTION =
            "You told yourself the storehouse was only for fixer.\n"
                    + "But your body knew that door before your hand touched it.\n"
                    + "You'd already been inside — in the dark, without a bottle, without a way out.\n"
                    + "The film remembered. You just hadn't developed it yet.";
    public static final String REEL_FRAME_4_CAPTION =
            "This is what followed you back.\n"
                    + "Not from the storehouse — from the reel itself.\n"
                    + "Every time you saved the images, you saved it too.\n"
                    + "You didn't find this tape under the floorboards.\n"
                    + "You hid it there… so you could forget you shot it.";
    public static final String REEL_PROJECTOR_ON = "projector on.wav";
    public static final double REEL_PROJECTOR_ON_VOLUME = 0.72;
    /** Seamless projector motor loop — plays from pour through reel watch. */
    public static final String REEL_PROJECTOR_LOOP = "projector rolling.wav";
    public static final double REEL_PROJECTOR_LOOP_VOLUME = 0.38;
    public static final String REEL_PROJECTOR_LOOP_FALLBACK = "Act-3/audio/industrial room tone.wav";
    public static final double REEL_PROJECTOR_LOOP_FALLBACK_VOLUME = 0.20;
    public static final String REEL_SCREEN_CHANGE =
            "projector screen changing/projector screen changing.WAV";
    public static final double REEL_SCREEN_CHANGE_VOLUME = 0.78;
    public static final double REEL_PROJECTOR_LIGHT_RANGE = 6.5;

    /** Looping Act 4 underscore — darkroom dread under projector SFX. */
    public static final String ACT4_BGM = "bgm horror/bgm horror.WAV";
    public static final double ACT4_BGM_VOLUME = 0.55;
    /** Stored for Stage 3 photo twist. */
    public static final String ACT4_REVERSE_WHISPER = "reverse whisper.mp3";

    public static final String ACT3_RETRY_HINT = Act3Constants.ACT3_RETRY_HINT;
}
