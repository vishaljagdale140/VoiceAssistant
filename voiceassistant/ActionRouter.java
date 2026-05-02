package com.voiceassistant.actions;

import com.voiceassistant.intent.Intent;
import com.voiceassistant.intent.ParsedInput;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * ActionRouter — Chain of Responsibility router.
 *
 * Routes ParsedInput to the correct ActionHandler.
 * For COMPOUND commands, executes each step in sequence with a delay between steps
 * so the OS has time to process each action before the next one starts.
 *
 * Registration order (first canHandle() match wins):
 *   AppLaunchHandler → WebSearchHandler → WriteTextHandler →
 *   OpenFolderHandler → TelegramHandler → TimeHandler → DefaultActionHandler
 */
public class ActionRouter {

    private static final Logger LOGGER               = Logger.getLogger(ActionRouter.class.getName());
    private static final int    BETWEEN_STEP_DELAY   = 2200; // ms

    private final List<ActionHandler> handlers = new ArrayList<>();

    public ActionRouter() {
        handlers.add(new AppLaunchHandler());
        handlers.add(new WebSearchHandler());
        handlers.add(new WriteTextHandler());
        handlers.add(new OpenFolderHandler());
        handlers.add(new TelegramHandler());
        handlers.add(new TimeHandler());
        handlers.add(new DefaultActionHandler()); // Always last
    }

    /**
     * Routes input to handler(s) and returns the combined response string.
     */
    public String route(ParsedInput input) {
        LOGGER.info("Routing: " + input);
        return input.isCompound() ? executeCompound(input) : executeSingle(input.getPrimaryIntent(), input);
    }

    // ── Single intent ─────────────────────────────────────────────────────────

    private String executeSingle(Intent intent, ParsedInput input) {
        for (ActionHandler h : handlers) {
            if (h.canHandle(intent)) {
                LOGGER.info(h.getName() + " handling: " + intent);
                ActionResult r = h.execute(input);
                if (!r.isSuccess()) LOGGER.warning(h.getName() + " failure: " + r.getErrorDetail());
                return r.getMessage();
            }
        }
        return "I'm not sure how to handle that.";
    }

    // ── Compound execution ────────────────────────────────────────────────────

    /**
     * Each compound step gets a synthetic single-intent ParsedInput that shares
     * the full merged entity map from the original compound ParsedInput.
     * This lets WebSearchHandler find QUERY="java" even though it was extracted
     * from clause 2, while AppLaunchHandler found APP="chrome" from clause 1.
     */
    private String executeCompound(ParsedInput input) {
        List<String>  responses  = new ArrayList<>();
        List<Intent>  steps      = input.getSteps();

        for (int i = 0; i < steps.size(); i++) {
            Intent step = steps.get(i);

            ParsedInput stepInput = new ParsedInput(
                    step, List.of(step), input.getEntities(), input.getRawInput());

            responses.add(executeSingle(step, stepInput));

            if (i < steps.size() - 1) {
                try { Thread.sleep(BETWEEN_STEP_DELAY); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }
        }
        return String.join("\n", responses);
    }

    /** Register additional handlers at runtime (inserted before DefaultActionHandler). */
    public void registerHandler(ActionHandler handler) {
        handlers.add(Math.max(0, handlers.size() - 1), handler);
    }

    public List<ActionHandler> getHandlers() { return List.copyOf(handlers); }
}