package com.echoesofthemind.ui;

import com.echoesofthemind.GameConstants;
import javafx.beans.value.ObservableValue;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;

import java.util.Random;

/** Full-screen vignette + animated film grain (2D overlay above the 3D view). */
public class AtmosphereOverlay extends Pane {

    private final Rectangle vignette = new Rectangle();
    private final Rectangle pulseOverlay = new Rectangle();
    private final Rectangle redScareOverlay = new Rectangle();
    private final Rectangle whiteFlashOverlay = new Rectangle();
    private final Canvas grainCanvas = new Canvas(GameConstants.VIEW_WIDTH, GameConstants.VIEW_HEIGHT);
    private final Random rng = new Random(42);

    private long lastGrainNanos;
    private double layoutW = GameConstants.VIEW_WIDTH;
    private double layoutH = GameConstants.VIEW_HEIGHT;
    private double pressure = 1.0;
    private double grainScale = 1.0;
    private double pulseStrength;
    private double scareFlinchStrength;
    private double whiteFlashStrength;

    public AtmosphereOverlay() {
        setPickOnBounds(false);
        setMouseTransparent(true);

        vignette.setMouseTransparent(true);
        vignette.setPickOnBounds(false);
        vignette.setFill(buildVignetteGradient(pressure));

        pulseOverlay.setMouseTransparent(true);
        pulseOverlay.setPickOnBounds(false);
        pulseOverlay.setFill(Color.color(0, 0, 0, 0));
        pulseOverlay.setVisible(false);

        redScareOverlay.setMouseTransparent(true);
        redScareOverlay.setPickOnBounds(false);
        redScareOverlay.setFill(Color.color(0, 0, 0, 0));
        redScareOverlay.setVisible(false);

        whiteFlashOverlay.setMouseTransparent(true);
        whiteFlashOverlay.setPickOnBounds(false);
        whiteFlashOverlay.setFill(Color.color(1, 1, 1, 0));
        whiteFlashOverlay.setVisible(false);

        grainCanvas.setMouseTransparent(true);
        grainCanvas.setPickOnBounds(false);

        getChildren().addAll(vignette, grainCanvas, pulseOverlay, redScareOverlay, whiteFlashOverlay);

        widthProperty().addListener(this::onLayoutSizeChanged);
        heightProperty().addListener(this::onLayoutSizeChanged);

        resizeOverlay(GameConstants.VIEW_WIDTH, GameConstants.VIEW_HEIGHT);
        drawFilmGrain();
    }

    public void bindToParentSize(
            ObservableValue<? extends Number> width,
            ObservableValue<? extends Number> height) {
        prefWidthProperty().bind(width);
        prefHeightProperty().bind(height);
        minWidthProperty().bind(width);
        minHeightProperty().bind(height);
        maxWidthProperty().bind(width);
        maxHeightProperty().bind(height);
    }

    public void setPressure(double pressure) {
        this.pressure = Math.max(0.75, Math.min(2.4, pressure));
        if (scareFlinchStrength <= 0.01) {
            vignette.setFill(buildVignetteGradient(this.pressure));
        }
    }

    public void setGrainScale(double grainScale) {
        this.grainScale = Math.max(0.0, Math.min(1.5, grainScale));
    }

    public void triggerPulse(double strength) {
        pulseStrength = Math.max(pulseStrength, Math.max(0.0, Math.min(1.0, strength)));
        pulseOverlay.setVisible(true);
    }

    public void triggerScareFlinch(double strength) {
        double clamped = Math.max(0.0, Math.min(1.0, strength));
        scareFlinchStrength = Math.max(scareFlinchStrength, clamped);
        whiteFlashStrength = Math.max(whiteFlashStrength, clamped);
        pulseStrength = Math.max(pulseStrength, clamped * 0.72);
        pulseOverlay.setVisible(true);
        redScareOverlay.setVisible(true);
        whiteFlashOverlay.setVisible(true);
        vignette.setFill(buildScareVignetteGradient(scareFlinchStrength));
    }

    public void setScareFlinchStrength(double strength) {
        double clamped = Math.max(0.0, Math.min(1.0, strength));
        if (clamped > scareFlinchStrength + 0.08) {
            whiteFlashStrength = Math.max(whiteFlashStrength, clamped);
            whiteFlashOverlay.setVisible(true);
        }
        scareFlinchStrength = clamped;
        applyScareVisuals();
    }

