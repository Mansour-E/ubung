package de.medipolis.integration.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    public static final String PHARMACY_QUEUE    = "pharmacy.production.orders";
    public static final String PHARMACY_DLQ      = "pharmacy.production.orders.dlq";
    public static final String PHARMACY_EXCHANGE = "pharmacy.exchange";
    public static final String PHARMACY_DLX      = "pharmacy.dead-letter.exchange";

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(PHARMACY_DLX);
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(PHARMACY_DLQ).build();
    }

    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder
                .bind(deadLetterQueue())
                .to(deadLetterExchange())
                .with(PHARMACY_DLQ);
    }

    @Bean
    public DirectExchange pharmacyExchange() {
        return new DirectExchange(PHARMACY_EXCHANGE);
    }

    @Bean
    public Queue pharmacyQueue() {
        return QueueBuilder.durable(PHARMACY_QUEUE)
                .withArgument("x-dead-letter-exchange", PHARMACY_DLX)

                // ❌ BUG #4: Der Routing-Key fuer die Dead Letter Queue fehlt!
                // WARUM: RabbitMQ weiss zwar welcher Exchange die toten Nachrichten
                //        bekommen soll (PHARMACY_DLX), aber nicht unter welchem
                //        Routing-Key sie dort abgelegt werden sollen.
                //        Ohne diesen Key landen abgelehnte Nachrichten im Nichts
                //        und gehen VERLOREN — im Gesundheitswesen absolut inakzeptabel.
                //
                // ✅ SOLUTION: Diese Zeile einkommentieren:
                // .withArgument("x-dead-letter-routing-key", PHARMACY_DLQ)
                //
                // Danach: Abgelehnte Nachrichten landen sauber in pharmacy.production.orders.dlq
                // und der 2nd-Level-Support kann sie dort finden und manuell nachverarbeiten.

                .withArgument("x-message-ttl", 60000)
                .build();
    }

    @Bean
    public Binding pharmacyBinding() {
        return BindingBuilder
                .bind(pharmacyQueue())
                .to(pharmacyExchange())
                .with(PHARMACY_QUEUE);
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }
}
