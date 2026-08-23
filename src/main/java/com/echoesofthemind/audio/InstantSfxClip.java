package com.echoesofthemind.audio;

import javafx.scene.media.AudioClip;

/** Short SFX held in memory — {@link #fire()} plays on the same frame as a visual hit. */
public final class InstantSfxClip {

    private final AudioClip clip;
    private final double volume;

    InstantSfxClip(AudioClip clip, double volume) {
        this.clip = clip;
        this.volume = Math.max(0.0, Math.min(1.0, volume));
        this.clip.setVolume(this.volume);
    }

    public boolean isReady() {
        return clip != null;
    }

    /** Instant replay — no MediaPlayer decode lag on the scare frame. */
    public void fire() {
        clip.stop();
        clip.setVolume(volume);
        clip.play();
    }

    public void stop() {
        clip.stop();
    }

    public void dispose() {
        clip.stop();
    }
}
