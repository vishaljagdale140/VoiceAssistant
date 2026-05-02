package com.voiceassistant.commands;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * TimeCommand — handles time and date queries.
 *
 * Matches: "what time is it", "what's today's date", "tell me the time and date"
 * Distinguishes time-only, date-only, and combined queries via keyword inspection.
 */
public class TimeCommand implements Command {

    private static final List<String> TIME_KEYWORDS = List.of("time", "clock", "hour", "what time");
    private static final List<String> DATE_KEYWORDS = List.of("date", "day", "today", "month", "year");

    @Override
    public boolean matches(String input) {
        boolean hasTime = TIME_KEYWORDS.stream().anyMatch(input::contains);
        boolean hasDate = DATE_KEYWORDS.stream().anyMatch(input::contains);
        return hasTime || hasDate;
    }

    @Override
    public String execute(String input) {
        boolean wantsTime = TIME_KEYWORDS.stream().anyMatch(input::contains);
        boolean wantsDate = DATE_KEYWORDS.stream().anyMatch(input::contains);

        String timeStr = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"));
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy"));

        if (wantsTime && !wantsDate) return "The current time is " + timeStr + ".";
        if (wantsDate && !wantsTime) return "Today's date is " + dateStr + ".";
        return "The current time is " + timeStr + ", and today's date is " + dateStr + ".";
    }
}
