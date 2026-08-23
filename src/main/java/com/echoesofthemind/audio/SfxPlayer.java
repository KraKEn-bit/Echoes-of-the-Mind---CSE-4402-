package com.echoesofthemind.audio;

import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.util.Duration;
import javafx.animation.PauseTransition;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/** One-shot sound effects loaded from {@code Assets/Act-1/Audio/}. */
public final class SfxPlayer {

    /** Keeps players alive until playback finishes (prevents GC cutting sounds short). */
    private static final Set<MediaPlayer> ACTIVE = new HashSet<>();

    private static long doorLockedLastPlayedMs;

    private SfxPlayer() {
    }

    /**
     * Short door-rattle — the source wav is ~30s; we only play the first moment.
     */
    public static void playDoorLockedLimited(double playSeconds, long cooldownMs) {
        long now = System.currentTimeMillis();
        if (now - doorLockedLastPlayedMs < cooldownMs) {
            return;
        }
        doorLockedLastPlayedMs = now;

        Runnable stop = playStoppable("door-locked.wav");
        PauseTransition cut = new PauseTransition(Duration.seconds(playSeconds));
        cut.setOnFinished(e -> stop.run());
        cut.play();
    }

    public static void play(String filename) {
        play(filename, 1.0);
    }

    public static void play(String filename, double volume) {
        startPlayer(Path.of("Assets", "Act-1", "Audio", filename), true, volume, 1);
    }

    public static void playPaperNoteUnfold(double volume) {
        playAbsolute(
                Path.of("Assets", "Act-2", "Audio", "paper note unfold.mp3").toAbsolutePath(),
                volume);
    }

    public static void playAbsolute(Path file, double volume) {
        startPlayer(file, true, volume, 1);
    }

    /** Plays once; {@code onStart} runs when the player is ready and playback begins. */
    public static void playAbsoluteWhenReady(Path file, double volume, Runnable onStart) {
        try {
            if (!Files.isRegularFile(file)) {
                System.err.println("Sfx missing: " + file);
                if (onStart != null) {
                    onStart.run();
                }
                return;
            }
            Media media = new Media(toMediaUri(file));
            MediaPlayer player = new MediaPlayer(media);
            ACTIVE.add(player);
            player.setVolume(Math.max(0.0, Math.min(volume, 1.0)));
            player.setCycleCount(1);

            AtomicBoolean released = new AtomicBoolean(false);
            Runnable release = () -> {
                if (released.compareAndSet(false, true)) {
                    ACTIVE.remove(player);
                    player.dispose();
                }
            };
            Runnable start = () -> {
                player.play();
                if (onStart != null) {
                    onStart.run();
                }
            };
            player.setOnReady(start);
            if (player.getStatus() == MediaPlayer.Status.READY) {
                start.run();
            }
            player.setOnEndOfMedia(release);
            player.setOnError(() -> {
                System.err.println("Sfx error " + file.getFileName() + ": " + player.getError());
                release.run();
            });
        } catch (Exception ex) {
            System.err.println("Could not play sfx " + file + ": " + ex.getMessage());
            if (onStart != null) {
                onStart.run();
            }
        }
    }

    /**
     * Plays a clip once, slowed or sped so it lasts exactly {@code durationSeconds}.
     */
    public static Runnable playSlowMoForDuration(String filename, double durationSeconds) {
        return playSlowMoForDuration(filename, durationSeconds, 1.0);
    }

    public static Runnable playSlowMoForDuration(String filename, double durationSeconds, double volume) {
        return playLoopedForDuration(filename, 1, durationSeconds, volume);
    }

    /** Stretches an absolute-path clip to last exactly {@code durationSeconds}. */
    public static Runnable playAbsoluteSlowMoForDuration(Path file, double durationSeconds, double volume) {
        return playAbsoluteLoopedForDuration(file, 1, durationSeconds, volume);
    }

    /**
     * Plays a clip {@code loops} times stretched to fill {@code durationSeconds}.
     * Returns a stopper to cut short if the animation ends early.
     */
    public static Runnable playLoopedForDuration(String filename, int loops, double durationSeconds) {
        return playLoopedForDuration(filename, loops, durationSeconds, 1.0);
    }

    public static Runnable playLoopedForDuration(String filename, int loops, double durationSeconds, double volume) {
        Path file = Path.of("Assets", "Act-1", "Audio", filename).toAbsolutePath();
        if (!Files.isRegularFile(file)) {
            System.err.println("Sfx missing: " + file);
            return () -> { };
        }
        return playAbsoluteLoopedForDuration(file, loops, durationSeconds, volume);
    }

