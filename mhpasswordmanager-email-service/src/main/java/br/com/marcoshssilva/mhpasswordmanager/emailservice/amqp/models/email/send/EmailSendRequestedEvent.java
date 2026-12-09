package br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.email.send;

import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.AMQPDataEventModel;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.AMQPEventModel;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
public final class EmailSendRequestedEvent extends AMQPEventModel {
    private AMQPDataEventModel data;

    public EmailSendRequestedEvent(String identifier, List<String> tags, AMQPDataEventModel data) {
        super(identifier, tags);
        this.data = data;
    }
}
