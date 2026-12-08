package br.com.marcoshssilva.mhpasswordmanager.oauth2server.domain.service.impl;

import br.com.marcoshssilva.mhpasswordmanager.oauth2server.configuration.RabbitConfig;
import br.com.marcoshssilva.mhpasswordmanager.oauth2server.domain.exceptions.FailSendEmailException;
import br.com.marcoshssilva.mhpasswordmanager.oauth2server.domain.models.AMQPDataTemplatedMailEventModel;
import br.com.marcoshssilva.mhpasswordmanager.oauth2server.domain.models.AMQPMailEventModel;
import br.com.marcoshssilva.mhpasswordmanager.oauth2server.domain.models.RegisteredUserCheckMailVerificationMessage;
import br.com.marcoshssilva.mhpasswordmanager.oauth2server.domain.models.RegisteredUserKeyVerificationMailMessage;
import br.com.marcoshssilva.mhpasswordmanager.oauth2server.domain.service.SendEmailService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class SendEmailServiceImpl implements SendEmailService {
    private static final DateTimeFormatter IDENTIFIER_TIMESTAMP =
            DateTimeFormatter.ofPattern("uuuuMMddHHmmssSSSSSS", Locale.ROOT).withZone(ZoneOffset.UTC);

    private final RabbitTemplate rabbitTemplate;

    @Override
    public void sendEmailRecoveryPassword(RegisteredUserKeyVerificationMailMessage message) throws FailSendEmailException {
        HashMap<String, Serializable> params = new HashMap<>();

        params.put("name", message.getName());
        params.put("code", message.getCode());

        sendMailByMessaging(AMQPMailEventModel.builder()
                .data(AMQPDataTemplatedMailEventModel.builder()
                        .template("confirm-recovery-code")
                        .to(message.getEmail())
                        .subject(String.format("%s, aqui está seu código de confirmação", message.getName()))
                        .params(params)
                        .build())
                .build());
    }

    @Override
    public void sendEmailVerifyAccount(RegisteredUserCheckMailVerificationMessage message) throws FailSendEmailException {
        HashMap<String, Serializable> params = new HashMap<>();

        params.put("mail", message.getEmail());
        params.put("name", message.getName());
        params.put("link", message.getLink());

        sendMailByMessaging(AMQPMailEventModel.builder()
                .data(AMQPDataTemplatedMailEventModel.builder()
                        .template("confirm-user-registration")
                        .to(message.getEmail())
                        .subject("Sua conta em PasswordManager está registrada!")
                        .params(params)
                        .build())
                .build());
    }

    public void sendMailByMessaging(AMQPMailEventModel messageData) throws FailSendEmailException {
        try {
            if (messageData.getIdentifier() == null) {
                String timestamp = IDENTIFIER_TIMESTAMP.format(Instant.now());
                String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
                messageData.setIdentifier("oauth2-server-" + timestamp + "-" + suffix);
            }
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.SEND_REQUESTED, messageData);
        } catch (Exception e) {
            throw new FailSendEmailException(e.getMessage(), e);
        }
    }
}
