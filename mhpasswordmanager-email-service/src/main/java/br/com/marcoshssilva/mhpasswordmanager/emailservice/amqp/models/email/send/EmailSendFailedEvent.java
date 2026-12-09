package br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.email.send;

import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.List;

@Getter
@EqualsAndHashCode(callSuper = true)
public final class EmailSendFailedEvent extends EmailSendResultEvent {
    private final String errorMessage;
    private final String error;

    public EmailSendFailedEvent(String identifier, List<String> tags, String errorMessage, String error) {
        super(identifier, tags);
        this.errorMessage = errorMessage;
        this.error = error;
    }
}
