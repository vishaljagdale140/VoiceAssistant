package com.voiceassistant.actions;

import com.voiceassistant.intent.Intent;
import com.voiceassistant.intent.ParsedInput;

/**
 * ActionHandler — Strategy Pattern interface.
 * Every handler claims one or more intents via canHandle()
 * and executes its logic via execute().
 */
public interface ActionHandler {
    boolean      canHandle(Intent intent);
    ActionResult execute(ParsedInput input);
    default String getName() { return this.getClass().getSimpleName(); }
}