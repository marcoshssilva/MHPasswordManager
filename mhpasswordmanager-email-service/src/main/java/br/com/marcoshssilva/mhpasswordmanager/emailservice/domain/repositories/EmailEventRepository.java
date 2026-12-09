package br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.repositories;

import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.entities.EmailEvent;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmailEventRepository extends JpaRepository<EmailEvent, Long> {
    @EntityGraph(attributePaths = "tags")
    Optional<EmailEvent> findByIdentifier(String identifier);
}
