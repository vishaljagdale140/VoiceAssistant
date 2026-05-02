package com.voiceassistant.nlp;

import com.voiceassistant.intent.Intent;
import com.voiceassistant.intent.ParsedInput;
import com.voiceassistant.system.AppRegistry;

import java.util.*;
import java.util.logging.Logger;
import java.util.regex.*;

/**
 * NLPParser — 3-stage natural language pipeline.
 *
 * Stage 1 NORMALIZE  : lowercase, strip punctuation, expand contractions
 * Stage 2 RESOLVE    : split compound clauses, score keywords → Intent per clause
 * Stage 3 EXTRACT    : pull APP / QUERY / TEXT / PATH / CONTACT entities
 *
 * Compound example:
 *   "open chrome and search java tutorials"
 *   → clause 1: OPEN_APP   + APP="chrome"
 *   → clause 2: SEARCH_WEB + QUERY="java tutorials"
 *   → ParsedInput{ COMPOUND, [OPEN_APP,SEARCH_WEB], {APP,QUERY} }
 */
public class NLPParser {

    private static final Logger LOGGER = Logger.getLogger(NLPParser.class.getName());
    private final AppRegistry   appRegistry = AppRegistry.getInstance();

    // ── Compound split pattern ────────────────────────────────────────────────
    private static final Pattern COMPOUND_SPLIT = Pattern.compile(
            "\\b(and then|and also|then|and)\\b", Pattern.CASE_INSENSITIVE);

    // ── Intent keyword weights ────────────────────────────────────────────────
    // Map: Intent → (keyword → weight). Higher weight = stronger signal.
    private static final Map<Intent, Map<String, Integer>> KW = new LinkedHashMap<>();
    static {
        KW.put(Intent.OPEN_APP, map(
                "open",10, "launch",10, "start",8, "run",7, "execute",7, "load",6));

        KW.put(Intent.SEARCH_WEB, map(
                "search for",12, "google for",12, "look up",11,
                "search",9, "google",9, "find",7, "browse",6, "query",6));

        KW.put(Intent.WRITE_TEXT, map(
                "write",10, "type",10, "note down",9, "note",8, "input",7, "say",5));

        KW.put(Intent.OPEN_FOLDER, map(
                "open folder",12, "open directory",12, "show folder",11,
                "navigate to",10, "browse to",10, "folder",6, "directory",6));

        KW.put(Intent.OPEN_FILE, map(
                "open file",12, "open the file",11, "open project",10, "read file",10));

        KW.put(Intent.SEND_MESSAGE, map(
                "send message",12, "send a message",12, "message",10, "send",8, "text",7, "dm",6));

        KW.put(Intent.TELL_TIME, map(
                "what time",12, "current time",11, "what is the time",12,
                "what day",11, "today's date",11, "what date",11, "time",6, "date",6));
    }

    // ── Entity regex patterns ─────────────────────────────────────────────────
    private static final Pattern PAT_TEXT    = Pattern.compile(
            "(?:write|type|note down|note|input|saying|say)\\s+(.+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern PAT_QUERY   = Pattern.compile(
            "(?:search for|google for|look up|search|google|find|browse for|query)\\s+(.+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern PAT_ABS_PATH= Pattern.compile(
            "([A-Za-z]:\\\\[^\\s]+|/[^\\s]+)");
    private static final Pattern PAT_CONTACT = Pattern.compile(
            "(?:to|message|dm|text)\\s+([A-Z][a-z]+(?:\\s+[A-Z][a-z]+)?)", Pattern.CASE_INSENSITIVE);

    private static final String[] SPECIAL_FOLDERS = {
            "desktop","downloads","documents","pictures","music","videos","home","docs"
    };

    // ── Public API ────────────────────────────────────────────────────────────

    public ParsedInput parse(String rawInput) {
        if (rawInput == null || rawInput.isBlank())
            return new ParsedInput(Intent.UNKNOWN, Map.of(), rawInput);

        String norm    = normalize(rawInput);
        List<String> clauses = splitClauses(norm);

        return clauses.size() == 1
                ? parseSingle(clauses.get(0), rawInput)
                : parseCompound(clauses, rawInput);
    }

    // ── Stage 1: Normalize ────────────────────────────────────────────────────

    private String normalize(String raw) {
        String s = raw.toLowerCase().trim()
                .replace("can't","cannot").replace("won't","will not")
                .replace("i'd","i would").replace("what's","what is")
                .replace("it's","it is").replace("i'll","i will");
        s = s.replaceAll("[?!.,;:]+$", "").replaceAll("\\s{2,}", " ").trim();
        return s;
    }

    // ── Stage 2: Clause splitting ─────────────────────────────────────────────

