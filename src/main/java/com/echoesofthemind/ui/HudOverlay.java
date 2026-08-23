package com.echoesofthemind.ui;

import com.echoesofthemind.Act3Constants;
import com.echoesofthemind.GameConstants;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

/**
 * 2D HUD stacked above the 3D SubScene: crosshair, interact hint, note reader panel.
 */
public class HudOverlay {

    private static final String NOTE_TEXT =
            "Darkroom log — fixer almost gone.\n"
                    + "Without it the reel will blank in minutes.\n"
                    + "Last spare bottle: the old storehouse.\n\n"
                    + "(Press E to close)";

    private static final String INTRO_TITLE = "Echoes of the Mind";

    private static final String INTRO_BODY =
            "You are in your bedroom, which you have temporarily converted into a "
                    + "makeshift darkroom to process a mysterious, old reel of short film "
                    + "you found hidden in the floorboards.\n\n"
                    + "Just as the images start to appear on the celluloid, you realize "
                    + "you are out of the chemical fixer. Without it, the film will fade "
                    + "in minutes. The only spare bottle is out in the old, detached "
                    + "storehouse.";

    private static final String INTRO_PROMPT = "[ E ] Begin";

    private final StackPane root = new StackPane();

    private final Label crosshair = new Label("+");
    private final Label interactHint = new Label("[ E ] Read note");
    private final Label glowstickCounter = new Label("Glowsticks: 6");
    private final Label notePanel = new Label(NOTE_TEXT);

    private final Label introTitle = new Label(INTRO_TITLE);
    private final Label introBody = new Label(INTRO_BODY);
    private final Label introPrompt = new Label(INTRO_PROMPT);
    private final VBox introOverlay = new VBox(28, introTitle, introBody, introPrompt);
    private final Label gameOverTitle = new Label(Act3Constants.GAME_OVER_TITLE);
    private final Label gameOverPrompt = new Label(Act3Constants.GAME_OVER_RETRY_HINT);
    private final VBox gameOverOverlay = new VBox(32, gameOverTitle, gameOverPrompt);
    private final CombinationLockPanel combinationLock = new CombinationLockPanel();
    private final AtmosphereOverlay atmosphere = new AtmosphereOverlay();
    private final FilmReelOverlay filmReel = new FilmReelOverlay();
    private final Act4FinaleOverlay act4Finale = new Act4FinaleOverlay();

    public HudOverlay() {
        root.setPickOnBounds(false);
        root.setMouseTransparent(true);
        root.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        root.setPrefSize(GameConstants.VIEW_WIDTH, GameConstants.VIEW_HEIGHT);

        styleCrosshair();
        styleInteractHint();
        styleGlowstickCounter();
        styleNotePanel();
        styleIntroOverlay();
        styleGameOverOverlay();
        atmosphere.setMouseTransparent(true);
        root.getChildren().addAll(
                crosshair,
                glowstickCounter,
                interactHint,
                notePanel,
                introOverlay,
                gameOverOverlay,
                combinationLock.getRoot(),
                atmosphere,
                filmReel,
                act4Finale);
        atmosphere.bindToParentSize(root.widthProperty(), root.heightProperty());
        StackPane.setAlignment(atmosphere, Pos.CENTER);
        StackPane.setAlignment(filmReel, Pos.CENTER);
        StackPane.setAlignment(act4Finale, Pos.CENTER);
        act4Finale.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        filmReel.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        notePanel.setVisible(false);
        interactHint.setVisible(false);
        glowstickCounter.setVisible(false);
        introOverlay.setVisible(false);
        gameOverOverlay.setVisible(false);
        act4Finale.prepare();
    }

    public CombinationLockPanel getCombinationLockPanel() {
        return combinationLock;
    }

    public void setCombinationLockVisible(boolean visible) {
        if (visible) {
            if (!combinationLock.isVisible()) {
                combinationLock.show();
            }
        } else {
            combinationLock.hide();
        }
    }

    public StackPane getRoot() {
        return root;
    }

    public void tickAtmosphere(long nowNanos) {
        atmosphere.tick(nowNanos);
    }

