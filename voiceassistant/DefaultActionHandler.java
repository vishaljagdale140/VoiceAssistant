package com.voiceassistant.actions;

import com.voiceassistant.intent.Intent;
import com.voiceassistant.intent.ParsedInput;

import java.util.List;

/**
 * DefaultActionHandler — catch-all for UNKNOWN intent.
 * Handles greetings, help, thanks, goodbye, and generic fallback.
 * Always registered last in ActionRouter.
 */
public class DefaultActionHandler implements ActionHandler {

    @Override
    public boolean canHandle(Intent intent) { return intent == Intent.UNKNOWN; }

    @Override
    public ActionResult execute(ParsedInput input) {
        String r = input.getRawInput().toLowerCase();

        if (contains(r, "hello","hi","hey","howdy","good morning","good afternoon"))
            return ActionResult.ok("Hello! I'm your Voice Assistant. Say \"help\" for what I can do.");

        if (contains(r, "help","what can you do","commands","capabilities"))
            return ActionResult.ok(helpText());

        if (contains(r, "thank you","thanks","thx","thank u"))
            return ActionResult.ok("You're welcome! Anything else I can help with?");

        if (contains(r, "bye","goodbye","see you","exit","quit"))
            return ActionResult.ok("Goodbye! Have a wonderful day!");

        return ActionResult.ok(
                "I didn't understand: \"" + input.getRawInput() + "\"\n"
                        + "Try: \"open chrome\", \"search Java tutorials\",\n"
                        + "\"open notepad and write hello world\", or say \"help\".");
    }

    private boolean contains(String text, String... keywords) {
        return List.of(keywords).stream().anyMatch(text::contains);
    }

    private String helpText() {
        return """
               Here's what I can do:

               🖥  Open apps      — "open chrome", "launch vs code", "start telegram"
               🔍  Search web     — "search Java tutorials", "google best laptops"
               ✍️  Write text     — "open notepad and write hello world"
               📁  Open folders   — "open downloads folder", "show desktop"
               💬  Send message   — "send message to Alex saying hello"
               🕐  Time & date    — "what time is it", "what is today's date"

               Chain commands with 'and':
               "open chrome and search java tutorials"
               "open notepad and write my shopping list"
               """;
    }
}