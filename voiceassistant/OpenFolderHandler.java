package com.voiceassistant.actions;

import com.voiceassistant.intent.Intent;
import com.voiceassistant.intent.ParsedInput;
import com.voiceassistant.system.ProcessLauncher;

/**
 * OpenFolderHandler — handles OPEN_FOLDER intent.
 * Supports special keywords (desktop, downloads, documents) and absolute paths.
 */
public class OpenFolderHandler implements ActionHandler {

    private final ProcessLauncher launcher = new ProcessLauncher();

    @Override
    public boolean canHandle(Intent intent) { return intent == Intent.OPEN_FOLDER; }

    @Override
    public ActionResult execute(ParsedInput input) {
        String path = input.getEntity(ParsedInput.ENTITY_PATH);

        if (path.isEmpty()) {
            launcher.openFolder(System.getProperty("user.home"));
            return ActionResult.ok("Opening your home folder...");
        }

        boolean ok = launcher.openFolder(path);
        String display = Character.toUpperCase(path.charAt(0)) + path.substring(1);
        return ok ? ActionResult.ok("Opening " + display + " folder...")
                : ActionResult.fail("Could not find or open folder: \"" + path + "\"");
    }
}