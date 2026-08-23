package com.echoesofthemind.audio;

import java.nio.file.Path;

/** SFX from {@code Assets/Act-2/Audio/}. */
public final class Act2Sfx {

    private Act2Sfx() {
    }

    public static void play(String filename) {
        play(filename, 1.0);
    }

    public static void play(String filename, double volume) {
        Path file = Path.of("Assets", "Act-2", "Audio", filename).toAbsolutePath();
        SfxPlayer.playAbsolute(file, volume);
    }

    /** Loops until the returned stopper runs. */
    public static Runnable playLooping(String filename, double volume) {
        Path file = Path.of("Assets", "Act-2", "Audio", filename).toAbsolutePath();
        return SfxPlayer.playAbsoluteLooping(file, volume);
    }

    /** Loops with live volume control for end fades. */
    public static SfxPlayer.ControllableLoop playLoopingControllable(String filename, double volume) {
        Path file = Path.of("Assets", "Act-2", "Audio", filename).toAbsolutePath();
        return SfxPlayer.playAbsoluteLoopingControllable(file, volume);
    }

    /** One-shot clip that can be cut short with the returned stopper. */
    public static Runnable playStoppable(String filename, double volume) {
        Path file = Path.of("Assets", "Act-2", "Audio", filename).toAbsolutePath();
        return SfxPlayer.playAbsoluteStoppable(file, volume);
    }

    /** Warm a one-shot clip during buildup so the scare frame can fire it instantly. */
    public static InstantSfxClip prepareInstant(String filename, double volume) {
        Path file = Path.of("Assets", "Act-2", "Audio", filename).toAbsolutePath();
        return SfxPlayer.prepareAbsoluteInstant(file, volume);
    }

    public static Path resolveAudio(String relativePath) {
        return Path.of("Assets", "Act-2", "Audio", relativePath).toAbsolutePath();
    }

    /** Preload a full jumpscare music bed — visuals sync to {@link com.echoesofthemind.Act2Constants#ENTITY_JUMPSCARE_REVEAL_SECONDS}. */
    public static SfxPlayer.TimedScareTrack prepareTimedScare(String relativePath, double volume) {
        return SfxPlayer.prepareTimedTrack(resolveAudio(relativePath), volume);
    }
}
