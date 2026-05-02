package com.voiceassistant.commands;

import java.util.List;

/**
 * DefaultCommand — catch-all fallback. Always registered last.
 * matches() always returns true — it handles anything no other command claimed.
 * Also provides friendly responses for greetings, help, thanks, and goodbye.
 */
public class DefaultCommand implements Command {

    @Override
    public boolean matches(String input) {
        return true; // Intentional catch-all
    }

    @Override
    public String execute(String input) {
        if (isGreeting(input))    return "Hello! I'm your Voice Assistant. How can I help you?";
        if (isHelpRequest(input)) return buildHelpMessage();
        if (isThanks(input))      return "You're welcome! Let me know if there's anything else.";
        if (isGoodbye(input))     return "Goodbye! Have a great day!";

        return "I didn't quite understand that. Say \"help\" to see what I can do.";
    }

    private boolean isGreeting(String input) {
        return List.of("hello", "hi", "hey", "howdy", "good morning", "good afternoon")
                .stream().anyMatch(input::contains);
    }

    private boolean isHelpRequest(String input) {
        return List.of("help", "what can you do", "commands", "capabilities")
                .stream().anyMatch(input::contains);
    }

    private boolean isThanks(String input) {
        return List.of("thank you", "thanks", "thank u", "thx")
                .stream().anyMatch(input::contains);
    }

    private boolean isGoodbye(String input) {
        return List.of("bye", "goodbye", "see you", "exit", "quit")
                .stream().anyMatch(input::contains);
    }

    private String buildHelpMessage() {
        return """
               Here's what I can do:
               🖥  Open Apps   — "open chrome", "launch calculator"
               🔍  Web Search  — "search Java tutorials", "google best laptops"
               🕐  Time/Date   — "what time is it?", "what's today's date?"
               💬  Chat        — "hello", "help", "thank you", "bye"
               """;
    }
}