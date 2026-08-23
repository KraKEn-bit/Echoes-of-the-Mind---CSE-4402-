package com.echoesofthemind.audio;

import com.echoesofthemind.GameConstants;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

import java.nio.file.Files;
import java.nio.file.Path;

/** Looping background ambience for Act 1 (separate from one-shot SFX). */
public final class AmbientAudio {

    private static MediaPlayer windLoop;
    private static MediaPlayer roomHumLoop;
    private static MediaPlayer act4BgmLoop;

    private AmbientAudio() {
    }

    /** Starts the howling wind loop — safe to call more than once. */
    public static void startWindLoop() {
        if (windLoop != null) {
            return;
        }

        try {
            Path file = Path.of("Assets", "Act-1", "Audio", "howling-wind-loop.wav").toAbsolutePath();
            if (!Files.isRegularFile(file)) {
                System.err.println("Ambient wind missing: " + file);
                return;
            }

            Media media = new Media(SfxPlayer.toMediaUri(file));
            windLoop = new MediaPlayer(media);
            windLoop.setCycleCount(MediaPlayer.INDEFINITE);
            windLoop.setVolume(GameConstants.AMBIENT_WIND_VOLUME);
            windLoop.setOnError(() -> {
                System.err.println("Ambient wind error: " + windLoop.getError());
                stopWindLoop();
            });
            windLoop.setOnReady(() -> windLoop.play());
        } catch (Exception ex) {
            System.err.println("Could not start ambient wind: " + ex.getMessage());
            windLoop = null;
        }
    }

    public static void stopWindLoop() {
        stopRoomHumLoop();
        if (windLoop == null) {
            return;
        }
        windLoop.stop();
        windLoop.dispose();
        windLoop = null;
    }

    /** Live volume tweak for scare dips without restarting the loop. */
    public static void setWindVolume(double volume) {
        if (windLoop != null) {
            windLoop.setVolume(Math.max(0.0, Math.min(1.0, volume)));
        }
    }

    private static void setRoomHumVolume(double volume) {
        if (roomHumLoop != null) {
            roomHumLoop.setVolume(Math.max(0.0, Math.min(1.0, volume)));
        }
    }

    public static double getWindVolume() {
        return windLoop != null ? windLoop.getVolume() : 0.0;
    }

    public static void duckAmbient(double duckVolume) {
        setWindVolume(duckVolume);
        if (roomHumLoop != null) {
            double windTarget = com.echoesofthemind.Act2Constants.ACT2_WIND_VOLUME;
            double humTarget = com.echoesofthemind.Act2Constants.ACT2_ROOM_HUM_VOLUME;
            double ratio = windTarget > 0.0 ? duckVolume / windTarget : 0.0;
            setRoomHumVolume(humTarget * ratio);
        }
    }

    public static void restoreAct2WindVolume() {
        setWindVolume(com.echoesofthemind.Act2Constants.ACT2_WIND_VOLUME);
        setRoomHumVolume(com.echoesofthemind.Act2Constants.ACT2_ROOM_HUM_VOLUME);
    }

    public static void fadeAmbientToAct2Level(double deltaSec, double fadeSeconds) {
        if (fadeSeconds <= 0.0) {
            restoreAct2WindVolume();
            return;
        }
        double windTarget = com.echoesofthemind.Act2Constants.ACT2_WIND_VOLUME;
        double humTarget = com.echoesofthemind.Act2Constants.ACT2_ROOM_HUM_VOLUME;
        if (windLoop != null) {
            double current = windLoop.getVolume();
            double step = (windTarget - current) * Math.min(1.0, deltaSec / fadeSeconds);
            setWindVolume(current + step);
        }
        if (roomHumLoop != null) {
            double current = roomHumLoop.getVolume();
            double step = (humTarget - current) * Math.min(1.0, deltaSec / fadeSeconds);
            setRoomHumVolume(current + step);
        }
    }

    /** Act 2 — cold wind plus a faint room hum under-layer. */
    public static void startAct2Ambience() {
        startColdWindLoop();
        startRoomHumLoop();
    }

