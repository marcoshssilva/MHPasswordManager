package br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.email.send;

import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.AMQPEventModel;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public abstract class EmailSendResultEvent extends AMQPEventModel {
    protected EmailSendResultEvent(String identifier, List<String> tags) {
        super(identifier, tags);
    }

    public final int getVersion() {
        return 1;
    }
}
