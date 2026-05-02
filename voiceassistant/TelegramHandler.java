package com.voiceassistant.actions;

import com.voiceassistant.intent.Intent;
import com.voiceassistant.intent.ParsedInput;
import com.voiceassistant.system.AppRegistry;
import com.voiceassistant.system.ProcessLauncher;
import com.voiceassistant.system.RobotTypist;

import java.awt.event.KeyEvent;

/**
 * TelegramHandler — handles SEND_MESSAGE intent.
 * Opens Telegram Desktop, uses Ctrl+F to search the contact,
 * opens the chat, types the message, and presses Enter to send.
 */
public class TelegramHandler implements ActionHandler {

    private final AppRegistry     registry = AppRegistry.getInstance();
    private final ProcessLauncher launcher = new ProcessLauncher();
    private final RobotTypist     robot    = new RobotTypist();

    @Override
    public boolean canHandle(Intent intent) { return intent == Intent.SEND_MESSAGE; }

    @Override
    public ActionResult execute(ParsedInput input) {
        String contact = input.getEntity(ParsedInput.ENTITY_CONTACT);
        String text    = input.getEntity(ParsedInput.ENTITY_TEXT);

        if (contact.isEmpty()) return ActionResult.fail("Who would you like to message?");
        if (text.isEmpty())    return ActionResult.fail("What would you like to say to " + contact + "?");
        if (!robot.isAvailable()) return ActionResult.fail("Keyboard automation not available.");

        String tgPath = registry.resolve("telegram");
        if (tgPath == null) return ActionResult.fail("Telegram Desktop does not appear to be installed.");

        boolean launched = launcher.launch(tgPath);
        if (!launched) launched = launcher.launchViaShell(tgPath);
        if (!launched) return ActionResult.fail("Could not open Telegram.");

        robot.waitForFocus(1200);          // Wait for Telegram window
        robot.ctrlKey(KeyEvent.VK_F);      // Open contact search
        robot.sleep(600);
        robot.typeText(contact);           // Type contact name
        robot.sleep(1000);                 // Wait for results
        robot.pressEnter();                // Open chat
        robot.sleep(800);
        robot.typeText(text);              // Type message
        robot.sleep(300);
        robot.pressEnter();                // Send

        return ActionResult.ok("Sent message to " + contact + " on Telegram.");
    }
}