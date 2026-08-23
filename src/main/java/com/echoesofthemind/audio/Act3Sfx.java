package com.echoesofthemind.audio;

import java.nio.file.Path;

/** SFX for Act 3 — Act-2 clips plus Act-1 one-shots where noted. */
public final class Act3Sfx {

    private Act3Sfx() {
    }

    public static void playAct2(String filename, double volume) {
        Path file = Path.of("Assets", "Act-2", "Audio", filename).toAbsolutePath();
        SfxPlayer.playAbsolute(file, volume);
    }

    public static void playAct2WhenReady(String filename, double volume, Runnable onStart) {
        Path file = Path.of("Assets", "Act-2", "Audio", filename).toAbsolutePath();
        SfxPlayer.playAbsoluteWhenReady(file, volume, onStart);
    }

    public static void playAct1(String filename, double volume) {
        Path file = Path.of("Assets", "Act-1", "Audio", filename).toAbsolutePath();
        SfxPlayer.playAbsolute(file, volume);
    }

    public static void playAct3(String filename, double volume) {
        Path file = Path.of("Assets", "Act-3", "audio", filename).toAbsolutePath();
        SfxPlayer.playAbsolute(file, volume);
    }

    /** Preload for zero-lag jumpscare — call before the scare beat. */
    public static InstantSfxClip prepareAct3Instant(String filename, double volume) {
        Path file = Path.of("Assets", "Act-3", "audio", filename).toAbsolutePath();
        return SfxPlayer.prepareAbsoluteInstant(file, volume);
    }

    /** One-shot clip that can be cut when the torch dies. */
    public static Runnable playAct1Stoppable(String filename, double volume) {
        Path file = Path.of("Assets", "Act-1", "Audio", filename).toAbsolutePath();
        return SfxPlayer.playAbsoluteStoppable(file, volume);
    }

    public static SfxPlayer.ControllableLoop playAct2Looping(String filename, double volume) {
        Path file = Path.of("Assets", "Act-2", "Audio", filename).toAbsolutePath();
        return SfxPlayer.playAbsoluteLoopingControllable(file, volume);
    }

    public static SfxPlayer.ControllableLoop playAct3Looping(String filename, double volume) {
        Path file = Path.of("Assets", "Act-3", "audio", filename).toAbsolutePath();
        return SfxPlayer.playAbsoluteLoopingControllable(file, volume);
    }
}