    /**
     * Splits on "and / and then / then" unless "and" appears after a write/search
     * trigger (meaning it's part of the content, not a command separator).
     */
    private List<String> splitClauses(String input) {
        // Guard: "write cats and dogs" — don't split content
        if (Pattern.compile("\\b(write|type|note|say|search for|look up)\\b.*\\band\\b",
                Pattern.CASE_INSENSITIVE).matcher(input).find()) {
            return List.of(input);
        }

        Matcher m = COMPOUND_SPLIT.matcher(input);
        List<String> parts = new ArrayList<>();
        int last = 0;
        while (m.find()) {
            String before = input.substring(last, m.start()).trim();
            if (!before.isEmpty()) parts.add(before);
            last = m.end();
        }
        String tail = input.substring(last).trim();
        if (!tail.isEmpty()) parts.add(tail);

        return parts.size() > 1 ? parts : List.of(input);
    }

    // ── Stage 2: Intent scoring ───────────────────────────────────────────────

    private Intent resolveIntent(String clause) {
        Intent best  = Intent.UNKNOWN;
        int bestScore = 0;
        for (var entry : KW.entrySet()) {
            int score = 0;
            for (var kw : entry.getValue().entrySet())
                if (clause.contains(kw.getKey())) score += kw.getValue();
            if (score > bestScore) { bestScore = score; best = entry.getKey(); }
        }
        LOGGER.fine("Intent[\"" + clause + "\"] = " + best + " (score=" + bestScore + ")");
        return best;
    }

    // ── Stage 3: Entity extraction ────────────────────────────────────────────

    private Map<String, String> extractEntities(String clause, Intent intent) {
        Map<String, String> e = new HashMap<>();

        // Always try to find an app name
        String app = extractApp(clause);
        if (!app.isEmpty()) e.put(ParsedInput.ENTITY_APP, app);

        switch (intent) {
            case SEARCH_WEB  -> { String q = extractQuery(clause); if (!q.isEmpty()) e.put(ParsedInput.ENTITY_QUERY, q); }
            case WRITE_TEXT  -> { String t = extractText(clause);  if (!t.isEmpty()) e.put(ParsedInput.ENTITY_TEXT,  t); }
            case OPEN_FOLDER, OPEN_FILE -> { String p = extractPath(clause); if (!p.isEmpty()) e.put(ParsedInput.ENTITY_PATH, p); }
            case SEND_MESSAGE -> {
                String contact = extractContact(clause);
                if (!contact.isEmpty()) e.put(ParsedInput.ENTITY_CONTACT, contact);
                String text = extractText(clause);
                if (!text.isEmpty()) e.put(ParsedInput.ENTITY_TEXT, text);
                e.putIfAbsent(ParsedInput.ENTITY_APP, "telegram");
            }
        }
        return e;
    }

    // App: longest-alias-first match against all AppRegistry aliases
    private String extractApp(String clause) {
        List<String> sorted = new ArrayList<>(appRegistry.getAllAliases());
        sorted.sort((a, b) -> b.length() - a.length());
        for (String alias : sorted)
            if (clause.contains(alias)) return alias;
        return "";
    }

    private String extractQuery(String clause) {
        Matcher m = PAT_QUERY.matcher(clause);
        if (m.find()) {
            String q = m.group(1).trim();
            // Remove trailing "in chrome / on google" leakage
            q = q.replaceAll("\\b(in chrome|on google|using google|in browser)\\b.*","").trim();
            return q;
        }
        return "";
    }

    private String extractText(String clause) {
        Matcher m = PAT_TEXT.matcher(clause);
        return m.find() ? m.group(1).trim() : "";
    }

    private String extractPath(String clause) {
        Matcher am = PAT_ABS_PATH.matcher(clause);
        if (am.find()) return am.group(1);
        for (String sf : SPECIAL_FOLDERS)
            if (clause.contains(sf)) return sf;
        return "";
    }

    private String extractContact(String clause) {
        Matcher m = PAT_CONTACT.matcher(clause);
        return m.find() ? m.group(1).trim() : "";
    }

    // ── Clause parsers ────────────────────────────────────────────────────────

    private ParsedInput parseSingle(String clause, String raw) {
        Intent intent = resolveIntent(clause);
        return new ParsedInput(intent, extractEntities(clause, intent), raw);
    }

    private ParsedInput parseCompound(List<String> clauses, String raw) {
        List<Intent>        steps  = new ArrayList<>();
        Map<String, String> merged = new LinkedHashMap<>();

        for (String clause : clauses) {
            Intent intent = resolveIntent(clause);
            steps.add(intent);
            extractEntities(clause, intent).forEach(merged::putIfAbsent);
        }

        Intent primary = steps.size() > 1 ? Intent.COMPOUND : steps.get(0);
        return new ParsedInput(primary, steps, merged, raw);
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private static Map<String, Integer> map(Object... pairs) {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2)
            m.put((String) pairs[i], (Integer) pairs[i + 1]);
        return m;
    }
}