    /** Clears jumpscare tint / pulse state when leaving an act. */
    public void reset() {
        pressure = 1.0;
        grainScale = 1.0;
        pulseStrength = 0.0;
        scareFlinchStrength = 0.0;
        whiteFlashStrength = 0.0;
        pulseOverlay.setVisible(false);
        pulseOverlay.setFill(Color.color(0, 0, 0, 0));
        redScareOverlay.setVisible(false);
        redScareOverlay.setFill(Color.color(0, 0, 0, 0));
        whiteFlashOverlay.setVisible(false);
        whiteFlashOverlay.setFill(Color.color(1, 1, 1, 0));
        vignette.setFill(buildVignetteGradient(pressure));
        drawFilmGrain();
    }

    private void applyScareVisuals() {
        if (scareFlinchStrength > 0.01) {
            redScareOverlay.setFill(Color.color(
                    0.52,
                    0.02,
                    0.03,
                    scareFlinchStrength * 0.58));
            redScareOverlay.setVisible(true);
            vignette.setFill(buildScareVignetteGradient(scareFlinchStrength));
        } else {
            redScareOverlay.setVisible(false);
            vignette.setFill(buildVignetteGradient(pressure));
        }
    }

    public void tick(long nowNanos, double deltaSec) {
        if (pulseStrength > 0.001) {
            pulseStrength = Math.max(0.0, pulseStrength - deltaSec * 3.8);
            pulseOverlay.setFill(Color.color(0, 0, 0, pulseStrength * 0.88));
            pulseOverlay.setVisible(pulseStrength > 0.01);
        }

        if (whiteFlashStrength > 0.001) {
            whiteFlashStrength = Math.max(0.0, whiteFlashStrength - deltaSec * 5.2);
            whiteFlashOverlay.setFill(Color.color(0.98, 0.94, 0.88, whiteFlashStrength * 0.42));
            whiteFlashOverlay.setVisible(whiteFlashStrength > 0.01);
        }

        if (nowNanos - lastGrainNanos < GameConstants.FILM_GRAIN_INTERVAL_NS) {
            return;
        }
        lastGrainNanos = nowNanos;
        drawFilmGrain();
    }

    public void tick(long nowNanos) {
        tick(nowNanos, 1.0 / 60.0);
    }

    private void onLayoutSizeChanged(
            ObservableValue<? extends Number> observable,
            Number oldValue,
            Number newValue) {
        resizeOverlay(getWidth(), getHeight());
    }

    private void resizeOverlay(double width, double height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        layoutW = width;
        layoutH = height;
        vignette.setWidth(width);
        vignette.setHeight(height);
        pulseOverlay.setWidth(width);
        pulseOverlay.setHeight(height);
        redScareOverlay.setWidth(width);
        redScareOverlay.setHeight(height);
        whiteFlashOverlay.setWidth(width);
        whiteFlashOverlay.setHeight(height);
        grainCanvas.setWidth(width);
        grainCanvas.setHeight(height);
    }

    private RadialGradient buildVignetteGradient(double pressure) {
        double mid = Math.min(0.95, GameConstants.VIGNETTE_MID_OPACITY * pressure);
        double edge = Math.min(0.98, GameConstants.VIGNETTE_EDGE_OPACITY * pressure);
        return new RadialGradient(
                0,
                0,
                0.5,
                0.5,
                0.72,
                true,
                CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.color(0, 0, 0, 0.0)),
                new Stop(0.42, Color.color(0, 0, 0, mid)),
                new Stop(1.0, Color.color(0, 0, 0, edge)));
    }

    private RadialGradient buildScareVignetteGradient(double scareStrength) {
        double edge = Math.min(0.99, 0.72 + scareStrength * 0.26);
        double mid = Math.min(0.92, 0.22 + scareStrength * 0.38);
        return new RadialGradient(
                0,
                0,
                0.5,
                0.5,
                0.68,
                true,
                CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.color(0.18, 0.0, 0.0, scareStrength * 0.12)),
                new Stop(0.35, Color.color(0.28, 0.0, 0.01, mid)),
                new Stop(1.0, Color.color(0.08, 0.0, 0.0, edge)));
    }

    private void drawFilmGrain() {
        if (layoutW <= 0 || layoutH <= 0) {
            return;
        }
        GraphicsContext gc = grainCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, layoutW, layoutH);

        int dots = (int) (GameConstants.FILM_GRAIN_DOTS_PER_FRAME * grainScale);
        double opacity = GameConstants.FILM_GRAIN_OPACITY * grainScale
                * Math.min(1.35, pressure + scareFlinchStrength * 0.35);
        for (int i = 0; i < dots; i++) {
            double x = rng.nextDouble() * layoutW;
            double y = rng.nextDouble() * layoutH;
            double level = 0.30 + rng.nextDouble() * 0.55;
            gc.setFill(Color.color(level, level, level * 0.92, opacity));
            gc.fillRect(x, y, 1.2, 1.2);
        }
    }
}