    private static Runnable playAbsoluteLoopedForDuration(
            Path file,
            int loops,
            double durationSeconds,
            double volume) {
        try {
            if (!Files.isRegularFile(file)) {
                System.err.println("Sfx missing: " + file);
                return () -> { };
            }
            Media media = new Media(toMediaUri(file));
            MediaPlayer player = new MediaPlayer(media);
            ACTIVE.add(player);
            player.setVolume(Math.max(0.0, Math.min(volume, 1.0)));
            player.setCycleCount(Math.max(1, loops));

            AtomicBoolean released = new AtomicBoolean(false);
            Runnable release = () -> {
                if (released.compareAndSet(false, true)) {
                    ACTIVE.remove(player);
                    player.dispose();
                }
            };

            player.setOnReady(() -> {
                Duration clip = player.getTotalDuration();
                if (clip != Duration.UNKNOWN && clip.toSeconds() > 0 && durationSeconds > 0) {
                    double rate = (loops * clip.toSeconds()) / durationSeconds;
                    player.setRate(Math.max(0.05, Math.min(rate, 4.0)));
                }
                player.play();
            });
            player.setOnEndOfMedia(release);
            player.setOnError(() -> {
                System.err.println("Sfx error " + file + ": " + player.getError());
                release.run();
            });

            return () -> {
                player.stop();
                release.run();
            };
        } catch (Exception ex) {
            System.err.println("Could not play sfx " + file + ": " + ex.getMessage());
            return () -> { };
        }
    }

    /**
     * Loops a sound until the returned stopper runs — for animations longer than the clip.
     */
    public static Runnable playLoopingStoppable(String filename) {
        MediaPlayer player = startPlayer(filename, false, 1.0, MediaPlayer.INDEFINITE);
        if (player == null) {
            return () -> { };
        }

        AtomicBoolean released = new AtomicBoolean(false);
        Runnable release = () -> {
            if (released.compareAndSet(false, true)) {
                ACTIVE.remove(player);
                player.dispose();
            }
        };
        return () -> {
            player.stop();
            release.run();
        };
    }

    /**
     * Starts a sound that can be cut short — use for effects tied to a timed animation.
     * Call the returned stopper when the animation ends.
     */
    public static Runnable playStoppable(String filename) {
        MediaPlayer player = startPlayer(filename, false, 1.0, 1);
        if (player == null) {
            return () -> { };
        }
        AtomicBoolean released = new AtomicBoolean(false);
        Runnable release = () -> {
            if (released.compareAndSet(false, true)) {
                ACTIVE.remove(player);
                player.dispose();
            }
        };
        player.setOnEndOfMedia(release);
        return () -> {
            player.stop();
            release.run();
        };
    }

    public static Runnable playAbsoluteLooping(Path file, double volume) {
        ControllableLoop loop = playAbsoluteLoopingControllable(file, volume);
        return loop != null ? loop::stop : () -> { };
    }

    /** Looping clip with live volume control — for fades before stop. */
    public static ControllableLoop playAbsoluteLoopingControllable(Path file, double volume) {
        MediaPlayer player = startPlayer(file, false, volume, MediaPlayer.INDEFINITE);
        if (player == null) {
            return null;
        }

        double baseVolume = Math.max(0.0, Math.min(volume, 1.0));
        AtomicBoolean released = new AtomicBoolean(false);
        Runnable release = () -> {
            if (released.compareAndSet(false, true)) {
                ACTIVE.remove(player);
                player.dispose();
            }
        };
        return new ControllableLoop(player, release, baseVolume);
    }

    public static final class ControllableLoop {
        private final MediaPlayer player;
        private final Runnable release;
        private final double baseVolume;

        ControllableLoop(MediaPlayer player, Runnable release, double baseVolume) {
            this.player = player;
            this.release = release;
            this.baseVolume = baseVolume;
        }

        public void setVolumeMultiplier(double multiplier) {
            double clamped = Math.max(0.0, Math.min(1.0, multiplier));
            player.setVolume(baseVolume * clamped);
        }

        public void stop() {
            player.stop();
            release.run();
        }
    }

    public static Runnable playAbsoluteStoppable(Path file, double volume) {
        MediaPlayer player = startPlayer(file, false, volume, 1);
        if (player == null) {
            return () -> { };
        }
        AtomicBoolean released = new AtomicBoolean(false);
        Runnable release = () -> {
            if (released.compareAndSet(false, true)) {
                ACTIVE.remove(player);
                player.dispose();
            }
        };
        player.setOnEndOfMedia(release);
        return () -> {
            player.stop();
            release.run();
        };
    }

    /** One-shot track warmed at t=0 — used to sync visuals to a baked-in scream hit. */
    public static TimedScareTrack prepareTimedTrack(Path file, double volume) {
        try {
            if (!Files.isRegularFile(file)) {
                System.err.println("Timed scare track missing: " + file);
                return null;
            }
            Media media = new Media(toMediaUri(file));
            MediaPlayer player = new MediaPlayer(media);
            ACTIVE.add(player);
            player.setCycleCount(1);

            AtomicBoolean released = new AtomicBoolean(false);
            Runnable release = () -> {
                if (released.compareAndSet(false, true)) {
                    ACTIVE.remove(player);
                    player.dispose();
                }
            };
            player.setOnEndOfMedia(release);
            player.setOnError(() -> {
                System.err.println("Timed scare track error " + file.getFileName() + ": " + player.getError());
                release.run();
            });
            return new TimedScareTrack(player, release, volume);
        } catch (Exception ex) {
            System.err.println("Could not prepare timed scare track " + file + ": " + ex.getMessage());
            return null;
        }
    }

