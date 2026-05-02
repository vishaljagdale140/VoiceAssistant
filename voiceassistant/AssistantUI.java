package com.voiceassistant.ui;

import com.voiceassistant.core.AssistantEngine;
import com.voiceassistant.voice.SpeechRecognizer;
import com.voiceassistant.voice.VoiceInputListener;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.*;
import javafx.stage.Stage;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * AssistantUI — full JavaFX chat interface.
 *
 * Layout:
 * ┌─────────────────────────────────────────┐
 * │              HEADER BAR                 │
 * ├─────────────────────────────────────────┤
 * │                                         │
 * │     ScrollPane → VBox (chat bubbles)    │
 * │                                         │
 * ├─────────────────────────────────────────┤
 * │  [🎙 Mic]  [  TextField  ]  [ Send ▶ ] │
 * └─────────────────────────────────────────┘
 *
 * Threading model:
 *   FX Thread           → captures input, updates UI nodes
 *   AssistantEngine pool → NLP + action execution
 *   Platform.runLater() → bridges results back to FX thread
 *   TTS Thread          → speaks response (separate from above)
 *   STT Thread          → mic listening (SpeechRecognizer)
 */
public class AssistantUI extends Application implements VoiceInputListener {

    // ── Color palette ─────────────────────────────────────────────────────────
    private static final String C_BG          = "#0d0f18";
    private static final String C_PANEL       = "#13162a";
    private static final String C_SURFACE     = "#1a1e35";
    private static final String C_BORDER      = "#252844";
    private static final String C_ACCENT      = "#5b8af7";
    private static final String C_ACCENT_HOV  = "#7aa3ff";
    private static final String C_MIC_OFF     = "#2a2d45";
    private static final String C_MIC_ON      = "#e05c6a";
    private static final String C_MIC_ON_HOV  = "#f07080";
    private static final String C_USER_BUBBLE = "#1e3a6e";
    private static final String C_BOT_BUBBLE  = "#161929";
    private static final String C_TEXT        = "#dde3f5";
    private static final String C_MUTED       = "#6b7299";
    private static final String C_TIME        = "#4a5280";
    private static final String C_SUCCESS     = "#3ec97e";

    // ── Backend ────────────────────────────────────────────────────────────────
    private AssistantEngine  engine;
    private SpeechRecognizer recognizer;

    // ── UI nodes ───────────────────────────────────────────────────────────────
    private VBox       chatBox;
    private ScrollPane scrollPane;
    private TextField  inputField;
    private Button     sendButton;
    private Button     micButton;
    private Label      statusLabel;

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("h:mm a");

    // ── Application lifecycle ──────────────────────────────────────────────────

    @Override
    public void start(Stage stage) {
        engine     = AssistantEngine.getInstance();
        recognizer = new SpeechRecognizer(this);

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color:" + C_BG + ";");
        root.setTop(buildHeader());
        root.setCenter(buildChatArea());
        root.setBottom(buildInputRow());

        Scene scene = new Scene(root, 820, 600);
        scene.setFill(Color.web(C_BG));
        stage.setTitle("Voice Assistant");
        stage.setScene(scene);
        stage.setMinWidth(520);
        stage.setMinHeight(420);
        stage.show();

        appendBotMessage("Hello! I'm your Voice Assistant 🤖\n"
                + "Type a command below or press 🎙 to speak.\n"
                + "Say \"help\" to see everything I can do.");
        inputField.requestFocus();
    }

    @Override
    public void stop() {
        if (recognizer != null) recognizer.shutdown();
        if (engine     != null) engine.shutdown();
    }

    // ── Layout builders ────────────────────────────────────────────────────────

