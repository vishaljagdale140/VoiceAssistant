package com.voiceassistant.system;

import java.awt.*;
import java.awt.datatransfer.*;
import java.awt.event.KeyEvent;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * RobotTypist — keyboard automation via java.awt.Robot.
 * Uses clipboard-paste (Ctrl+V) for all text: handles Unicode, spaces, special chars.
 */
public class RobotTypist {

    private static final Logger LOGGER         = Logger.getLogger(RobotTypist.class.getName());
    private static final int    FOCUS_DELAY_MS = 1800;

    private Robot   robot;
    private boolean available = false;

    public RobotTypist() {
        try {
            robot     = new Robot();
            robot.setAutoDelay(50);
            robot.setAutoWaitForIdle(true);
            available = true;
        } catch (AWTException e) {
            LOGGER.log(Level.SEVERE, "Robot unavailable (headless environment?)", e);
        }
    }

    public boolean isAvailable() { return available; }

    /**
     * Types text by placing it in the clipboard then pressing Ctrl+V.
     * Works for all characters in any language.
     */
    public void typeText(String text) {
        if (!available || text == null || text.isEmpty()) return;
        try {
            Clipboard cb  = Toolkit.getDefaultToolkit().getSystemClipboard();
            Transferable prev = null;
            try { prev = cb.getContents(null); } catch (Exception ignored) {}

            cb.setContents(new StringSelection(text), null);
            Thread.sleep(100);

            robot.keyPress(KeyEvent.VK_CONTROL);
            robot.keyPress(KeyEvent.VK_V);
            robot.keyRelease(KeyEvent.VK_V);
            robot.keyRelease(KeyEvent.VK_CONTROL);
            Thread.sleep(150);

            if (prev != null) { try { cb.setContents(prev, null); } catch (Exception ignored) {} }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public void pressEnter()      { key(KeyEvent.VK_ENTER); }
    public void pressEscape()     { key(KeyEvent.VK_ESCAPE); }
    public void selectAll()       { ctrlKey(KeyEvent.VK_A); }
    public void focusAddressBar() { ctrlKey(KeyEvent.VK_L); }

    public void key(int code) {
        if (!available) return;
        robot.keyPress(code); robot.keyRelease(code);
    }

    public void ctrlKey(int code) {
        if (!available) return;
        robot.keyPress(KeyEvent.VK_CONTROL);
        robot.keyPress(code); robot.keyRelease(code);
        robot.keyRelease(KeyEvent.VK_CONTROL);
    }

    public void waitForFocus(int extraMs) { sleep(FOCUS_DELAY_MS + extraMs); }
    public void waitForFocus()            { waitForFocus(0); }

    public void sleep(int ms) {
        try { Thread.sleep(ms); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}