package br.com.marcoshssilva.mhpasswordmanager.emailservice.amqp.listeners;

import br.com.marcoshssilva.mhpasswordmanager.emailservice.configs.RabbitConfig;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.entities.EmailEvent;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.entities.EmailEventLogLevel;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.entities.EmailSendStatus;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.repositories.EmailEventLogRepository;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.repositories.EmailEventRepository;
import br.com.marcoshssilva.mhpasswordmanager.emailservice.domain.services.mail.FakeMailMessageServiceImpl;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.fridujo.rabbitmq.mock.compatibility.MockConnectionFactoryFactory;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;

import javax.mail.internet.MimeMessage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:email_send_flow;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"
})
@ActiveProfiles("test")
@Import(EmailSendFlowTests.RabbitMockConfiguration.class)
class EmailSendFlowTests {
    private static final String SIMPLE_EMAIL = """
            {"type":"SIMPLE","to":"recipient@example.test","subject":"Local test","body":"Hello","isHtml":false}
            """;
    private static final String MISSING_TEMPLATE_EMAIL = """
            {"type":"TEMPLATED","to":"recipient@example.test","subject":"Local test",
             "template":"email-send-flow-missing-template","params":{}}
            """;

    @Autowired
    private RabbitTemplate rabbit;
    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private EmailEventRepository events;
    @Autowired
    private EmailEventLogRepository logs;
    @MockBean
    private JwtDecoder jwtDecoder;
    @SpyBean
    private FakeMailMessageServiceImpl mail;

    @Test
    void publishesCompletionAndPersistsSuccessfulSend() throws IOException {
        publish("successful-send", "initial", SIMPLE_EMAIL);

        receive(RabbitConfig.SEND_COMPLETED, "successful-send", "initial");

        var event = events.findByIdentifier("successful-send").orElseThrow();
        assertThat(event.getStatus()).isEqualTo(EmailSendStatus.COMPLETED);
        assertThat(event.getTags()).isEqualTo(Set.of("initial"));
        assertThat(mapper.readTree(event.getData())).isEqualTo(mapper.readTree(SIMPLE_EMAIL));
        assertThat(logs.findByEventEventIdOrderByLogIdAsc(event.getEventId())).singleElement()
                .satisfies(log -> {
                    assertThat(log.getLevel()).isEqualTo(EmailEventLogLevel.INFO);
                    assertThat(log.getMessage()).isEqualTo("Email sent successfully.");
                });
        verify(mail).sendEmail(any(MimeMessage.class));
    }

    @Test
    void publishesFailureForMissingTemplate() throws IOException {
        publish("missing-template", "initial", MISSING_TEMPLATE_EMAIL);

        var result = receive(RabbitConfig.SEND_FAILED, "missing-template", "initial");

        assertThat(result.path("error").asText()).isEqualTo("TemplateInputException");
        assertThat(result.path("errorMessage").asText()).contains("email-send-flow-missing-template");
        assertThat(events.findByIdentifier("missing-template")).isPresent();
        verify(mail, never()).sendEmail(any(MimeMessage.class));
    }

    @Test
    void rejectsDuplicateIdentifierAndPreservesCompletedEvent() throws IOException {
        publish("duplicate-send", "initial", SIMPLE_EMAIL);
        receive(RabbitConfig.SEND_COMPLETED, "duplicate-send", "initial");
        Long originalEventId = events.findByIdentifier("duplicate-send").orElseThrow().getEventId();

        publish("duplicate-send", "duplicate", SIMPLE_EMAIL);

        var result = receive(RabbitConfig.SEND_FAILED, "duplicate-send", "duplicate");
        String reason = "Email send request rejected: identifier is already associated with another event.";
        assertThat(result.path("error").asText()).isEqualTo("EmailIdentifierConflictException");
        assertThat(result.path("errorMessage").asText()).isEqualTo(reason);

        assertThat(events.findByIdentifier("duplicate-send")).get()
                .returns(originalEventId, EmailEvent::getEventId)
                .returns(EmailSendStatus.COMPLETED, EmailEvent::getStatus);
        assertThat(logs.findByEventEventIdOrderByLogIdAsc(originalEventId)).satisfiesExactly(
                log -> assertThat(log.getLevel()).isEqualTo(EmailEventLogLevel.INFO),
                log -> {
                    assertThat(log.getLevel()).isEqualTo(EmailEventLogLevel.WARN);
                    assertThat(log.getMessage()).isEqualTo(reason);
                });
        verify(mail).sendEmail(any(MimeMessage.class));
    }

    private void publish(String identifier, String tag, String data) {
        String json = """
                {"identifier":"%s","tags":["%s"],"data":%s}
                """.formatted(identifier, tag, data);
        rabbit.send(RabbitConfig.EXCHANGE, RabbitConfig.SEND_REQUESTED,
                MessageBuilder.withBody(json.getBytes(StandardCharsets.UTF_8))
                        .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                        .build());
    }

    private JsonNode receive(String queue, String identifier, String tag) throws IOException {
        var reply = await("result on " + queue).atMost(Duration.ofSeconds(5))
                .until(() -> rabbit.receive(queue), Objects::nonNull);
        JsonNode result = mapper.readTree(reply.getBody());
        assertThat(result.path("identifier").asText()).isEqualTo(identifier);
        assertThat(result.path("tags").get(0).asText()).isEqualTo(tag);
        assertThat(result.path("version").asInt()).isEqualTo(1);
        assertThat(result.has("data")).isFalse();
        return result;
    }

    @TestConfiguration
    static class RabbitMockConfiguration {
        @Bean
        ConnectionFactory connectionFactory() {
            return new CachingConnectionFactory(MockConnectionFactoryFactory.build());
        }
    }
}
