package com.voiceassistant.core;

import com.voiceassistant.actions.ActionRouter;
import com.voiceassistant.intent.ParsedInput;
import com.voiceassistant.nlp.NLPParser;
import com.voiceassistant.voice.TextToSpeech;

import java.util.concurrent.*;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * AssistantEngine — master singleton orchestrator.
 *
 * Wires together:
 *   NLPParser    → parses raw input into ParsedInput
 *   ActionRouter → routes ParsedInput → ActionHandler → executes
 *   TextToSpeech → speaks the response
 *
 * Threading model:
 *   processAsync(input, onResult) submits everything to a 4-thread pool.
 *   The caller provides a Consumer<String> onResult callback.
 *   JavaFX callers must wrap onResult in Platform.runLater().
 *
 * Usage:
 *   AssistantEngine engine = AssistantEngine.getInstance();
 *   engine.processAsync("open chrome and search java", response ->
 *       Platform.runLater(() -> chatPanel.addBotMessage(response)));
 */
public class AssistantEngine {

    private static final Logger LOGGER = Logger.getLogger(AssistantEngine.class.getName());

    private static AssistantEngine instance;

    private final NLPParser      parser   = new NLPParser();
    private final ActionRouter   router   = new ActionRouter();
    private final TextToSpeech   tts      = new TextToSpeech();

    private final ExecutorService executor = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r);
        t.setDaemon(true);
        t.setName("VA-Worker-" + t.getId());
        t.setUncaughtExceptionHandler((th, ex) ->
                LOGGER.log(Level.SEVERE, "Uncaught in " + th.getName(), ex));
        return t;
    });

    private AssistantEngine() {}

    public static synchronized AssistantEngine getInstance() {
        if (instance == null) instance = new AssistantEngine();
        return instance;
    }

    // ── Public API ────────────────────────────────────────────────────────────

    /**
     * Processes raw user input asynchronously.
     *
     * Flow (on worker thread):
     *   rawInput → NLPParser.parse() → ParsedInput
     *            → ActionRouter.route() → response string
     *            → TextToSpeech.speak(response)
     *            → onResult.accept(response)   ← called on worker thread
     *
     * @param rawInput  the user's text or transcribed speech
     * @param onResult  callback with the response string; wrap in Platform.runLater() for JavaFX
     */
    public void processAsync(String rawInput, Consumer<String> onResult) {
        if (rawInput == null || rawInput.isBlank()) {
            onResult.accept("Please say or type a command.");
            return;
        }

        executor.submit(() -> {
            try {
                LOGGER.info("Processing: \"" + rawInput + "\"");

                // Stage 1: parse
                ParsedInput parsed = parser.parse(rawInput);
                LOGGER.info("Parsed: " + parsed);

                // Stage 2: route + execute
                String response = router.route(parsed);
                LOGGER.info("Response: " + response);

                // Stage 3: speak (async on TTS thread — doesn't block this callback)
                tts.speak(response);

                // Stage 4: deliver response to caller (UI)
                onResult.accept(response);

            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Engine error for input: " + rawInput, e);
                String err = "Something went wrong: " + e.getMessage();
                tts.speak(err);
                onResult.accept(err);
            }
        });
    }

    /**
     * Synchronous version — blocks until processing completes.
     * Do NOT call on the JavaFX Application Thread.
     */
    public String processSync(String rawInput) throws ExecutionException, InterruptedException {
        if (rawInput == null || rawInput.isBlank()) return "Please enter a command.";
        Future<String> f = executor.submit(() -> {
            ParsedInput parsed = parser.parse(rawInput);
            String response    = router.route(parsed);
            tts.speak(response);
            return response;
        });
        return f.get();
    }

    /** Speaks text directly without processing a command. Used for system messages. */
    public void speak(String text) {
        tts.speak(text);
    }

    /** Graceful shutdown. Call from Application.stop(). */
    public void shutdown() {
        tts.shutdown();
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS))
                executor.shutdownNow();
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        LOGGER.info("AssistantEngine shut down.");
    }
}