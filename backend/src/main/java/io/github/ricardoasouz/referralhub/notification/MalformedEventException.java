package io.github.ricardoasouz.referralhub.notification;

/** An event that can never be processed. It is not retried and goes straight to the dead-letter topic. */
public class MalformedEventException extends RuntimeException {

    public MalformedEventException(String message) {
        super(message);
    }
}
