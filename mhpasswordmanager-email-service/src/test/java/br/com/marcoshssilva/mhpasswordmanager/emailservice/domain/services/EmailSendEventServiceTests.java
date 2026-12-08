package br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.services;

import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.AMQPDataSimpleMailEventModel;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.email.send.EmailSendRequestedEvent;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.entities.EmailEventLog;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.entities.EmailEventLogLevel;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.entities.EmailSendStatus;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.repositories.EmailEventLogRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import javax.persistence.EntityManager;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(EmailSendEventService.class)
@ImportAutoConfiguration(JacksonAutoConfiguration.class)
class EmailSendEventServiceTests {
    @Autowired
    private EmailSendEventService service;
    @Autowired
    private EmailEventLogRepository logRepository;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registersReadyEventWithJsonPayloadAndDistinctTags() throws Exception {
        var payload = AMQPDataSimpleMailEventModel.builder()
                .to("recipient@example.test")
                .subject("Test")
                .body("Test payload")
                .isHtml(false)
                .build();
        var event = service.register(new EmailSendRequestedEvent("request-1", List.of("mail", "mail"), payload));
        entityManager.flush();
        entityManager.clear();

        var stored = service.findByIdentifier("request-1").orElseThrow();

        assertNotNull(stored.getEventId());
        assertEquals(event.getEventId(), stored.getEventId());
        assertEquals(objectMapper.valueToTree(payload), objectMapper.readTree(stored.getData()));
        assertEquals(Set.of("mail"), stored.getTags());
        assertNotNull(stored.getEventDate());
        assertEquals(EmailSendStatus.READY, stored.getStatus());
        assertEquals(0, stored.getAttemptCount());
    }

    @Test
    void marksAnExistingEventAsCompleted() {
        var payload = AMQPDataSimpleMailEventModel.builder().to("recipient@example.test").build();
        var event = service.register(new EmailSendRequestedEvent("completed-request", List.of(), payload));

        service.markCompleted(event.getEventId());
        entityManager.flush();
        entityManager.clear();

        assertEquals(EmailSendStatus.COMPLETED, service.findByIdentifier("completed-request").orElseThrow().getStatus());
    }

    @Test
    void persistsLogsForAnEventInRegistrationOrder() {
        var payload = AMQPDataSimpleMailEventModel.builder().to("recipient@example.test").build();
        var event = service.register(new EmailSendRequestedEvent("request-with-logs", List.of(), payload));
        service.appendLog(event.getEventId(), EmailEventLogLevel.INFO, "Accepted");
        service.appendLog(event.getEventId(), EmailEventLogLevel.ERROR, "SMTP unavailable");
        entityManager.flush();
        entityManager.clear();

        var logs = logRepository.findByEventEventIdOrderByLogIdAsc(event.getEventId());
        assertEquals(List.of("Accepted", "SMTP unavailable"), logs.stream().map(EmailEventLog::getMessage).toList());
        assertEquals(EmailEventLogLevel.ERROR, logs.get(1).getLevel());
        assertNotNull(logs.get(1).getLoggedAt());
    }
}
