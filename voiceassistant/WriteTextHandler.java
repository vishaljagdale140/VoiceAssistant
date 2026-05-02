package com.voiceassistant.actions;

import com.voiceassistant.intent.Intent;
import com.voiceassistant.intent.ParsedInput;
import com.voiceassistant.system.AppRegistry;
import com.voiceassistant.system.ProcessLauncher;

import java.util.Set;

/**
 * WebSearchHandler — handles SEARCH_WEB intent.
 *
 * Path A: browser specified → launch browser with search URL as argument (no Robot needed).
 * Path B: no browser → Desktop.browse() opens the default browser.
 */
public class WriteTextHandler implements ActionHandler {

    private static final Set<String> BROWSER_ALIASES =
            Set.of("chrome","google chrome","google","firefox","mozilla","edge","microsoft edge","chromium");

    private final AppRegistry     registry = AppRegistry.getInstance();
    private final ProcessLauncher launcher = new ProcessLauncher();

    @Override
    public boolean canHandle(Intent intent) { return intent == Intent.SEARCH_WEB; }

    @Override
    public ActionResult execute(ParsedInput input) {
        String query = input.getEntity(ParsedInput.ENTITY_QUERY);
        String app   = input.getEntity(ParsedInput.ENTITY_APP);

        if (query.isEmpty()) return ActionResult.fail("What would you like me to search for?");

        // Path A — specific browser
        if (!app.isEmpty() && BROWSER_ALIASES.contains(app.toLowerCase())) {
            String cmd = registry.resolve(app);
            if (cmd != null && launcher.searchInBrowser(cmd, query))
                return ActionResult.ok("Searching for \"" + query + "\" in " + registry.getDisplayName(app) + "...");
        }

        // Path B — default browser
        return launcher.searchWeb(query)
                ? ActionResult.ok("Searching the web for \"" + query + "\"...")
                : ActionResult.fail("Failed to open a browser for your search.");
    }
}
