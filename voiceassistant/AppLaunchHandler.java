package com.voiceassistant.actions;

import com.voiceassistant.intent.Intent;
import com.voiceassistant.intent.ParsedInput;
import com.voiceassistant.system.AppRegistry;

/**
 * AppLaunchHandler — handles OPEN_APP intent.
 * Opens applications using Java built-in Runtime.exec()
 * instead of ProcessLauncher.
 */
public class AppLaunchHandler implements ActionHandler {

    private final AppRegistry registry = AppRegistry.getInstance();

    @Override
    public boolean canHandle(Intent intent) {
        return intent == Intent.OPEN_APP;
    }

    @Override
    public ActionResult execute(ParsedInput input) {
        String alias = input.getEntity(ParsedInput.ENTITY_APP);

        if (alias == null || alias.isEmpty()) {
            return ActionResult.fail("Which application would you like me to open?");
        }

        String command = registry.resolve(alias);

        try {
            // If app exists in registry → use mapped command
            if (command != null) {
                Runtime.getRuntime().exec(command);

                String display = registry.getDisplayName(alias);
                return ActionResult.ok("Opening " + display + "...");
            }

            // Fallback: try direct app name
            Runtime.getRuntime().exec(alias);
            return ActionResult.ok("Attempting to open " + alias + "...");

        } catch (Exception e) {
            e.printStackTrace();
            return ActionResult.fail(
                    "Could not open \"" + alias + "\". Make sure it is installed."
            );
        }
    }
}