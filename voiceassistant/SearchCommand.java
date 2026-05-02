package com.voiceassistant.commands;

import java.awt.Desktop;
import java.net.URI;
import java.util.List;
import java.util.regex.Pattern;

/**
 * SearchCommand — handles web search requests.
 *
 * Matches: "search java", "google best laptops", "look up weather", "find tutorials"
 * Strips trigger phrases and filler words, then opens Google in the default browser.
 */
public class SearchCommand implements Command {

    // Ordered longest-first to avoid partial-phrase stripping errors
    private static final List<String> TRIGGER_PHRASES = List.of(
            "search for", "google for", "look up", "find information on",
            "find info on", "search", "google", "look for", "find"
    );

    private static final String GOOGLE_SEARCH_URL = "https://www.google.com/search?q=";

    @Override
    public boolean matches(String input) {
        return TRIGGER_PHRASES.stream().anyMatch(input::contains);
    }

    @Override
    public String execute(String input) {
        String query = extractQuery(input);
        if (query.isEmpty()) return "What would you like me to search for?";

        try {
            String encodedQuery = query.replace(" ", "+");
            URI searchUri = new URI(GOOGLE_SEARCH_URL + encodedQuery);
            Desktop.getDesktop().browse(searchUri);
            return "Searching Google for: \"" + query + "\"";
        } catch (Exception e) {
            return "Failed to open search: " + e.getMessage();
        }
    }

    private String extractQuery(String input) {
        String query = input;
        for (String trigger : TRIGGER_PHRASES) {
            if (query.contains(trigger)) {
                query = query.replaceFirst(Pattern.quote(trigger), "").trim();
                break;
            }
        }
        return removeFiller(query).trim();
    }

    private String removeFiller(String text) {
        List<String> fillers = List.of(
                "please", "can you", "could you", "for me",
                "right now", "quickly", "i want to", "i need to"
        );
        for (String filler : fillers) {
            text = text.replaceAll("(?i)\\b" + Pattern.quote(filler) + "\\b", "").trim();
        }
        return text;
    }
}