    /** Act 1 baseline — no jumpscare tint carried over from later acts. */
    public void tickAtmosphereBaseline(long nowNanos, double deltaSec) {
        atmosphere.setPressure(1.0);
        atmosphere.setGrainScale(0.0);
        atmosphere.setScareFlinchStrength(0.0);
        atmosphere.tick(nowNanos, deltaSec);
    }

    public void resetAtmosphere() {
        atmosphere.reset();
    }

    public void tickAtmosphere(
            long nowNanos,
            double deltaSec,
            double pressure,
            double vignettePulse,
            double scareFlinchStrength,
            double chasePulse) {
        tickAtmosphere(nowNanos, deltaSec, pressure, 1.0, vignettePulse, scareFlinchStrength, chasePulse);
    }

    public void tickAtmosphere(
            long nowNanos,
            double deltaSec,
            double pressure,
            double grainScale,
            double vignettePulse,
            double scareFlinchStrength,
            double chasePulse) {
        atmosphere.setPressure(pressure);
        atmosphere.setGrainScale(grainScale);
        atmosphere.setScareFlinchStrength(scareFlinchStrength);
        if (vignettePulse > 0.01) {
            atmosphere.triggerScareFlinch(vignettePulse);
        }
        if (chasePulse > 0.01) {
            atmosphere.triggerPulse(chasePulse);
        }
        atmosphere.tick(nowNanos, deltaSec);
    }

    public void setInteractHintVisible(boolean visible) {
        interactHint.setVisible(visible);
    }

    public void setInteractHintText(String text) {
        if (text != null && !text.isEmpty()) {
            interactHint.setText(text);
        }
    }

    public void setGlowstickCounterVisible(boolean visible) {
        glowstickCounter.setVisible(visible);
    }

    public void setGlowstickCount(int count) {
        if (count <= 0) {
            glowstickCounter.setText("Glowsticks: —");
        } else {
            glowstickCounter.setText("Glowsticks: ∞");
        }
    }

    public void setGlowstickStatus(String text) {
        glowstickCounter.setText(text);
    }

    public void setNotePanelVisible(boolean visible) {
        notePanel.setVisible(visible);
    }

    public void setNotePanelText(String text) {
        if (text != null && !text.isEmpty()) {
            notePanel.setText(text);
        }
    }

    /**
     * Dock the clue/note panel so a 3D inspect prop can sit in screen center.
     * {@code bottom} = under the spinning box; otherwise centered (desk note).
     */
    public void setNotePanelDockBottom(boolean bottom) {
        if (bottom) {
            StackPane.setAlignment(notePanel, Pos.BOTTOM_CENTER);
            StackPane.setMargin(notePanel, new javafx.geometry.Insets(0, 0, 56, 0));
        } else {
            StackPane.setAlignment(notePanel, Pos.CENTER);
            StackPane.setMargin(notePanel, javafx.geometry.Insets.EMPTY);
        }
    }

    public void setIntroVisible(boolean visible) {
        introOverlay.setVisible(visible);
    }

    public void setGameOverVisible(boolean visible) {
        gameOverOverlay.setVisible(visible);
        if (visible) {
            crosshair.setVisible(false);
        }
    }

    public boolean isGameOverVisible() {
        return gameOverOverlay.isVisible();
    }

    public FilmReelOverlay getFilmReelOverlay() {
        return filmReel;
    }

    public void prepareAct4Finale() {
        notePanel.setVisible(false);
        act4Finale.prepare();
    }

    public void beginAct4FinaleReveal() {
        notePanel.setVisible(false);
        act4Finale.beginReveal();
    }

    public void tickAct4Finale(double deltaSec) {
        act4Finale.tick(deltaSec);
    }

    public boolean isAct4FinaleActive() {
        return act4Finale.isActive();
    }

    public boolean isAct4FinaleRetryVisible() {
        return act4Finale.isRetryVisible();
    }

    public void setPointerLockHintVisible(boolean visible) {
        boolean panelOpen = notePanel.isVisible()
                || combinationLock.isVisible()
                || filmReel.isPlaying()
                || act4Finale.isActive();
        if (!panelOpen) {
            crosshair.setText(visible ? "+" : "Click view to capture mouse (Esc to release)");
        } else {
            crosshair.setText("");
        }
    }

