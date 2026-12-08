package br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.services;

import br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.models.email.send.EmailSendRequestedEvent;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.entities.EmailEventLog;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.entities.EmailEventLogLevel;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.entities.EmailEvent;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.repositories.EmailEventLogRepository;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.repositories.EmailEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class EmailSendEventService {
    private final EmailEventRepository repository;
    private final EmailEventLogRepository logRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public EmailEvent register(EmailSendRequestedEvent request) {
        Assert.hasText(request.getIdentifier(), "Email event identifier is required");
        Assert.notNull(request.getData(), "Email event data is required");

        Set<String> tags = request.getTags() == null ? Set.of() : Set.copyOf(request.getTags());
        try {
            String data = objectMapper.writeValueAsString(request.getData());
            return repository.save(new EmailEvent(request.getIdentifier(), data, tags, Instant.now()));
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Email event data could not be serialized", e);
        }
    }

    @Transactional
    public void markCompleted(Long eventId) {
        findRequiredEvent(eventId).markCompleted();
    }

    @Transactional
    public EmailEventLog appendLog(Long eventId, EmailEventLogLevel level, String message) {
        Assert.notNull(level, "Email event log level is required");
        Assert.hasText(message, "Email event log message is required");

        return logRepository.save(new EmailEventLog(findRequiredEvent(eventId), Instant.now(), level, message));
    }

    @Transactional(readOnly = true)
    public Optional<EmailEvent> findByIdentifier(String identifier) {
        return repository.findByIdentifier(identifier);
    }

    private EmailEvent findRequiredEvent(Long eventId) {
        return repository.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown email event ID: " + eventId));
    }
}
