package br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.entities;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Type;

import javax.persistence.CollectionTable;
import javax.persistence.Column;
import javax.persistence.ElementCollection;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.Table;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "email_events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EmailEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "event_id")
    private Long eventId;

    @Column(nullable = false, unique = true, columnDefinition = "text")
    private String identifier;

    @Type(type = "br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.repositories.type.JsonbType")
    @Column(nullable = false, columnDefinition = "jsonb")
    private String data;

    @ElementCollection
    @CollectionTable(name = "email_events_tags", joinColumns = @JoinColumn(name = "event_id"))
    @Column(name = "tag", nullable = false, columnDefinition = "text")
    private Set<String> tags = new HashSet<>();

    @Column(name = "event_date", nullable = false, columnDefinition = "timestamp with time zone")
    private Instant eventDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private EmailSendStatus status;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    public EmailEvent(String identifier, String data, Set<String> tags, Instant eventDate) {
        this.identifier = identifier;
        this.data = data;
        this.tags.addAll(tags);
        this.eventDate = eventDate;
        this.status = EmailSendStatus.READY;
    }

    public void markCompleted() {
        status = EmailSendStatus.COMPLETED;
    }

    public Set<String> getTags() {
        return Set.copyOf(tags);
    }
}
