package com.echoesofthemind.ui;

import com.echoesofthemind.Act4Constants;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

/** Slow, staggered Act 4 ending — horror typography over a blood-dark curtain. */
public class Act4FinaleOverlay extends StackPane {

    private static final class RevealLine {
        private final Label label;
        private final double startSec;
        private final double fadeSec;
        private final boolean threat;

        private RevealLine(Label label, double startSec, double fadeSec, boolean threat) {
            this.label = label;
            this.startSec = startSec;
            this.fadeSec = fadeSec;
            this.threat = threat;
        }
    }

    private final Rectangle backdrop = new Rectangle();
    private final Label title = new Label(Act4Constants.ACT4_FINALE_TITLE);
    private final Label line1 = new Label(Act4Constants.ACT4_FINALE_LINE_1);
    private final Label line2 = new Label(Act4Constants.ACT4_FINALE_LINE_2);
    private final Label line3 = new Label(Act4Constants.ACT4_FINALE_LINE_3);
    private final Label line4 = new Label(Act4Constants.ACT4_FINALE_LINE_4);
    private final Label threat = new Label(Act4Constants.ACT4_FINALE_THREAT);
    private final Label endMark = new Label(Act4Constants.ACT4_FINALE_END);
    private final Label retryHint = new Label(Act4Constants.ACT4_FINALE_RETRY_HINT);
    private final VBox textColumn = new VBox(18, title, line1, line2, line3, line4, threat, endMark, retryHint);

    private final RevealLine[] revealOrder;
    private final double retryShowAtSec;
    private boolean active;
    private double elapsedSec;

    public Act4FinaleOverlay() {
        setPickOnBounds(false);
        setMouseTransparent(true);
        setVisible(false);
        setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        backdrop.setMouseTransparent(true);
        backdrop.widthProperty().bind(widthProperty());
        backdrop.heightProperty().bind(heightProperty());
        backdrop.setFill(new LinearGradient(
                0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.color(0.06, 0.01, 0.015, 0.97)),
                new Stop(0.45, Color.color(0.02, 0.005, 0.008, 0.98)),
                new Stop(1, Color.color(0.01, 0.002, 0.004, 0.99))));

        styleTitle(title);
        styleBody(line1);
        styleBody(line2);
        styleBody(line3);
        styleBody(line4);
        styleThreat(threat);
        styleEndMark(endMark);
        styleRetryHint(retryHint);

        textColumn.setAlignment(Pos.CENTER);
        textColumn.setMaxWidth(720);
        VBox.setMargin(line3, new javafx.geometry.Insets(10, 0, 0, 0));
        VBox.setMargin(threat, new javafx.geometry.Insets(16, 0, 0, 0));
        VBox.setMargin(endMark, new javafx.geometry.Insets(28, 0, 0, 0));
        VBox.setMargin(retryHint, new javafx.geometry.Insets(18, 0, 0, 0));

        getChildren().addAll(backdrop, textColumn);
        StackPane.setAlignment(textColumn, Pos.CENTER);

        double gap = Act4Constants.ACT4_FINALE_LINE_GAP_SECONDS;
        double fade = Act4Constants.ACT4_FINALE_LINE_FADE_SECONDS;
        double t = Act4Constants.ACT4_FINALE_INITIAL_PAUSE_SECONDS;
        revealOrder = new RevealLine[] {
                new RevealLine(title, t, fade, false),
                new RevealLine(line1, t += fade + gap, fade, false),
                new RevealLine(line2, t += fade + gap, fade, false),
                new RevealLine(line3, t += fade + gap, fade, false),
                new RevealLine(line4, t += fade + gap, fade, false),
                new RevealLine(threat, t += fade + gap, fade * 1.15, true),
                new RevealLine(endMark, t += fade * 1.15 + gap * 1.35, fade, false),
        };
        retryShowAtSec = t + fade + Act4Constants.ACT4_FINALE_RETRY_DELAY_SECONDS;
    }

    public void prepare() {
        active = false;
        elapsedSec = 0;
        setVisible(false);
        setOpacity(1.0);
        for (RevealLine line : revealOrder) {
            line.label.setOpacity(0);
        }
        retryHint.setOpacity(0);
    }

    public void beginReveal() {
        prepare();
        active = true;
        setVisible(true);
    }

    public void tick(double deltaSec) {
        if (!active) {
            return;
        }
        elapsedSec += deltaSec;
        for (RevealLine line : revealOrder) {
            double local = elapsedSec - line.startSec;
            if (local <= 0) {
                line.label.setOpacity(0);
                continue;
            }
            double t = Math.min(1.0, local / line.fadeSec);
            double opacity = easeOut(t);
            if (line.threat && t > 0.35) {
                opacity *= 0.94 + 0.06 * Math.sin(elapsedSec * 7.5);
            }
            line.label.setOpacity(opacity);
        }
        if (elapsedSec >= retryShowAtSec) {
            double retryT = Math.min(1.0, (elapsedSec - retryShowAtSec) / Act4Constants.ACT4_FINALE_LINE_FADE_SECONDS);
            retryHint.setOpacity(easeOut(retryT));
        } else {
            retryHint.setOpacity(0);
        }
    }

    public boolean isActive() {
        return active;
    }

    public boolean isRetryVisible() {
        return active && elapsedSec >= retryShowAtSec;
    }

    private static double easeOut(double t) {
        return 1.0 - (1.0 - t) * (1.0 - t);
    }

    private static void styleTitle(Label label) {
        label.setFont(Font.font("Chiller", FontWeight.BOLD, 68));
        label.setTextFill(Color.web("#b82424"));
        label.setAlignment(Pos.CENTER);
        label.setTextAlignment(TextAlignment.CENTER);
        label.setMaxWidth(Double.MAX_VALUE);
        label.setStyle(
                "-fx-letter-spacing: 5px;"
                        + " -fx-effect: dropshadow(gaussian, #5a0808, 18, 0.45, 0, 0);");
    }

    private static void styleBody(Label label) {
        label.setFont(Font.font("Georgia", FontPosture.ITALIC, 22));
        label.setTextFill(Color.web("#c4bdb0"));
        label.setWrapText(true);
        label.setAlignment(Pos.CENTER);
        label.setTextAlignment(TextAlignment.CENTER);
        label.setMaxWidth(640);
        label.setStyle("-fx-letter-spacing: 0.8px;");
    }

    private static void styleThreat(Label label) {
        label.setFont(Font.font("Chiller", FontWeight.BOLD, 36));
        label.setTextFill(Color.web("#d43030"));
        label.setWrapText(true);
        label.setAlignment(Pos.CENTER);
        label.setTextAlignment(TextAlignment.CENTER);
        label.setMaxWidth(680);
        label.setStyle(
                "-fx-letter-spacing: 2px;"
                        + " -fx-effect: dropshadow(gaussian, #6a1010, 14, 0.35, 0, 1);");
    }

    private static void styleEndMark(Label label) {
        label.setFont(Font.font("Chiller", FontWeight.NORMAL, 28));
        label.setTextFill(Color.web("#7a6860"));
        label.setAlignment(Pos.CENTER);
        label.setTextAlignment(TextAlignment.CENTER);
        label.setStyle("-fx-letter-spacing: 6px;");
    }

    private static void styleRetryHint(Label label) {
        label.setFont(Font.font("Chiller", FontWeight.NORMAL, 30));
        label.setTextFill(Color.web("#8a8578"));
        label.setAlignment(Pos.CENTER);
        label.setTextAlignment(TextAlignment.CENTER);
        label.setStyle("-fx-letter-spacing: 2px;");
    }
}
