package com.voiceassistant.core;

import com.voiceassistant.commands.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * CommandProcessor — routes user input to the correct Command and
 * executes it asynchronously via a fixed thread pool.
 *
 * Threading model:
 *   - Fixed thread pool of 2 daemon threads.
 *   - processAsync() submits a Callable to the pool and delivers the
 *     result via a Consumer<String> callback.
 *   - The JavaFX UI wraps that callback in Platform.runLater() so
 *     all UI updates happen safely on the FX Application Thread.
 *
 * Command priority (first-match wins):
 *   1. OpenAppCommand
 *   2. SearchCommand
 *   3. TimeCommand
 *   4. DefaultCommand  ← always last; matches() always returns true
 */
public class CommandProcessor {

    private static final Logger LOGGER = Logger.getLogger(CommandProcessor.class.getName());

    private final List<Command> commands = new ArrayList<>();

    private final ExecutorService executor = Executors.newFixedThreadPool(2, runnable -> {
        Thread t = new Thread(runnable);
        t.setName("VA-Worker-" + t.getId());
        t.setDaemon(true); // Don't block JVM shutdown
        return t;
    });

    public CommandProcessor() {
        commands.add(new OpenAppCommand());
        commands.add(new SearchCommand());
        commands.add(new TimeCommand());
        commands.add(new DefaultCommand()); // Always last
    }

    /**
     * Processes input asynchronously on a worker thread.
     * Calls onResult with the response string when done.
     *
     * IMPORTANT for JavaFX callers: wrap onResult with Platform.runLater()
     * if the callback updates any UI node.
     *
     * @param rawInput  user's text input
     * @param onResult  callback invoked with the assistant's response
     */
    public void processAsync(String rawInput, Consumer<String> onResult) {
        if (rawInput == null || rawInput.isBlank()) {
            onResult.accept("Please enter a command.");
            return;
        }

        executor.submit(() -> {
            try {
                String result = route(rawInput.toLowerCase().trim());
                onResult.accept(result);
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Command error: " + rawInput, e);
                onResult.accept("An error occurred: " + e.getMessage());
            }
        });
    }

    /**
     * Synchronous version — for tests or non-UI contexts.
     * Blocks until the worker thread returns a result.
     */
    public String processSync(String rawInput) throws InterruptedException, ExecutionException {
        if (rawInput == null || rawInput.isBlank()) return "Please enter a command.";
        Future<String> future = executor.submit(() -> route(rawInput.toLowerCase().trim()));
        return future.get();
    }

    /** Iterates commands in order; first match wins. DefaultCommand ensures a result always exists. */
    private String route(String input) {
        for (Command command : commands) {
            if (command.matches(input)) {
                LOGGER.info("Matched: " + command.getClass().getSimpleName() + " → \"" + input + "\"");
                return command.execute(input);
            }
        }
        return "No command matched.";
    }

    /**
     * Registers an additional command at runtime.
     * Inserts before DefaultCommand to preserve catch-all priority.
     */
    public void registerCommand(Command command) {
        int insertAt = Math.max(0, commands.size() - 1);
        commands.add(insertAt, command);
    }

    /** Graceful shutdown — waits up to 3 seconds for running tasks. */
    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(3, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    public List<Command> getCommands() {
        return List.copyOf(commands);
    }
}