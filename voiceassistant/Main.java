package com.voiceassistant;

import com.voiceassistant.ui.AssistantUI;
import javafx.application.Application;

/**
 * Main — application entry point.
 *
 * A separate launcher class is required when running without the module-path
 * because JavaFX Application subclasses cannot be the main class in a fat JAR.
 *
 * In IntelliJ:
 *   Run → Edit Configurations → Main class = com.voiceassistant.Main
 *   Add VM option: --add-opens javafx.graphics/com.sun.javafx.application=ALL-UNNAMED
 *
 * Or run from terminal:
 *   mvn javafx:run
 */
public class Main {
    public static void main(String[] args) {
        Application.launch(AssistantUI.class, args);
    }
}