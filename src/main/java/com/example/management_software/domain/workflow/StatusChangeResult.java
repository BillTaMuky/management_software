package com.example.management_software.domain.workflow;

public final class StatusChangeResult {

    private static final StatusChangeResult ALLOWED = new StatusChangeResult(true, 200, null);

    private final boolean allowed;
    private final int httpStatus;
    private final String message;

    private StatusChangeResult(boolean allowed, int httpStatus, String message) {
        this.allowed = allowed;
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public static StatusChangeResult allowed() {
        return ALLOWED;
    }

    public static StatusChangeResult rejected(int httpStatus, String message) {
        return new StatusChangeResult(false, httpStatus, message);
    }

    public boolean isAllowed() {
        return allowed;
    }

    public int httpStatus() {
        return httpStatus;
    }

    public String message() {
        return message;
    }
}
