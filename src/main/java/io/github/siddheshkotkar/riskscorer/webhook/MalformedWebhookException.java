package io.github.siddheshkotkar.riskscorer.webhook;

/** A correctly signed event whose JSON is unreadable or lacks a field we require. Answered with 400. */
public class MalformedWebhookException extends RuntimeException {

    public MalformedWebhookException(String message) {
        super(message);
    }

    public MalformedWebhookException(String message, Throwable cause) {
        super(message, cause);
    }
}
