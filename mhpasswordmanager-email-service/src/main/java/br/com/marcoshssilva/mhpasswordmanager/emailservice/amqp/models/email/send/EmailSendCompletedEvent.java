package br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.email.send;

import lombok.EqualsAndHashCode;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
public final class EmailSendCompletedEvent extends EmailSendResultEvent {
    public EmailSendCompletedEvent(String identifier, List<String> tags) {
        super(identifier, tags);
    }
}
