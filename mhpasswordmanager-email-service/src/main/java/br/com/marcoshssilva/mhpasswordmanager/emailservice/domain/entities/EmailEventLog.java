package br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.entities;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "email_events_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EmailEventLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "log_id")
    private Long logId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private EmailEvent event;

    @Column(name = "logged_at", nullable = false, columnDefinition = "timestamp with time zone")
    private Instant loggedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private EmailEventLogLevel level;

    @Column(nullable = false, columnDefinition = "text")
    private String message;

    public EmailEventLog(EmailEvent event, Instant loggedAt, EmailEventLogLevel level, String message) {
        this.event = event;
        this.loggedAt = loggedAt;
        this.level = level;
        this.message = message;
    }
}
