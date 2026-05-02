package com.voiceassistant.intent;

import java.util.*;

/**
 * ParsedInput — immutable DTO produced by NLPParser.
 * Carries: primary intent, ordered steps (compound), entity map, raw input.
 *
 * Entity keys: ENTITY_APP, ENTITY_QUERY, ENTITY_TEXT, ENTITY_PATH, ENTITY_CONTACT
 */
public final class ParsedInput {

    public static final String ENTITY_APP     = "APP";
    public static final String ENTITY_QUERY   = "QUERY";
    public static final String ENTITY_TEXT    = "TEXT";
    public static final String ENTITY_PATH    = "PATH";
    public static final String ENTITY_CONTACT = "CONTACT";

    private final Intent              primaryIntent;
    private final List<Intent>        steps;
    private final Map<String, String> entities;
    private final String              rawInput;

    public ParsedInput(Intent primaryIntent, List<Intent> steps,
                       Map<String, String> entities, String rawInput) {
        this.primaryIntent = primaryIntent;
        this.steps         = Collections.unmodifiableList(new ArrayList<>(steps));
        this.entities      = Collections.unmodifiableMap(new HashMap<>(entities));
        this.rawInput      = rawInput;
    }

    public ParsedInput(Intent intent, Map<String, String> entities, String rawInput) {
        this(intent, List.of(intent), entities, rawInput);
    }

    public Intent              getPrimaryIntent() { return primaryIntent; }
    public List<Intent>        getSteps()         { return steps; }
    public Map<String, String> getEntities()      { return entities; }
    public String              getRawInput()      { return rawInput; }
    public String              getEntity(String k){ return entities.getOrDefault(k, ""); }
    public boolean             hasEntity(String k){ return !getEntity(k).isEmpty(); }
    public boolean             isCompound()       { return primaryIntent == Intent.COMPOUND || steps.size() > 1; }

    @Override
    public String toString() {
        return "ParsedInput{intent=" + primaryIntent + ", steps=" + steps + ", entities=" + entities + "}";
    }
}