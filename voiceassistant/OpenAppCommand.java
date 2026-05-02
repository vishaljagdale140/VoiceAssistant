package com.voiceassistant.commands;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * OpenAppCommand — handles requests to launch applications.
 *
 * Matches: "open chrome", "please launch calculator", "start notepad", "run explorer"
 * Uses a trigger-verb check + app alias map for flexible natural language matching.
 */
public class OpenAppCommand implements Command {

    private static final List<String> TRIGGER_VERBS = List.of(
            "open", "launch", "start", "run", "execute"
    );

    // Maps natural language aliases → OS executable commands (Windows-based)
    private static final Map<String, String> APP_MAP = new HashMap<>();

    static {
        APP_MAP.put("chrome",           "chrome");
        APP_MAP.put("google",           "chrome");
        APP_MAP.put("google chrome",    "chrome");
        APP_MAP.put("firefox",          "firefox");
        APP_MAP.put("edge",             "msedge");
        APP_MAP.put("browser",          "chrome");
        APP_MAP.put("calculator",       "calc");
        APP_MAP.put("calc",             "calc");
        APP_MAP.put("notepad",          "notepad");
        APP_MAP.put("notes",            "notepad");
        APP_MAP.put("paint",            "mspaint");
        APP_MAP.put("file explorer",    "explorer");
        APP_MAP.put("explorer",         "explorer");
        APP_MAP.put("cmd",              "cmd");
        APP_MAP.put("command prompt",   "cmd");
        APP_MAP.put("terminal",         "cmd");
        APP_MAP.put("task manager",     "taskmgr");
    }

    @Override
    public boolean matches(String input) {
        boolean hasTrigger = TRIGGER_VERBS.stream().anyMatch(input::contains);
        if (!hasTrigger) return false;
        return APP_MAP.keySet().stream().anyMatch(input::contains);
    }

    @Override
    public String execute(String input) {
        String matchedAlias = APP_MAP.keySet().stream()
                .filter(input::contains)
                .findFirst()
                .orElse(null);

        if (matchedAlias == null) return "Sorry, I couldn't identify which app to open.";

        String command = APP_MAP.get(matchedAlias);
        try {
            Runtime.getRuntime().exec(command);
            return "Opening " + capitalize(matchedAlias) + "...";
        } catch (IOException e) {
            return "Failed to open " + matchedAlias + ": " + e.getMessage();
        }
    }

    private String capitalize(String text) {
        String[] words = text.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            if (!word.isEmpty()) {
                sb.append(Character.toUpperCase(word.charAt(0)))
                        .append(word.substring(1)).append(" ");
            }
        }
        return sb.toString().trim();
    }
}
