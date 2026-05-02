package com.voiceassistant.system;

import java.io.File;
import java.util.*;

/**
 * AppRegistry — Singleton mapping natural-language app aliases → OS executable paths.
 * Tries candidate paths in priority order; last entry is always a PATH-based fallback.
 */
public class AppRegistry {

    private static AppRegistry instance;
    private final Map<String, AppEntry> registry = new LinkedHashMap<>();

    public static class AppEntry {
        private final String       displayName;
        private final List<String> candidates;

        public AppEntry(String displayName, List<String> candidates) {
            this.displayName = displayName;
            this.candidates  = candidates;
        }

        public String resolve() {
            for (String p : candidates) {
                if (new File(p).exists()) return p;
            }
            return candidates.get(candidates.size() - 1); // PATH fallback
        }

        public String getDisplayName() { return displayName; }
    }

    private AppRegistry() { populate(); }

    public static synchronized AppRegistry getInstance() {
        if (instance == null) instance = new AppRegistry();
        return instance;
    }

    private void reg(AppEntry e, String... aliases) {
        for (String a : aliases) registry.put(a.toLowerCase(), e);
    }

    private void populate() {
        String h = System.getProperty("user.home");

        reg(new AppEntry("Google Chrome", List.of(
                "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe",
                "C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe",
                h + "\\AppData\\Local\\Google\\Chrome\\Application\\chrome.exe",
                "/usr/bin/google-chrome", "/usr/bin/chromium-browser", "chrome"
        )), "chrome", "google chrome", "google", "chromium");

        reg(new AppEntry("Firefox", List.of(
                "C:\\Program Files\\Mozilla Firefox\\firefox.exe",
                "C:\\Program Files (x86)\\Mozilla Firefox\\firefox.exe",
                "/usr/bin/firefox", "firefox"
        )), "firefox", "mozilla firefox", "mozilla");

        reg(new AppEntry("Microsoft Edge", List.of(
                "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe",
                "msedge"
        )), "edge", "microsoft edge");

        reg(new AppEntry("Notepad", List.of(
                "C:\\Windows\\System32\\notepad.exe",
                "C:\\Windows\\notepad.exe", "notepad"
        )), "notepad", "notes", "text editor");

        reg(new AppEntry("VS Code", List.of(
                h + "\\AppData\\Local\\Programs\\Microsoft VS Code\\Code.exe",
                "C:\\Program Files\\Microsoft VS Code\\Code.exe",
                "/usr/bin/code", "/snap/bin/code", "code"
        )), "vs code", "vscode", "visual studio code", "code editor", "code");

        reg(new AppEntry("Telegram", List.of(
                h + "\\AppData\\Roaming\\Telegram Desktop\\Telegram.exe",
                h + "\\AppData\\Local\\Telegram Desktop\\Telegram.exe",
                "/usr/bin/telegram-desktop", "telegram"
        )), "telegram", "telegram desktop");

        reg(new AppEntry("WhatsApp", List.of(
                h + "\\AppData\\Local\\WhatsApp\\WhatsApp.exe", "WhatsApp"
        )), "whatsapp", "whats app");

        reg(new AppEntry("File Explorer", List.of(
                "C:\\Windows\\explorer.exe", "explorer"
        )), "file explorer", "explorer", "files");

        reg(new AppEntry("Calculator", List.of(
                "C:\\Windows\\System32\\calc.exe", "calc"
        )), "calculator", "calc");

        reg(new AppEntry("Command Prompt", List.of(
                "C:\\Windows\\System32\\cmd.exe", "cmd"
        )), "cmd", "command prompt", "terminal");

        reg(new AppEntry("PowerShell", List.of(
                "C:\\Windows\\System32\\WindowsPowerShell\\v1.0\\powershell.exe", "powershell"
        )), "powershell", "power shell");

        reg(new AppEntry("Paint", List.of(
                "C:\\Windows\\System32\\mspaint.exe", "mspaint"
        )), "paint", "ms paint");

        reg(new AppEntry("Task Manager", List.of(
                "C:\\Windows\\System32\\taskmgr.exe", "taskmgr"
        )), "task manager");

        reg(new AppEntry("Microsoft Word", List.of(
                "C:\\Program Files\\Microsoft Office\\root\\Office16\\WINWORD.EXE",
                "C:\\Program Files (x86)\\Microsoft Office\\root\\Office16\\WINWORD.EXE",
                "winword"
        )), "word", "microsoft word", "ms word");

        reg(new AppEntry("Microsoft Excel", List.of(
                "C:\\Program Files\\Microsoft Office\\root\\Office16\\EXCEL.EXE",
                "C:\\Program Files (x86)\\Microsoft Office\\root\\Office16\\EXCEL.EXE",
                "excel"
        )), "excel", "microsoft excel");

        reg(new AppEntry("Spotify", List.of(
                h + "\\AppData\\Roaming\\Spotify\\Spotify.exe", "spotify"
        )), "spotify");

        reg(new AppEntry("IntelliJ IDEA", List.of(
                "C:\\Program Files\\JetBrains\\IntelliJ IDEA Community Edition 2024.1\\bin\\idea64.exe",
                "C:\\Program Files\\JetBrains\\IntelliJ IDEA 2024.1\\bin\\idea64.exe",
                "/snap/bin/intellij-idea-community", "idea"
        )), "intellij", "intellij idea", "idea");
    }

    public String  resolve(String alias)      { AppEntry e = get(alias); return e != null ? e.resolve() : null; }
    public String  getDisplayName(String alias){ AppEntry e = get(alias); return e != null ? e.getDisplayName() : cap(alias); }
    public boolean isKnown(String alias)       { return get(alias) != null; }
    public Set<String> getAllAliases()         { return Collections.unmodifiableSet(registry.keySet()); }

    public void registerCustomApp(String alias, String displayName, String execPath) {
        reg(new AppEntry(displayName, List.of(execPath, alias)), alias.toLowerCase());
    }

    private AppEntry get(String alias) {
        return alias == null ? null : registry.get(alias.toLowerCase().trim());
    }

    private String cap(String s) {
        return (s == null || s.isEmpty()) ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}