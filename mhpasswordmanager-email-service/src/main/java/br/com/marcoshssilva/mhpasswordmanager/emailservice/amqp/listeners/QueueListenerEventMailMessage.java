package br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.listeners;

import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.AMQPDataEventModel;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.AMQPDataSimpleMailEventModel;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.AMQPDataTemplatedMailEventModel;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.email.send.EmailSendCompletedEvent;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.email.send.EmailSendFailedEvent;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.email.send.EmailSendRequestedEvent;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.email.send.EmailSendResultEvent;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.services.mail.MailMessageService;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.configs.RabbitConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import javax.mail.internet.MimeMessage;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class QueueListenerEventMailMessage {
    private final ObjectMapper objectMapper;
    private final MailMessageService mailMessageService;

    private final AmqpTemplate rabbitTemplate;

    @RabbitListener(queues = RabbitConfig.SEND_REQUESTED)
    public void onReceiveMessage(@Payload Message message) {
        String identifier = message.getMessageProperties().getMessageId();
        List<String> tags = null;
        try {
            EmailSendRequestedEvent request = objectMapper.readValue(message.getBody(), EmailSendRequestedEvent.class);
            if (request.getIdentifier() != null) {
                identifier = request.getIdentifier();
            }
            tags = request.getTags();
            AMQPDataEventModel data = request.getData();
            MimeMessage mimeMessage;
            if (data instanceof AMQPDataSimpleMailEventModel e) {
                mimeMessage = mailMessageService.prepareSimpleMimeMessage(e.getTo(), e.getSubject(), e.getBody(), e.getIsHtml(), Boolean.FALSE);
            } else if (data instanceof AMQPDataTemplatedMailEventModel e) {
                mimeMessage = mailMessageService.prepareTemplatedMimeMessage(e.getTo(), e.getSubject(), e.getTemplate(), Boolean.FALSE, e.getParams());
            } else {
                throw new IllegalArgumentException("Unknown type of AMQPEventModel");
            }
            mailMessageService.sendEmail(mimeMessage);
        } catch (Exception e) {
            log.warn("Email send failed for event {} ({})", identifier, e.getClass().getSimpleName());
            publishResult(RabbitConfig.SEND_FAILED,
                    new EmailSendFailedEvent(identifier, tags, e.getMessage(), e.getClass().getSimpleName()));
            return;
        }
        publishResult(RabbitConfig.SEND_COMPLETED, new EmailSendCompletedEvent(identifier, tags));
    }

    private void publishResult(String routingKey, EmailSendResultEvent result) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, routingKey, result);
        } catch (Exception e) {
            throw new AmqpRejectAndDontRequeueException("Failed to publish email result to " + routingKey, e);
        }
    }
}