    /** Act 2 — colder wind replaces the bedroom loop. */
    public static void startColdWindLoop() {
        stopWindLoop();
        try {
            Path file = Path.of("Assets", "Act-2", "Audio", "cold Howling sound.mp3").toAbsolutePath();
            if (!Files.isRegularFile(file)) {
                System.err.println("Act 2 cold wind missing: " + file);
                return;
            }
            Media media = new Media(SfxPlayer.toMediaUri(file));
            windLoop = new MediaPlayer(media);
            windLoop.setCycleCount(MediaPlayer.INDEFINITE);
            windLoop.setVolume(com.echoesofthemind.Act2Constants.ACT2_WIND_VOLUME);
            windLoop.setOnError(() -> {
                System.err.println("Act 2 cold wind error: " + windLoop.getError());
                stopWindLoop();
            });
            windLoop.setOnReady(() -> windLoop.play());
        } catch (Exception ex) {
            System.err.println("Could not start Act 2 cold wind: " + ex.getMessage());
            windLoop = null;
        }
    }

    private static void startRoomHumLoop() {
        if (roomHumLoop != null) {
            return;
        }
        try {
            Path file = Path.of(
                    "Assets",
                    "Act-2",
                    "Audio",
                    com.echoesofthemind.Act2Constants.ACT2_ROOM_HUM_SFX).toAbsolutePath();
            if (!Files.isRegularFile(file)) {
                System.err.println("Act 2 room hum missing: " + file);
                return;
            }
            Media media = new Media(SfxPlayer.toMediaUri(file));
            roomHumLoop = new MediaPlayer(media);
            roomHumLoop.setCycleCount(MediaPlayer.INDEFINITE);
            roomHumLoop.setVolume(com.echoesofthemind.Act2Constants.ACT2_ROOM_HUM_VOLUME);
            roomHumLoop.setOnError(() -> {
                System.err.println("Act 2 room hum error: " + roomHumLoop.getError());
                stopRoomHumLoop();
            });
            roomHumLoop.setOnReady(() -> roomHumLoop.play());
        } catch (Exception ex) {
            System.err.println("Could not start Act 2 room hum: " + ex.getMessage());
            roomHumLoop = null;
        }
    }

    private static void stopRoomHumLoop() {
        if (roomHumLoop == null) {
            return;
        }
        roomHumLoop.stop();
        roomHumLoop.dispose();
        roomHumLoop = null;
    }

    /** Act 4 — low horror underscore in the darkroom bedroom. */
    public static void startAct4Bgm() {
        stopAct4Bgm();
        try {
            Path file = Path.of("Assets", "Act-4", com.echoesofthemind.Act4Constants.ACT4_BGM)
                    .toAbsolutePath();
            if (!Files.isRegularFile(file)) {
                System.err.println("Act 4 BGM missing: " + file);
                return;
            }
            Media media = new Media(SfxPlayer.toMediaUri(file));
            act4BgmLoop = new MediaPlayer(media);
            act4BgmLoop.setCycleCount(MediaPlayer.INDEFINITE);
            act4BgmLoop.setVolume(com.echoesofthemind.Act4Constants.ACT4_BGM_VOLUME);
            act4BgmLoop.setOnError(() -> {
                System.err.println("Act 4 BGM error: " + act4BgmLoop.getError());
                stopAct4Bgm();
            });
            act4BgmLoop.setOnReady(() -> act4BgmLoop.play());
        } catch (Exception ex) {
            System.err.println("Could not start Act 4 BGM: " + ex.getMessage());
            act4BgmLoop = null;
        }
    }

    public static void stopAct4Bgm() {
        if (act4BgmLoop == null) {
            return;
        }
        act4BgmLoop.stop();
        act4BgmLoop.dispose();
        act4BgmLoop = null;
    }

    public static void setAct4BgmVolume(double volume) {
        if (act4BgmLoop != null) {
            act4BgmLoop.setVolume(Math.max(0.0, Math.min(1.0, volume)));
        }
    }
}
