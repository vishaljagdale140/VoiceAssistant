package com.voiceassistant.system;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * ProcessLauncher — all OS-level calls live here.
 * launch / launchWithArgs / launchViaShell / openFile / openFolder / openUrl / searchWeb
 */
public class ProcessLauncher {

    private static final Logger LOGGER = Logger.getLogger(ProcessLauncher.class.getName());

    public boolean launch(String cmd) {
        try { new ProcessBuilder(cmd).inheritIO().start(); return true; }
        catch (IOException e) { LOGGER.log(Level.WARNING, "Direct launch failed: " + cmd, e); return false; }
    }

    public boolean launchWithArgs(String cmd, String... args) {
        String[] full = new String[args.length + 1];
        full[0] = cmd;
        System.arraycopy(args, 0, full, 1, args.length);
        try { new ProcessBuilder(full).inheritIO().start(); return true; }
        catch (IOException e) { LOGGER.log(Level.WARNING, "launchWithArgs failed: " + cmd, e); return false; }
    }

    public boolean launchViaShell(String cmd) {
        try {
            String[] shellCmd = isWindows()
                    ? new String[]{"cmd", "/c", "start", "", cmd}
                    : isMac()
                    ? new String[]{"open", "-a", cmd}
                    : new String[]{"sh", "-c", cmd + " &"};
            new ProcessBuilder(shellCmd).inheritIO().start();
            return true;
        } catch (IOException e) { LOGGER.log(Level.WARNING, "Shell launch failed: " + cmd, e); return false; }
    }

    public boolean openFile(String path) {
        try {
            File f = new File(path);
            if (!f.exists()) { LOGGER.warning("File not found: " + path); return false; }
            Desktop.getDesktop().open(f);
            return true;
        } catch (IOException e) { LOGGER.log(Level.WARNING, "openFile failed: " + path, e); return false; }
    }

    public boolean openFolder(String path) {
        String resolved = resolveSpecial(path);
        File folder     = new File(resolved);
        if (!folder.exists() || !folder.isDirectory()) {
            folder = new File(System.getProperty("user.home"));
        }
        try { Desktop.getDesktop().open(folder); return true; }
        catch (IOException e) { return launchViaShell("explorer \"" + folder.getAbsolutePath() + "\""); }
    }

    public boolean openUrl(String url) {
        try {
            if (!url.startsWith("http://") && !url.startsWith("https://")) url = "https://" + url;
            Desktop.getDesktop().browse(new URI(url));
            return true;
        } catch (Exception e) { LOGGER.log(Level.WARNING, "openUrl failed: " + url, e); return false; }
    }

    public boolean searchWeb(String query) {
        return openUrl("https://www.google.com/search?q=" + query.trim().replace(" ", "+"));
    }

    public boolean searchInBrowser(String browserCmd, String query) {
        return launchWithArgs(browserCmd,
                "https://www.google.com/search?q=" + query.trim().replace(" ", "+"));
    }

    private String resolveSpecial(String input) {
        if (input == null) return System.getProperty("user.home");
        String h = System.getProperty("user.home") + File.separator;
        return switch (input.toLowerCase().trim()) {
            case "desktop"            -> h + "Desktop";
            case "downloads"          -> h + "Downloads";
            case "documents", "docs"  -> h + "Documents";
            case "pictures", "photos" -> h + "Pictures";
            case "music"              -> h + "Music";
            case "videos"             -> h + "Videos";
            case "home"               -> System.getProperty("user.home");
            default                   -> input;
        };
    }

    public static boolean isWindows() { return System.getProperty("os.name").toLowerCase().contains("win"); }
    public static boolean isMac()     { return System.getProperty("os.name").toLowerCase().contains("mac"); }
}