package com.voiceassistant.voice;

/** Callback interface for speech recognition events. */
public interface VoiceInputListener {
    void onSpeechRecognized(String text);
    void onStatusChanged(String status);
    void onError(String errorMessage);
}