    private void styleCrosshair() {
        crosshair.setFont(Font.font("Consolas", FontWeight.BOLD, 22));
        crosshair.setTextFill(Color.web("#aaaaaa"));
        StackPane.setAlignment(crosshair, Pos.CENTER);
    }

    private void styleInteractHint() {
        interactHint.setFont(Font.font("Consolas", 14));
        interactHint.setTextFill(Color.web("#d4c4a8"));
        StackPane.setAlignment(interactHint, Pos.BOTTOM_CENTER);
        StackPane.setMargin(interactHint, new javafx.geometry.Insets(0, 0, 48, 0));
    }

    private void styleGlowstickCounter() {
        glowstickCounter.setFont(Font.font("Consolas", FontWeight.BOLD, 15));
        glowstickCounter.setTextFill(Color.web("#6ecf5a"));
        StackPane.setAlignment(glowstickCounter, Pos.TOP_RIGHT);
        StackPane.setMargin(glowstickCounter, new javafx.geometry.Insets(36, 42, 0, 0));
    }

    private void styleNotePanel() {
        notePanel.setFont(Font.font("Georgia", 18));
        notePanel.setTextFill(Color.web("#e8dcc8"));
        notePanel.setWrapText(true);
        notePanel.setMaxWidth(520);
        notePanel.setAlignment(Pos.CENTER);
        notePanel.setStyle(
                "-fx-background-color: rgba(8, 6, 12, 0.92);"
                        + " -fx-padding: 28 36;"
                        + " -fx-background-radius: 8;"
                        + " -fx-border-color: #4a4038;"
                        + " -fx-border-width: 1;"
                        + " -fx-border-radius: 8;");
        StackPane.setAlignment(notePanel, Pos.CENTER);
    }

    private void styleIntroOverlay() {
        // Chiller reads well as short display text (title/prompt) but gets hard to
        // read at paragraph length, so the body stays in a legible serif — just
        // italicized and letter-spaced for a more unsettling tone.
        introTitle.setFont(Font.font("Chiller", FontWeight.BOLD, 64));
        introTitle.setTextFill(Color.web("#9a1f1f"));
        introTitle.setStyle("-fx-letter-spacing: 3px;");

        introBody.setFont(Font.font("Georgia", javafx.scene.text.FontPosture.ITALIC, 19));
        introBody.setTextFill(Color.web("#c9c2b8"));
        introBody.setWrapText(true);
        introBody.setMaxWidth(640);
        introBody.setTextAlignment(TextAlignment.CENTER);
        introBody.setStyle("-fx-letter-spacing: 0.6px;");

        introPrompt.setFont(Font.font("Chiller", FontWeight.NORMAL, 30));
        introPrompt.setTextFill(Color.web("#8a8578"));

        introOverlay.setAlignment(Pos.CENTER);
        // Covers the whole view, not just a centered card, so it reads as a title/intro
        // screen rather than a small popup.
        introOverlay.setMaxHeight(Double.MAX_VALUE);
        introOverlay.setPrefWidth(Double.MAX_VALUE);
        introOverlay.setStyle("-fx-background-color: rgba(2, 2, 4, 0.94);");
        StackPane.setAlignment(introOverlay, Pos.CENTER);
    }

    private void styleGameOverOverlay() {
        gameOverTitle.setFont(Font.font("Chiller", FontWeight.BOLD, 72));
        gameOverTitle.setTextFill(Color.web("#9a1f1f"));
        gameOverTitle.setStyle("-fx-letter-spacing: 4px;");
        gameOverTitle.setAlignment(Pos.CENTER);
        gameOverTitle.setTextAlignment(TextAlignment.CENTER);
        gameOverTitle.setMaxWidth(Double.MAX_VALUE);

        gameOverPrompt.setFont(Font.font("Chiller", FontWeight.NORMAL, 30));
        gameOverPrompt.setTextFill(Color.web("#8a8578"));
        gameOverPrompt.setAlignment(Pos.CENTER);
        gameOverPrompt.setTextAlignment(TextAlignment.CENTER);

        gameOverOverlay.setAlignment(Pos.CENTER);
        gameOverOverlay.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        gameOverOverlay.setStyle("-fx-background-color: rgba(2, 2, 4, 0.96);");
        StackPane.setAlignment(gameOverOverlay, Pos.CENTER);
    }
}
