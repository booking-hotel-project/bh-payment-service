package ru.booking.hotel.application.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
@EnableKafka
public class PaymentKafkaConfig {

    @Bean
    public NewTopic paymentRequestedTopic(
            @Value("${app.kafka.topics.payment-requested}") String name) {
        return topic(name);
    }

    @Bean
    public NewTopic paymentCompletedTopic(
            @Value("${app.kafka.topics.payment-completed}") String name) {
        return topic(name);
    }

    @Bean
    public NewTopic paymentFailedTopic(
            @Value("${app.kafka.topics.payment-failed}") String name) {
        return topic(name);
    }

    @Bean
    public NewTopic refundRequestedTopic(
            @Value("${app.kafka.topics.refund-requested}") String name) {
        return topic(name);
    }

    @Bean
    public NewTopic refundCompletedTopic(
            @Value("${app.kafka.topics.refund-completed}") String name) {
        return topic(name);
    }

    @Bean
    public NewTopic refundFailedTopic(
            @Value("${app.kafka.topics.refund-failed}") String name) {
        return topic(name);
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler() {
        return new DefaultErrorHandler(new FixedBackOff(1000L, 3L));
    }

    private NewTopic topic(String name) {
        return TopicBuilder.name(name)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
