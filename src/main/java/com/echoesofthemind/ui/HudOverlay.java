package com.echoesofthemind.ui;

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
            "The spare key isn't here. Check the living room.\n(Press E to close)";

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
    private final Label notePanel = new Label(NOTE_TEXT);

    private final Label introTitle = new Label(INTRO_TITLE);
    private final Label introBody = new Label(INTRO_BODY);
    private final Label introPrompt = new Label(INTRO_PROMPT);
    private final VBox introOverlay = new VBox(28, introTitle, introBody, introPrompt);

    public HudOverlay() {
        // Let mouse clicks reach the 3D SubScene beneath this overlay
        root.setPickOnBounds(false);
        root.setMouseTransparent(true);

        styleCrosshair();
        styleInteractHint();
        styleNotePanel();
        styleIntroOverlay();
        root.getChildren().addAll(crosshair, interactHint, notePanel, introOverlay);
        notePanel.setVisible(false);
        interactHint.setVisible(false);
    }

    public StackPane getRoot() {
        return root;
    }

    public void setInteractHintVisible(boolean visible) {
        interactHint.setVisible(visible);
    }

    public void setInteractHintText(String text) {
        if (text != null && !text.isEmpty()) {
            interactHint.setText(text);
        }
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

    public void setPointerLockHintVisible(boolean visible) {
        boolean panelOpen = notePanel.isVisible();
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
}
