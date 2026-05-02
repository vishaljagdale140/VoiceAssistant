package com.voiceassistant.actions;

import com.voiceassistant.intent.Intent;
import com.voiceassistant.intent.ParsedInput;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** TimeHandler — handles TELL_TIME intent. Returns current time, date, or both. */
public class TimeHandler implements ActionHandler {

    @Override
    public boolean canHandle(Intent intent) { return intent == Intent.TELL_TIME; }

    @Override
    public ActionResult execute(ParsedInput input) {
        String r         = input.getRawInput().toLowerCase();
        boolean wantTime = r.contains("time") || r.contains("clock") || r.contains("hour");
        boolean wantDate = r.contains("date") || r.contains("day")   || r.contains("today");

        String t = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"));
        String d = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy"));

        if (wantTime && !wantDate) return ActionResult.ok("The current time is " + t + ".");
        if (wantDate && !wantTime) return ActionResult.ok("Today is " + d + ".");
        return ActionResult.ok("It is " + t + " on " + d + ".");
    }
}
