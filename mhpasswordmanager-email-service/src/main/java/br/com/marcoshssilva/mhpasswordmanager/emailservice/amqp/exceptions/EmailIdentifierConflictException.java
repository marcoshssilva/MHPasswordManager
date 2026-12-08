package br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.exceptions;

public final class EmailIdentifierConflictException extends RuntimeException {
    public static final String MESSAGE = "Email send request rejected: identifier is already associated with another event.";

    public EmailIdentifierConflictException() {
        super(MESSAGE);
    }
}
