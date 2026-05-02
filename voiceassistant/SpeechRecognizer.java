package com.voiceassistant.voice;

import java.util.concurrent.*;
import java.util.logging.Logger;

/**
 * SpeechRecognizer — Speech-to-Text component.
 *
 * ── HOW TO ENABLE REAL STT (CMU Sphinx4) ────────────────────────────────────
 * 1. Add to pom.xml:
 *      <dependency>
 *        <groupId>edu.cmu.sphinx</groupId>
 *        <artifactId>sphinx4-core</artifactId>
 *        <version>5prealpha</version>
 *      </dependency>
 *      <dependency>
 *        <groupId>edu.cmu.sphinx</groupId>
 *        <artifactId>sphinx4-data</artifactId>
 *        <version>5prealpha</version>
 *      </dependency>
 *
 * 2. Replace recognitionLoop() body with:
 *      Configuration cfg = new Configuration();
 *      cfg.setAcousticModelPath("resource:/edu/cmu/sphinx/models/en-us/en-us");
 *      cfg.setDictionaryPath("resource:/edu/cmu/sphinx/models/en-us/cmudict-en-us.dict");
 *      cfg.setLanguageModelPath("resource:/edu/cmu/sphinx/models/en-us/en-us.lm.bin");
 *      LiveSpeechRecognizer rec = new LiveSpeechRecognizer(cfg);
 *      rec.startRecognition(true);
 *      String utt;
 *      while (isListening && (utt = rec.getResult().getHypothesis()) != null) {
 *          if (!utt.isBlank()) listener.onSpeechRecognized(utt);
 *      }
 *      rec.stopRecognition();
 * ────────────────────────────────────────────────────────────────────────────
 *
 * Current mode: SIMULATION — fires test phrases on each startListening() call.
 * The JavaFX text input is the primary input path; voice is a bonus once Sphinx4 is wired.
 */
public class SpeechRecognizer {

    private static final Logger    LOGGER = Logger.getLogger(SpeechRecognizer.class.getName());
    private final VoiceInputListener listener;
    private volatile boolean         isListening = false;
    private final ExecutorService    executor;

    private final String[] SIMULATED = {
            "open chrome and search java tutorials",
            "what time is it",
            "open notepad and write hello world this is a test message",
            "open downloads folder",
            "open vs code",
            "search for python documentation",
            "open calculator"
    };
    private int idx = 0;

    public SpeechRecognizer(VoiceInputListener listener) {
        this.listener = listener;
        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "STT-Thread");
            t.setDaemon(true);
            return t;
        });
    }

    /** Start a listening session (simulated: fires after 3-second "recording window"). */
    public void startListening() {
        if (isListening) return;
        isListening = true;
        executor.submit(this::recognitionLoop);
    }

    public void stopListening()   { isListening = false; }
    public boolean isListening()  { return isListening; }

    private void recognitionLoop() {
        listener.onStatusChanged("🎙 Listening...");
        LOGGER.info("STT session started (simulation)");
        try {
            Thread.sleep(3000);          // Simulate recording window
            if (!isListening) return;
            listener.onStatusChanged("⚙ Processing...");
            Thread.sleep(400);

            String phrase = SIMULATED[idx % SIMULATED.length];
            idx++;
            LOGGER.info("Simulated recognition: \"" + phrase + "\"");
            listener.onSpeechRecognized(phrase);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            isListening = false;
            listener.onStatusChanged("Ready");
        }
    }

    public void shutdown() {
        isListening = false;
        executor.shutdownNow();
    }
}