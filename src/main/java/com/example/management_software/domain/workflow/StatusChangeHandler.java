package com.example.management_software.domain.workflow;

import java.util.Optional;

public abstract class StatusChangeHandler {

    private StatusChangeHandler next;

    public StatusChangeHandler setNext(StatusChangeHandler next) {
        this.next = next;
        return next;
    }

    public final StatusChangeResult handle(StatusChangeRequest request) {
        Optional<StatusChangeResult> stop = check(request);
        if (stop.isPresent()) return stop.get();
        return next == null ? StatusChangeResult.allowed() : next.handle(request);
    }

    protected abstract Optional<StatusChangeResult> check(StatusChangeRequest r);

    protected static Optional<StatusChangeResult> reject(int status, String message) {
        return Optional.of(StatusChangeResult.rejected(status, message));
    }
}
