package com.voiceassistant.commands;

/**
 * Command Interface — foundation of the Command Design Pattern.
 *
 * Every command implements:
 *   matches() — decides if this command handles the input
 *   execute() — performs the action and returns a response string
 */
public interface Command {
    boolean matches(String input);
    String execute(String input);
}
