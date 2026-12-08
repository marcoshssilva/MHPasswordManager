package br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.listeners;

import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.AMQPDataSimpleMailEventModel;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.AMQPDataTemplatedMailEventModel;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.email.send.EmailSendCompletedEvent;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.email.send.EmailSendFailedEvent;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.email.send.EmailSendRequestedEvent;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.entities.EmailEvent;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.entities.EmailEventLogLevel;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.services.EmailSendEventService;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.services.mail.MailMessageService;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import javax.mail.internet.MimeMessage;
import java.util.List;
import java.util.Map;
import java.util.Optional;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QueueListenerEventMailMessageTests {

    @Mock
    private MailMessageService mailMessageService;

    @Mock
    private AmqpTemplate rabbitTemplate;

    @Mock
    private EmailSendEventService eventService;

    private ObjectMapper objectMapper;
    private QueueListenerEventMailMessage listener;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        listener = new QueueListenerEventMailMessage(objectMapper, eventService, mailMessageService, rabbitTemplate);
    }

    @DisplayName("Should process and send simple email message from queue event")
    @Test
    void shouldProcessSimpleEmailMessage() throws Exception {
        AMQPDataSimpleMailEventModel data = AMQPDataSimpleMailEventModel.builder()
                .to("dest@example.com")
                .subject("Test Simple Subject")
                .body("Hello Simple Email")
                .isHtml(Boolean.FALSE)
                .build();

        EmailSendRequestedEvent event = new EmailSendRequestedEvent("event-1", List.of("mail"), data);
        byte[] payload = objectMapper.writeValueAsBytes(event);
        Message message = new Message(payload, new MessageProperties());

        MimeMessage mimeMessage = new JavaMailSenderImpl().createMimeMessage();
        when(mailMessageService.prepareSimpleMimeMessage("dest@example.com", "Test Simple Subject", "Hello Simple Email", false, false))
                .thenReturn(mimeMessage);

        EmailEvent registered = mock(EmailEvent.class);
        when(registered.getEventId()).thenReturn(1L);
        when(eventService.register(event)).thenReturn(registered);

        listener.onReceiveMessage(message);

        verify(mailMessageService).prepareSimpleMimeMessage("dest@example.com", "Test Simple Subject", "Hello Simple Email", false, false);
        var order = inOrder(mailMessageService, eventService, rabbitTemplate);
        order.verify(mailMessageService).sendEmail(mimeMessage);
        order.verify(eventService).markCompleted(1L);
        order.verify(eventService).appendLog(1L, EmailEventLogLevel.INFO, "Email sent successfully.");
        order.verify(rabbitTemplate).convertAndSend("email.sender", "email.send.completed",
                new EmailSendCompletedEvent("event-1", List.of("mail")));
    }

    @DisplayName("Should process and send templated email message from queue event")
    @Test
    void shouldProcessTemplatedEmailMessage() throws Exception {
        AMQPDataTemplatedMailEventModel data = AMQPDataTemplatedMailEventModel.builder()
                .template("confirm-user-registration")
                .params(Map.of("name", "John", "link", "http://localhost/verify"))
                .build();
        data.setTo("dest@example.com");
        data.setSubject("Welcome Registration");

        EmailSendRequestedEvent event = new EmailSendRequestedEvent("event-2", List.of("mail"), data);
        byte[] payload = objectMapper.writeValueAsBytes(event);
        Message message = new Message(payload, new MessageProperties());

        MimeMessage mimeMessage = new JavaMailSenderImpl().createMimeMessage();
        when(mailMessageService.prepareTemplatedMimeMessage(eq("dest@example.com"), eq("Welcome Registration"), eq("confirm-user-registration"), eq(false), any()))
                .thenReturn(mimeMessage);

        EmailEvent registered = mock(EmailEvent.class);
        when(registered.getEventId()).thenReturn(2L);
        when(eventService.register(event)).thenReturn(registered);

        listener.onReceiveMessage(message);

        verify(mailMessageService).prepareTemplatedMimeMessage(eq("dest@example.com"), eq("Welcome Registration"), eq("confirm-user-registration"), eq(false), any());
        var order = inOrder(mailMessageService, eventService, rabbitTemplate);
        order.verify(mailMessageService).sendEmail(mimeMessage);
        order.verify(eventService).markCompleted(2L);
        order.verify(eventService).appendLog(2L, EmailEventLogLevel.INFO, "Email sent successfully.");
        order.verify(rabbitTemplate).convertAndSend("email.sender", "email.send.completed",
                new EmailSendCompletedEvent("event-2", List.of("mail")));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldPublishCompletionWhenStatusOrLogCannotBeSaved(boolean statusUpdateFails) throws Exception {
        var data = AMQPDataSimpleMailEventModel.builder()
                .to("dest@example.com")
                .subject("Test")
                .body("Hello")
                .isHtml(false)
                .build();
        var event = new EmailSendRequestedEvent("event-log-error", List.of("mail"), data);
        var message = new Message(objectMapper.writeValueAsBytes(event), new MessageProperties());
        var mimeMessage = new JavaMailSenderImpl().createMimeMessage();
        var registered = mock(EmailEvent.class);
        when(registered.getEventId()).thenReturn(3L);
        when(eventService.register(event)).thenReturn(registered);
        when(mailMessageService.prepareSimpleMimeMessage("dest@example.com", "Test", "Hello", false, false))
                .thenReturn(mimeMessage);
        var failure = new DataIntegrityViolationException("Could not save success information");
        if (statusUpdateFails) {
            doThrow(failure).when(eventService).markCompleted(3L);
        } else {
            when(eventService.appendLog(3L, EmailEventLogLevel.INFO, "Email sent successfully."))
                    .thenThrow(failure);
        }

        listener.onReceiveMessage(message);

        verify(mailMessageService).sendEmail(mimeMessage);
        verify(rabbitTemplate).convertAndSend("email.sender", "email.send.completed",
                new EmailSendCompletedEvent("event-log-error", List.of("mail")));
    }

    @DisplayName("Should publish failure when the request has no mail data")
    @Test
    void shouldPublishFailureWhenDataIsMissing() throws Exception {
        EmailSendRequestedEvent event = new EmailSendRequestedEvent("event-3", List.of("mail"), null);
        Message message = new Message(objectMapper.writeValueAsBytes(event), new MessageProperties());

        listener.onReceiveMessage(message);

        verify(rabbitTemplate).convertAndSend("email.sender", "email.send.failed",
                new EmailSendFailedEvent("event-3", List.of("mail"), "Unknown type of AMQPEventModel", "IllegalArgumentException"));
    }

    @DisplayName("Should publish failure when payload is invalid JSON")
    @Test
    void shouldPublishFailureWhenPayloadIsInvalid() {
        Message message = new Message("invalid json".getBytes(), new MessageProperties());

        listener.onReceiveMessage(message);

        verify(rabbitTemplate).convertAndSend(eq("email.sender"), eq("email.send.failed"),
                argThat((EmailSendFailedEvent result) ->
                        result.getIdentifier() == null && result.getTags() == null
                                && result.getErrorMessage().contains("invalid")));
    }

    @DisplayName("Should publish failure when sending email throws")
    @Test
    void shouldPublishFailureWhenServiceThrows() throws Exception {
        AMQPDataSimpleMailEventModel data = AMQPDataSimpleMailEventModel.builder()
                .to("dest@example.com")
                .subject("Test Subject")
                .body("Hello Email")
                .isHtml(Boolean.FALSE)
                .build();

        EmailSendRequestedEvent event = new EmailSendRequestedEvent("event-4", List.of("mail"), data);
        byte[] payload = objectMapper.writeValueAsBytes(event);
        Message message = new Message(payload, new MessageProperties());

        when(mailMessageService.prepareSimpleMimeMessage("dest@example.com", "Test Subject", "Hello Email", false, false))
                .thenReturn(new JavaMailSenderImpl().createMimeMessage());
        doThrow(new RuntimeException("SMTP Server Down"))
                .when(mailMessageService).sendEmail(any(MimeMessage.class));

        listener.onReceiveMessage(message);

        verify(rabbitTemplate).convertAndSend("email.sender", "email.send.failed",
                new EmailSendFailedEvent("event-4", List.of("mail"), "SMTP Server Down", "RuntimeException"));
    }

    @Test
    void rejectsAnIdentifierThatAlreadyExists() throws Exception {
        EmailEvent existing = mock(EmailEvent.class);
        when(existing.getEventId()).thenReturn(42L);
        when(eventService.findByIdentifier("duplicate")).thenReturn(Optional.of(existing));

        receiveDuplicateRequest();

        verify(eventService, never()).register(any());
        verifyDuplicateRejection();
    }

    @Test
    void rejectsAnIdentifierRegisteredByAConcurrentDelivery() throws Exception {
        EmailEvent existing = mock(EmailEvent.class);
        when(existing.getEventId()).thenReturn(42L);
        when(eventService.findByIdentifier("duplicate")).thenReturn(Optional.empty(), Optional.of(existing));
        when(eventService.register(any())).thenThrow(new DataIntegrityViolationException("identifier already registered"));

        receiveDuplicateRequest();

        verifyDuplicateRejection();
    }

    private void receiveDuplicateRequest() throws Exception {
        var data = AMQPDataSimpleMailEventModel.builder().to("dest@example.com").build();
        var request = new EmailSendRequestedEvent("duplicate", List.of("mail"), data);
        listener.onReceiveMessage(new Message(objectMapper.writeValueAsBytes(request), new MessageProperties()));
    }

    private void verifyDuplicateRejection() {
        String reason = "Email send request rejected: identifier is already associated with another event.";
        verify(eventService).appendLog(42L, EmailEventLogLevel.WARN, reason);
        verify(rabbitTemplate).convertAndSend("email.sender", "email.send.failed",
                new EmailSendFailedEvent("duplicate", List.of("mail"), reason, "EmailIdentifierConflictException"));
        verifyNoInteractions(mailMessageService);
    }

    @Test
    void shouldSerializeVersionAndOmitNullFields() {
        var result = new EmailSendCompletedEvent("event-1", null);

        var json = objectMapper.valueToTree(result);
        assertEquals(1, json.get("version").asInt());
        assertEquals("event-1", json.get("identifier").asText());
        assertEquals(2, json.size());
        assertFalse(json.has("data"));
        assertFalse(json.has("message"));
    }

}
