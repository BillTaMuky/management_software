package com.example.management_software.service;

/** Порушення бізнес-правила: показується користувачу як є. */
public class RuleViolationException extends RuntimeException {

    public RuleViolationException(String message) {
        super(message);
    }
}
