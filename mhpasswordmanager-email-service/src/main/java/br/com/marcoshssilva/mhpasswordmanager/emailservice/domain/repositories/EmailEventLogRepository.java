package br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.repositories;

import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.entities.EmailEventLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmailEventLogRepository extends JpaRepository<EmailEventLog, Long> {
    List<EmailEventLog> findByEventEventIdOrderByLogIdAsc(Long eventId);
}
