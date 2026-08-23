package com.echoesofthemind.ui;

import com.echoesofthemind.GameConstants;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.TextAlignment;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Full-screen projector playback — preloaded frames and slow fade-ins only. */
public class FilmReelOverlay extends StackPane {

    public record Frame(String imagePath, String caption, double holdSeconds) {
    }

    private enum BeatPhase {
        WARMUP,
        TRANSITION,
        HOLD
    }

    private static final double FRAME_W = 640;
    private static final double FRAME_H = 360;

    private final Rectangle backdrop = new Rectangle();
    private final Rectangle frameBorder = new Rectangle();
    private final Rectangle textLeader = new Rectangle(FRAME_W, FRAME_H);
    private final ImageView frameView = new ImageView();
    private final Label inFrameCaption = new Label();
    private final Label caption = new Label();
    private final Label skipHint = new Label("[ E ] Skip beat");

    private final List<Frame> frames = new ArrayList<>();
    private final Map<String, Image> imageCache = new HashMap<>();
    private int frameIndex;
    private double phaseElapsedSec;
    private double warmupSeconds;
    private double transitionSeconds;
    private BeatPhase beatPhase = BeatPhase.HOLD;
    private Runnable onComplete = () -> { };
    private Runnable onReelChange = () -> { };
    private boolean playing;

    public FilmReelOverlay() {
        setPickOnBounds(false);
        setMouseTransparent(true);
        setVisible(false);

        backdrop.setFill(Color.color(0.02, 0.01, 0.01, 0.94));
        backdrop.setMouseTransparent(true);

        frameBorder.setFill(Color.color(0.06, 0.05, 0.05, 0.98));
        frameBorder.setStroke(Color.web("#3a3028"));
        frameBorder.setStrokeWidth(2);
        frameBorder.setArcWidth(6);
        frameBorder.setArcHeight(6);

        textLeader.setFill(new LinearGradient(
                0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.color(0.18, 0.03, 0.02, 0.98)),
                new Stop(0.55, Color.color(0.08, 0.015, 0.012, 0.98)),
                new Stop(1, Color.color(0.03, 0.005, 0.004, 0.98))));
        textLeader.setVisible(false);

        frameView.setPreserveRatio(true);
        frameView.setSmooth(true);
        frameView.setFitWidth(FRAME_W);
        frameView.setFitHeight(FRAME_H);
        frameView.setOpacity(0);

        inFrameCaption.setFont(Font.font("Georgia", FontPosture.ITALIC, 22));
        inFrameCaption.setTextFill(Color.web("#e8c8b0"));
        inFrameCaption.setWrapText(true);
        inFrameCaption.setMaxWidth(FRAME_W - 72);
        inFrameCaption.setTextAlignment(TextAlignment.CENTER);
        inFrameCaption.setAlignment(Pos.CENTER);
        inFrameCaption.setVisible(false);

        caption.setFont(Font.font("Georgia", FontPosture.ITALIC, 18));
        caption.setTextFill(Color.web("#cbb89e"));
        caption.setWrapText(true);
        caption.setMaxWidth(FRAME_W + 40);
        caption.setTextAlignment(TextAlignment.CENTER);
        caption.setAlignment(Pos.CENTER);
        caption.setOpacity(0);

        skipHint.setFont(Font.font("Consolas", 13));
        skipHint.setTextFill(Color.web("#6a6258"));

        StackPane imageStack = new StackPane(frameBorder, textLeader, frameView, inFrameCaption);
        StackPane.setAlignment(frameView, Pos.CENTER);
        StackPane.setAlignment(textLeader, Pos.CENTER);
        StackPane.setAlignment(inFrameCaption, Pos.CENTER);
        VBox content = new VBox(22, imageStack, caption, skipHint);
        content.setAlignment(Pos.CENTER);
        getChildren().addAll(backdrop, content);

