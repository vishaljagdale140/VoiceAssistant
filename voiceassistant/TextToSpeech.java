package com.voiceassistant.voice;

import java.util.concurrent.*;
import java.util.logging.Logger;

/**
 * TextToSpeech — converts response text to spoken audio.
 *
 * Windows : PowerShell + System.Speech.Synthesis.SpeechSynthesizer (no extra deps)
 * macOS   : built-in `say` command
 * Linux   : `espeak` (install with: sudo apt install espeak)
 *
 * All speech happens asynchronously on a dedicated TTS thread.
 * Does not block the calling thread.
 *
 * To integrate FreeTTS (better quality offline):
 *   Add freetts dependency to pom.xml, then replace speakInternal()
 *   with FreeTTS VoiceManager calls.
 */
public class TextToSpeech {

    private static final Logger  LOGGER     = Logger.getLogger(TextToSpeech.class.getName());
    private final ExecutorService executor   = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "TTS-Thread");
        t.setDaemon(true);
        return t;
    });
    private volatile boolean isSpeaking = false;

    /** Speaks text asynchronously. Does not block. */
    public void speak(String text) {
        if (text == null || text.isBlank()) return;
        // Strip emoji/non-ASCII for cleaner speech
        String clean = text.replaceAll("[^\\x00-\\x7F]", "").replaceAll("\\s+", " ").trim();
        if (clean.isEmpty()) return;
        executor.submit(() -> speakInternal(clean));
    }

    private void speakInternal(String text) {
        isSpeaking = true;
        LOGGER.info("[TTS] " + text.substring(0, Math.min(60, text.length())));
        try {
            String os = System.getProperty("os.name").toLowerCase();
            if (os.contains("win"))      speakWindows(text);
            else if (os.contains("mac")) speakMac(text);
            else                         speakLinux(text);
        } catch (Exception e) {
            LOGGER.warning("TTS error: " + e.getMessage());
        } finally {
            isSpeaking = false;
        }
    }

    /** Windows: PowerShell SAPI — zero external dependencies. */
    private void speakWindows(String text) throws Exception {
        String escaped = text.replace("'", "''");
        String[] cmd = {
                "powershell", "-Command",
                "Add-Type -AssemblyName System.Speech; " +
                        "(New-Object System.Speech.Synthesis.SpeechSynthesizer).Speak('" + escaped + "')"
        };
        Process p = new ProcessBuilder(cmd).start();
        p.waitFor(20, TimeUnit.SECONDS);
    }

    /** macOS: built-in `say` command. */
    private void speakMac(String text) throws Exception {
        Process p = new ProcessBuilder("say", text).start();
        p.waitFor(20, TimeUnit.SECONDS);
    }

    /** Linux: espeak (sudo apt install espeak). */
    private void speakLinux(String text) throws Exception {
        Process p = new ProcessBuilder("espeak", text).start();
        p.waitFor(20, TimeUnit.SECONDS);
    }

    public boolean isSpeaking() { return isSpeaking; }
    public void stop()          { isSpeaking = false; }

    public void shutdown() {
        isSpeaking = false;
        executor.shutdownNow();
    }
}