    /** '+' in folder names breaks JavaFX Media unless percent-encoded. */
    static String toMediaUri(Path file) {
        return file.toUri().toString().replace("+", "%2B");
    }

    public static final class TimedScareTrack {
        private final MediaPlayer player;
        private final Runnable release;
        private final AtomicBoolean warmed = new AtomicBoolean(false);
        private final AtomicBoolean playRequested = new AtomicBoolean(false);

        TimedScareTrack(MediaPlayer player, Runnable release, double volume) {
            this.player = player;
            this.release = release;
            player.setVolume(Math.max(0.0, Math.min(volume, 1.0)));
            Runnable onReady = () -> {
                warmed.set(true);
                player.seek(Duration.ZERO);
                if (playRequested.get()) {
                    player.play();
                } else {
                    player.pause();
                }
            };
            player.setOnReady(onReady);
            if (player.getStatus() == MediaPlayer.Status.READY) {
                onReady.run();
            }
        }

        public boolean isReady() {
            return warmed.get();
        }

        public void playFromStart() {
            playRequested.set(true);
            if (warmed.get()) {
                player.seek(Duration.ZERO);
                player.play();
            }
        }

        public double getCurrentSeconds() {
            Duration current = player.getCurrentTime();
            return current != null ? current.toSeconds() : 0.0;
        }

        public void stop() {
            playRequested.set(false);
            player.stop();
            release.run();
        }
    }

    /** Load into memory now, fire later with minimal lag on the scare frame. */
    public static InstantSfxClip prepareAbsoluteInstant(Path file, double volume) {
        try {
            if (!Files.isRegularFile(file)) {
                System.err.println("Instant sfx missing: " + file);
                return null;
            }
            AudioClip clip = new AudioClip(toMediaUri(file));
            return new InstantSfxClip(clip, volume);
        } catch (Exception ex) {
            System.err.println("Could not prepare instant sfx " + file + ": " + ex.getMessage());
            return null;
        }
    }

    /** One-shot clip; {@code onEnd} runs when playback finishes (may be on FX thread). */
    public static Runnable playAbsoluteWithEndCallback(Path file, double volume, Runnable onEnd) {
        try {
            if (!Files.isRegularFile(file)) {
                System.err.println("Sfx missing: " + file);
                return () -> { };
            }
            Media media = new Media(toMediaUri(file));
            MediaPlayer player = new MediaPlayer(media);
            ACTIVE.add(player);
            player.setVolume(Math.max(0.0, Math.min(volume, 1.0)));
            player.setCycleCount(1);

            AtomicBoolean released = new AtomicBoolean(false);
            Runnable release = () -> {
                if (released.compareAndSet(false, true)) {
                    ACTIVE.remove(player);
                    player.dispose();
                }
            };
            player.setOnEndOfMedia(() -> {
                if (onEnd != null) {
                    onEnd.run();
                }
                release.run();
            });
            player.setOnError(() -> {
                System.err.println("Sfx error " + file.getFileName() + ": " + player.getError());
                release.run();
            });
            player.setOnReady(player::play);
            return () -> {
                player.stop();
                release.run();
            };
        } catch (Exception ex) {
            System.err.println("Could not play sfx " + file + ": " + ex.getMessage());
            return () -> { };
        }
    }

    private static MediaPlayer startPlayer(String filename, boolean autoReleaseOnEnd, double volume, int cycleCount) {
        return startPlayer(Path.of("Assets", "Act-1", "Audio", filename), autoReleaseOnEnd, volume, cycleCount);
    }

    private static MediaPlayer startPlayer(Path file, boolean autoReleaseOnEnd, double volume, int cycleCount) {
        try {
            if (!Files.isRegularFile(file)) {
                System.err.println("Sfx missing: " + file);
                return null;
            }
            Media media = new Media(toMediaUri(file));
            MediaPlayer player = new MediaPlayer(media);
            ACTIVE.add(player);
            player.setVolume(Math.max(0.0, Math.min(volume, 1.0)));
            player.setCycleCount(cycleCount);

            Runnable cleanup = () -> {
                ACTIVE.remove(player);
                player.dispose();
            };
            if (autoReleaseOnEnd) {
                player.setOnEndOfMedia(cleanup);
            }
            player.setOnError(() -> {
                System.err.println("Sfx error " + file.getFileName() + ": " + player.getError());
                cleanup.run();
            });
            player.setOnReady(player::play);
            return player;
        } catch (Exception ex) {
            System.err.println("Could not play sfx " + file + ": " + ex.getMessage());
            return null;
        }
    }

    /** Stops every active one-shot / looping SFX player (e.g. game-over sting on retry). */
    public static void stopAll() {
        for (MediaPlayer player : new HashSet<>(ACTIVE)) {
            try {
                player.stop();
            } catch (Exception ignored) {
            }
            try {
                player.dispose();
            } catch (Exception ignored) {
            }
        }
        ACTIVE.clear();
    }
}