        resizeOverlay(GameConstants.VIEW_WIDTH, GameConstants.VIEW_HEIGHT);
        widthProperty().addListener((obs, oldW, newW) ->
                resizeOverlay(newW.doubleValue(), getHeight()));
        heightProperty().addListener((obs, oldH, newH) ->
                resizeOverlay(getWidth(), newH.doubleValue()));
    }

    public void begin(
            List<Frame> sequence,
            double warmupSeconds,
            double transitionSeconds,
            Runnable onComplete,
            Runnable onReelChange) {
        frames.clear();
        imageCache.clear();
        if (sequence != null) {
            frames.addAll(sequence);
        }
        preloadImages();
        this.warmupSeconds = Math.max(0, warmupSeconds);
        this.transitionSeconds = Math.max(0.6, transitionSeconds);
        this.onComplete = onComplete != null ? onComplete : () -> { };
        this.onReelChange = onReelChange != null ? onReelChange : () -> { };
        frameIndex = 0;
        phaseElapsedSec = 0;
        playing = !frames.isEmpty();
        setVisible(playing);
        if (!playing) {
            finish();
            return;
        }
        beatPhase = warmupSeconds > 0 ? BeatPhase.WARMUP : BeatPhase.TRANSITION;
        prepareWarmupLeader();
        if (beatPhase == BeatPhase.TRANSITION) {
            beginTransitionToFrame(0, false);
        }
    }

    /** @return true while the reel sequence is still playing */
    public boolean tick(double deltaSec) {
        if (!playing || frames.isEmpty()) {
            return false;
        }
        phaseElapsedSec += deltaSec;
        return switch (beatPhase) {
            case WARMUP -> tickWarmup();
            case TRANSITION -> tickTransition();
            case HOLD -> tickHold();
        };
    }

    public void skipBeat() {
        if (!playing || beatPhase != BeatPhase.HOLD) {
            return;
        }
        advanceAfterHold();
    }

    public boolean isPlaying() {
        return playing;
    }

    private boolean tickWarmup() {
        double spin = Math.min(1.0, phaseElapsedSec / Math.max(warmupSeconds, 0.01));
        textLeader.setOpacity(0.55 + 0.45 * Math.sin(spin * Math.PI * 4.0));
        if (phaseElapsedSec >= warmupSeconds) {
            beatPhase = BeatPhase.TRANSITION;
            phaseElapsedSec = 0;
            beginTransitionToFrame(0, false);
        }
        return true;
    }

    private boolean tickTransition() {
        double t = Math.min(1.0, phaseElapsedSec / transitionSeconds);
        double eased = easeInOut(t);
        frameView.setOpacity(eased);
        caption.setOpacity(Math.max(0.0, (eased - 0.18) / 0.82));
        if (t >= 1.0) {
            beatPhase = BeatPhase.HOLD;
            phaseElapsedSec = 0;
            frameView.setOpacity(1);
            caption.setOpacity(1);
            skipHint.setVisible(true);
        }
        return true;
    }

    private boolean tickHold() {
        Frame frame = frames.get(frameIndex);
        if (phaseElapsedSec >= frame.holdSeconds()) {
            advanceAfterHold();
        }
        return playing;
    }

    private void advanceAfterHold() {
        int next = frameIndex + 1;
        if (next >= frames.size()) {
            finish();
            return;
        }
        beatPhase = BeatPhase.TRANSITION;
        phaseElapsedSec = 0;
        skipHint.setVisible(false);
        beginTransitionToFrame(next, true);
    }

    private void beginTransitionToFrame(int index, boolean playChangeSfx) {
        frameIndex = index;
        if (playChangeSfx) {
            onReelChange.run();
        }
        applyFrameContent(frames.get(index));
        frameView.setOpacity(0);
        caption.setOpacity(0);
    }

    private void prepareWarmupLeader() {
        frameView.setImage(null);
        frameView.setVisible(false);
        frameView.setOpacity(0);
        textLeader.setVisible(true);
        textLeader.setOpacity(0.7);
        inFrameCaption.setText("The projector catches…");
        inFrameCaption.setVisible(true);
        caption.setText("");
        caption.setOpacity(0);
        skipHint.setVisible(false);
    }

    private void applyFrameContent(Frame frame) {
        Image image = getCachedImage(frame.imagePath());
        if (image != null) {
            frameView.setImage(image);
            frameView.setVisible(true);
            textLeader.setVisible(false);
            inFrameCaption.setVisible(false);
            caption.setText(frame.caption() != null ? frame.caption() : "");
            return;
        }

        frameView.setImage(null);
        frameView.setVisible(false);
        textLeader.setVisible(true);
        inFrameCaption.setText(frame.caption() != null ? frame.caption() : "");
        inFrameCaption.setVisible(true);
        caption.setText("");
    }

    private void preloadImages() {
        for (Frame frame : frames) {
            cacheImage(frame.imagePath());
        }
    }

    private void cacheImage(String path) {
        if (path == null || path.isBlank() || imageCache.containsKey(path)) {
            return;
        }
        Path file = Path.of(path);
        if (!Files.isRegularFile(file)) {
            return;
        }
        Image image = new Image(
                file.toUri().toString(),
                FRAME_W,
                FRAME_H,
                true,
                true);
        if (!image.isError()) {
            imageCache.put(path, image);
        }
    }

    private Image getCachedImage(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        return imageCache.get(path);
    }

    private static double easeInOut(double t) {
        return t < 0.5 ? 2 * t * t : 1 - Math.pow(-2 * t + 2, 2) / 2;
    }

    private void finish() {
        playing = false;
        setVisible(false);
        frameView.setImage(null);
        frameView.setVisible(false);
        frameView.setOpacity(0);
        textLeader.setVisible(false);
        inFrameCaption.setVisible(false);
        caption.setOpacity(0);
        imageCache.clear();
        onComplete.run();
    }

    private void resizeOverlay(double width, double height) {
        backdrop.setWidth(Math.max(1, width));
        backdrop.setHeight(Math.max(1, height));
        frameBorder.setWidth(FRAME_W + 28);
        frameBorder.setHeight(FRAME_H + 28);
    }
}