    private HBox buildHeader() {
        // Online indicator dot
        Label dot = new Label("●");
        dot.setStyle("-fx-text-fill:#3ec97e; -fx-font-size:10px;");

        Label title = new Label("  Voice Assistant");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        title.setStyle("-fx-text-fill:" + C_TEXT + ";");

        Label sub = new Label("  AI-Powered · Command Pattern · Multithreaded");
        sub.setFont(Font.font("Segoe UI", 11));
        sub.setStyle("-fx-text-fill:" + C_MUTED + ";");

        // Right side: status label
        statusLabel = new Label("Ready");
        statusLabel.setFont(Font.font("Segoe UI", 11));
        statusLabel.setStyle("-fx-text-fill:" + C_SUCCESS + ";");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(dot, title, sub, spacer, statusLabel);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(16, 24, 16, 24));
        header.setStyle(
                "-fx-background-color:" + C_PANEL + ";" +
                        "-fx-border-color:" + C_BORDER + ";-fx-border-width:0 0 1 0;");
        return header;
    }

    /**
     * Chat area: ScrollPane containing a VBox of message bubbles.
     * Auto-scrolls to bottom when new messages are added.
     */
    private ScrollPane buildChatArea() {
        chatBox = new VBox(12);
        chatBox.setPadding(new Insets(20, 24, 20, 24));
        chatBox.setFillWidth(true);
        chatBox.setStyle("-fx-background-color:" + C_BG + ";");

        scrollPane = new ScrollPane(chatBox);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setStyle(
                "-fx-background-color:" + C_BG + ";-fx-background:" + C_BG + ";" +
                        "-fx-border-color:transparent;");

        // Auto-scroll to bottom when chat content grows
        chatBox.heightProperty().addListener((obs, o, n) -> scrollPane.setVvalue(1.0));
        return scrollPane;
    }

    /**
     * Bottom input row:
     *   [🎙 Mic button]  [TextField]  [Send button]
     */
    private HBox buildInputRow() {
        // ── Mic button ─────────────────────────────────────────────────────
        micButton = new Button("🎙");
        micButton.setFont(Font.font(16));
        micButton.setPrefSize(46, 46);
        micButton.setStyle(micStyle(false));
        micButton.setOnMouseEntered(e -> {
            if (!recognizer.isListening())
                micButton.setStyle(micStyle(false).replace(C_MIC_OFF, "#2e3255"));
        });
        micButton.setOnMouseExited(e -> {
            if (!recognizer.isListening())
                micButton.setStyle(micStyle(false));
        });
        micButton.setOnAction(e -> handleMicToggle());
        Tooltip.install(micButton, new Tooltip("Click to speak (simulated STT)"));

        // ── Text input ─────────────────────────────────────────────────────
        inputField = new TextField();
        inputField.setPromptText("Type a command or question…");
        inputField.setFont(Font.font("Segoe UI", 14));
        inputField.setPrefHeight(46);
        inputField.setStyle(
                "-fx-background-color:" + C_SURFACE + ";" +
                        "-fx-text-fill:" + C_TEXT + ";" +
                        "-fx-prompt-text-fill:" + C_MUTED + ";" +
                        "-fx-border-color:" + C_BORDER + ";" +
                        "-fx-border-radius:10;-fx-background-radius:10;" +
                        "-fx-padding:0 14 0 14;");
        HBox.setHgrow(inputField, Priority.ALWAYS);
        inputField.setOnKeyPressed(e -> { if (e.getCode() == KeyCode.ENTER) handleSend(); });

        // ── Send button ────────────────────────────────────────────────────
        sendButton = new Button("Send  ▶");
        sendButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        sendButton.setPrefHeight(46);
        sendButton.setStyle(sendStyle(C_ACCENT));
        sendButton.setOnMouseEntered(e -> sendButton.setStyle(sendStyle(C_ACCENT_HOV)));
        sendButton.setOnMouseExited(e  -> sendButton.setStyle(sendStyle(C_ACCENT)));
        sendButton.setOnAction(e -> handleSend());

        HBox row = new HBox(10, micButton, inputField, sendButton);
        row.setPadding(new Insets(14, 20, 14, 20));
        row.setAlignment(Pos.CENTER);
        row.setStyle(
                "-fx-background-color:" + C_PANEL + ";" +
                        "-fx-border-color:" + C_BORDER + ";-fx-border-width:1 0 0 0;");
        return row;
    }

    // ── Send / threading logic ─────────────────────────────────────────────────

    /**
     * Called on FX thread when user presses Send or Enter.
     *
     * Threading flow:
     *  1. Capture text + show user bubble     → FX thread
     *  2. Show "thinking" indicator           → FX thread
     *  3. Disable inputs                      → FX thread
     *  4. engine.processAsync() submits work  → worker thread
     *       NLPParser.parse()                 → worker thread
     *       ActionRouter.route()              → worker thread (may open apps, Robot, etc.)
     *       TextToSpeech.speak()              → TTS thread (non-blocking)
     *  5. Platform.runLater()                 → back to FX thread
     *       Remove "thinking", add bot bubble → FX thread
     *       Re-enable inputs                  → FX thread
     */
    private void handleSend() {
        String text = inputField.getText().trim();
        if (text.isEmpty()) return;

        appendUserMessage(text);
        inputField.clear();

        HBox thinkingRow = appendThinking();
        setInputsEnabled(false);
        setStatus("Processing...", C_ACCENT);

        engine.processAsync(text, response ->
                Platform.runLater(() -> {
                    chatBox.getChildren().remove(thinkingRow);
                    appendBotMessage(response);
                    setInputsEnabled(true);
                    setStatus("Ready", C_SUCCESS);
                    inputField.requestFocus();
                })
        );
    }

    // ── Mic / STT ──────────────────────────────────────────────────────────────

    /**
     * Toggles the mic on/off.
     * SpeechRecognizer callbacks (VoiceInputListener) are called on the STT thread
     * so we use Platform.runLater() inside each callback to touch UI nodes safely.
     */
    private void handleMicToggle() {
        if (recognizer.isListening()) {
            recognizer.stopListening();
            micButton.setStyle(micStyle(false));
            micButton.setText("🎙");
        } else {
            recognizer.startListening();
            micButton.setStyle(micStyle(true));
            micButton.setText("⏹");
            setStatus("Listening...", C_MIC_ON);
        }
    }

    // ── VoiceInputListener callbacks (called on STT thread) ───────────────────

    @Override
    public void onSpeechRecognized(String text) {
        // STT thread → must use Platform.runLater() to touch UI
        Platform.runLater(() -> {
            micButton.setStyle(micStyle(false));
            micButton.setText("🎙");
            inputField.setText(text);          // Put recognised text in field
            handleSend();                      // Auto-send
        });
    }

    @Override
    public void onStatusChanged(String status) {
        Platform.runLater(() -> setStatus(status, C_ACCENT));
    }

    @Override
    public void onError(String errorMessage) {
        Platform.runLater(() -> {
            appendBotMessage("🎙 Voice error: " + errorMessage);
            micButton.setStyle(micStyle(false));
            micButton.setText("🎙");
            setStatus("Ready", C_SUCCESS);
        });
    }

    // ── Message bubble builders ────────────────────────────────────────────────

    /**
     * Right-aligned blue user bubble.
     *   ┌──────────────────────────────────┐
     *   │ 12:34 PM    You:  open chrome   │
     *   └──────────────────────────────────┘  (right-aligned)
     */
    private void appendUserMessage(String text) {
        Label time = makeTimeLabel();

        Label msg = new Label(text);
        msg.setWrapText(true);
        msg.setMaxWidth(540);
        msg.setFont(Font.font("Segoe UI", 14));
        msg.setStyle(
                "-fx-background-color:" + C_USER_BUBBLE + ";" +
                        "-fx-text-fill:" + C_TEXT + ";" +
                        "-fx-background-radius:18 4 18 18;" +
                        "-fx-padding:10 16 10 16;");

        VBox bubble = new VBox(3, time, msg);
        bubble.setAlignment(Pos.TOP_RIGHT);

        HBox row = new HBox(bubble);
        row.setAlignment(Pos.CENTER_RIGHT);
        chatBox.getChildren().add(row);
    }

    /**
     * Left-aligned dark assistant bubble.
     *   ┌──────────────────────────────────────┐
     *   │ 🤖  12:34 PM                         │
     *   │ Opening Google Chrome...             │
     *   └──────────────────────────────────────┘  (left-aligned)
     */
    private void appendBotMessage(String text) {
        Label header = new Label("🤖  " + LocalTime.now().format(TIME_FMT));
        header.setFont(Font.font("Segoe UI", 11));
        header.setStyle("-fx-text-fill:" + C_MUTED + ";");

        Label msg = new Label(text);
        msg.setWrapText(true);
        msg.setMaxWidth(580);
        msg.setFont(Font.font("Segoe UI", 14));
        msg.setStyle("-fx-text-fill:" + C_TEXT + ";");

        VBox bubble = new VBox(5, header, msg);
        bubble.setStyle(
                "-fx-background-color:" + C_BOT_BUBBLE + ";" +
                        "-fx-background-radius:4 18 18 18;" +
                        "-fx-border-color:" + C_BORDER + ";-fx-border-radius:4 18 18 18;" +
                        "-fx-padding:12 16 12 16;");
        bubble.setMaxWidth(620);

        HBox row = new HBox(bubble);
        row.setAlignment(Pos.CENTER_LEFT);
        chatBox.getChildren().add(row);
    }

    /**
     * Thinking indicator — shown while the worker thread is running.
     * Returns the HBox row so it can be removed when the response arrives.
     */
    private HBox appendThinking() {
        Label spinner = new Label("⏳  Thinking…");
        spinner.setFont(Font.font("Segoe UI", 13));
        spinner.setStyle(
                "-fx-text-fill:" + C_MUTED + ";" +
                        "-fx-background-color:" + C_BOT_BUBBLE + ";" +
                        "-fx-background-radius:4 18 18 18;" +
                        "-fx-border-color:" + C_BORDER + ";-fx-border-radius:4 18 18 18;" +
                        "-fx-padding:10 16 10 16;");

        HBox row = new HBox(spinner);
        row.setAlignment(Pos.CENTER_LEFT);
        chatBox.getChildren().add(row);
        return row;    // Caller removes this row when response arrives
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private Label makeTimeLabel() {
        Label l = new Label(LocalTime.now().format(TIME_FMT));
        l.setFont(Font.font("Segoe UI", 10));
        l.setStyle("-fx-text-fill:" + C_TIME + ";");
        return l;
    }

    private void setInputsEnabled(boolean enabled) {
        inputField.setDisable(!enabled);
        sendButton.setDisable(!enabled);
        micButton.setDisable(!enabled);
    }

    private void setStatus(String text, String color) {
        if (statusLabel != null) {
            statusLabel.setText(text);
            statusLabel.setStyle("-fx-text-fill:" + color + ";");
        }
    }

    private String micStyle(boolean active) {
        String bg  = active ? C_MIC_ON    : C_MIC_OFF;
        return "-fx-background-color:" + bg + ";" +
                "-fx-text-fill:" + C_TEXT + ";" +
                "-fx-background-radius:23;" +
                "-fx-cursor:hand;" +
                "-fx-font-size:16px;";
    }

    private String sendStyle(String bg) {
        return "-fx-background-color:" + bg + ";" +
                "-fx-text-fill:white;" +
                "-fx-background-radius:10;" +
                "-fx-padding:0 22 0 22;" +
                "-fx-cursor:hand;";
    }
}