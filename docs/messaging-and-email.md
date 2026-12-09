# Messaging and email

## Account-related email

OAuth2 Server publishes email events for account verification and password
recovery. The events contain template names and parameters, such as the
verification link or recovery code. Email Service consumes events from the
durable queue `email.send.requested` and renders and sends each message using
the configured delivery mode. Both services declare the `email.sender` topic
exchange, and the Docker RabbitMQ tool imports the same definitions at startup.

| Routing key and queue | Producer | Purpose |
|---|---|---|
| `email.send.requested` | OAuth2 Server | Request an email send. |
| `email.send.completed` | Email Service | Report that the delivery service returned successfully. |
| `email.send.failed` | Email Service | Report a parsing, rendering, or sending error. |

Results carry the original `identifier` and `tags` when available, with a
fixed `version` of `1`. Failed results include the exception message in
`errorMessage` and the exception type in `error`. Null fields are omitted.
In `fake-mail` mode a completed result means that
the service logged the message. The result queues have no application
consumers yet.

Before upgrading an existing broker, let the previous consumers drain
`email.send-event` and coordinate the publisher and consumer rollout. RabbitMQ
does not move existing messages when the new topology is declared.

## File encryption events

File processing uses the `files.events` exchange with these routing keys:

| Routing key | Producer | Consumer | Purpose |
|---|---|---|---|
| `file.encryption.requested` | File Service | Password Service | Encrypt a staged file using the vault's public key. |
| `file.encryption.completed` | Password Service | File Service | Report the temporary S3 object containing the encrypted file. |
| `file.encryption.failed` | Password Service | File Service | Report an encryption failure and its error. |

The full upload and encryption lifecycle is documented in
[Asynchronous file encryption](file-encryption.md).

## Related implementation

| Area | Source |
|---|---|
| Account email event producer | [SendEmailServiceImpl](../mhpasswordmanager-oauth2-server/src/main/java/br/com/marcoshssilva/mhpasswordmanager/oauth2server/domain/service/impl/SendEmailServiceImpl.java) |
| Email event consumer | [QueueListenerEventMailMessage](../mhpasswordmanager-email-service/src/main/java/br/com/marcoshssilva/mhpasswordmanager/emailservice/amqp/listeners/QueueListenerEventMailMessage.java) |
| SMTP delivery implementation | [SMTPMailMessageServiceImpl](../mhpasswordmanager-email-service/src/main/java/br/com/marcoshssilva/mhpasswordmanager/emailservice/domain/services/mail/SMTPMailMessageServiceImpl.java) |
| File encryption event producer/consumer | [FileProcessingWorkerQueue](../mhpasswordmanager-file-service/src/main/java/br/com/marcoshssilva/mhpasswordmanager/fileservice/amqp/queues/FileProcessingWorkerQueue.java), [FileEncryptionWorkerQueue](../mhpasswordmanager-password-service/src/main/java/br/com/marcoshssilva/mhpasswordmanager/passwordservice/amqp/queues/FileEncryptionWorkerQueue.java) |
