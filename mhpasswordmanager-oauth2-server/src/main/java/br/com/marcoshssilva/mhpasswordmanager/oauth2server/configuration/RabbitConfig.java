package br.com.marcoshssilva.mhpasswordmanager.oauth2server.configuration;

import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {
    public static final String EXCHANGE = "email.sender";
    public static final String SEND_REQUESTED = "email.send.requested";
    public static final String SEND_COMPLETED = "email.send.completed";
    public static final String SEND_FAILED = "email.send.failed";

    @Bean
    public Queue sendRequestedQueue() {
        return QueueBuilder.durable(SEND_REQUESTED)
                .withArgument("x-queue-type", "classic")
                .build();
    }

    @Bean
    public Queue sendCompletedQueue() {
        return QueueBuilder.durable(SEND_COMPLETED)
                .withArgument("x-queue-type", "classic")
                .build();
    }

    @Bean
    public Queue sendFailedQueue() {
        return QueueBuilder.durable(SEND_FAILED)
                .withArgument("x-queue-type", "classic")
                .build();
    }

    @Bean
    public TopicExchange emailSenderExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Binding sendRequestedBinding(Queue sendRequestedQueue, TopicExchange emailSenderExchange) {
        return BindingBuilder.bind(sendRequestedQueue).to(emailSenderExchange).with(SEND_REQUESTED);
    }

    @Bean
    public Binding sendCompletedBinding(Queue sendCompletedQueue, TopicExchange emailSenderExchange) {
        return BindingBuilder.bind(sendCompletedQueue).to(emailSenderExchange).with(SEND_COMPLETED);
    }

    @Bean
    public Binding sendFailedBinding(Queue sendFailedQueue, TopicExchange emailSenderExchange) {
        return BindingBuilder.bind(sendFailedQueue).to(emailSenderExchange).with(SEND_FAILED);
    }

    @Bean
    public MessageConverter converter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public AmqpTemplate amqpTemplate(ConnectionFactory connectionFactory, MessageConverter converter) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setMessageConverter(converter);
        return rabbitTemplate;
    }

}
