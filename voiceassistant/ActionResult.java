package com.voiceassistant.actions;

public final class ActionResult {

    private final boolean success;
    private final String  message;
    private final String  errorDetail;

    private ActionResult(boolean success, String message, String errorDetail) {
        this.success     = success;
        this.message     = message;
        this.errorDetail = errorDetail;
    }

    public static ActionResult ok(String message)                        { return new ActionResult(true, message, null); }
    public static ActionResult fail(String message)                      { return new ActionResult(false, message, message); }
    public static ActionResult fail(String message, String detail)       { return new ActionResult(false, message, detail); }

    public boolean isSuccess()      { return success; }
    public String  getMessage()     { return message; }
    public String  getErrorDetail() { return errorDetail != null ? errorDetail : ""; }
}