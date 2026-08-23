package com.echoesofthemind.audio;

import java.nio.file.Files;
import java.nio.file.Path;

/** SFX for Act 4 — darkroom and projector beats. */
public final class Act4Sfx {

    private static final Path ACT1_AUDIO = Path.of("Assets", "Act-1", "Audio");
    private static final Path ACT4 = Path.of("Assets", "Act-4");

    private Act4Sfx() {
    }

    public static void playAct1(String filename, double volume) {
        SfxPlayer.playAbsolute(ACT1_AUDIO.resolve(filename).toAbsolutePath(), volume);
    }

    public static Runnable playAct1Stoppable(String filename, double volume) {
        return SfxPlayer.playAbsoluteStoppable(ACT1_AUDIO.resolve(filename).toAbsolutePath(), volume);
    }

    public static Runnable playAct1Loop(String filename, double volume) {
        return SfxPlayer.playAbsoluteLooping(ACT1_AUDIO.resolve(filename).toAbsolutePath(), volume);
    }

    public static void playAct4(String relativePath, double volume) {
        SfxPlayer.playAbsolute(ACT4.resolve(relativePath).toAbsolutePath(), volume);
    }

    /** Stretches an Act-4 clip so it lasts the full distortion beat. */
    public static Runnable playAct4Stretched(String relativePath, double durationSeconds, double volume) {
        Path file = ACT4.resolve(relativePath).toAbsolutePath();
        if (!Files.isRegularFile(file)) {
            System.err.println("Act 4 sfx missing: " + file);
            return () -> { };
        }
        return SfxPlayer.playAbsoluteSlowMoForDuration(file, durationSeconds, volume);
    }

    public static void playAct2Audio(String filename, double volume) {
        SfxPlayer.playAbsolute(Path.of("Assets", "Act-2", "Audio", filename).toAbsolutePath(), volume);
    }

    /** Loops the Act-4 file when present; otherwise uses the fallback path under Assets. */
    public static Runnable playAct4LoopOrFallback(
            String act4Relative,
            double volume,
            String assetsFallbackRelative,
            double fallbackVolume) {
        Path primary = ACT4.resolve(act4Relative).toAbsolutePath();
        if (Files.isRegularFile(primary)) {
            return SfxPlayer.playAbsoluteLooping(primary, volume);
        }
        Path fallback = Path.of("Assets").resolve(assetsFallbackRelative).normalize().toAbsolutePath();
        if (Files.isRegularFile(fallback)) {
            return SfxPlayer.playAbsoluteLooping(fallback, fallbackVolume);
        }
        System.err.println("Act 4 projector loop missing: " + primary);
        return () -> { };
    }
}
