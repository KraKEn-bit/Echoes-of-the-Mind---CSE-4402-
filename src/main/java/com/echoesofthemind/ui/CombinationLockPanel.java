package com.echoesofthemind.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

/**
 * Three-digit rotary lock UI for Box 2 (combination 315).
 * Keys: 0–9 append, Backspace clears, Enter submits, Esc closes.
 */
public class CombinationLockPanel {

    public interface Listener {
        void onSubmit(int code);

        void onCancel();
    }

    private static final int CODE_LENGTH = 3;

    private final VBox root = new VBox(14);
    private final Label title = new Label("Rotary Lock");
    private final Label digits = new Label("— — —");
    private final Label hint = new Label("Enter the time from the photograph.\n0–9 to dial · Esc to cancel");
    private final Label feedback = new Label("");

    private Listener listener;
    private final StringBuilder entry = new StringBuilder();

    public CombinationLockPanel() {
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 26));
        title.setTextFill(Color.web("#d4c4a8"));

        digits.setFont(Font.font("Consolas", FontWeight.BOLD, 42));
        digits.setTextFill(Color.web("#e8dcc8"));

        hint.setFont(Font.font("Georgia", 15));
        hint.setTextFill(Color.web("#9a9080"));
        hint.setWrapText(true);
        hint.setMaxWidth(360);

        feedback.setFont(Font.font("Consolas", 13));
        feedback.setTextFill(Color.web("#c45c5c"));

        root.setAlignment(Pos.CENTER);
        root.setMaxWidth(400);
        root.setStyle(
                "-fx-background-color: rgba(8, 6, 12, 0.94);"
                        + " -fx-padding: 32 40;"
                        + " -fx-background-radius: 8;"
                        + " -fx-border-color: #4a4038;"
                        + " -fx-border-width: 1;"
                        + " -fx-border-radius: 8;");
        root.getChildren().addAll(title, digits, hint, feedback);
        root.setVisible(false);
        root.setMouseTransparent(true);
    }

    public VBox getRoot() {
        return root;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void configure(String lockTitle, String lockHint) {
        title.setText(lockTitle);
        hint.setText(lockHint);
    }

    public void show() {
        entry.setLength(0);
        feedback.setText("");
        refreshDigits();
        root.setVisible(true);
    }

    public void hide() {
        root.setVisible(false);
        entry.setLength(0);
        feedback.setText("");
    }

    public boolean isVisible() {
        return root.isVisible();
    }

    public void appendDigit(int digit) {
        if (entry.length() >= CODE_LENGTH || digit < 0 || digit > 9) {
            return;
        }
        entry.append(digit);
        feedback.setText("");
        refreshDigits();
        if (entry.length() == CODE_LENGTH) {
            submit();
        }
    }

    public void backspace() {
        if (!entry.isEmpty()) {
            entry.deleteCharAt(entry.length() - 1);
            feedback.setText("");
            refreshDigits();
        }
    }

    public void submit() {
        if (entry.length() != CODE_LENGTH || listener == null) {
            return;
        }
        listener.onSubmit(Integer.parseInt(entry.toString()));
    }

    public void cancel() {
        hide();
        if (listener != null) {
            listener.onCancel();
        }
    }

    public void showWrongCode() {
        feedback.setText("The lock won't turn.");
        entry.setLength(0);
        refreshDigits();
    }

    private void refreshDigits() {
        if (entry.isEmpty()) {
            digits.setText("— — —");
            return;
        }
        StringBuilder display = new StringBuilder();
        for (int i = 0; i < CODE_LENGTH; i++) {
            if (i > 0) {
                display.append(' ');
            }
            display.append(i < entry.length() ? entry.charAt(i) : '—');
        }
        digits.setText(display.toString());
    }
}
