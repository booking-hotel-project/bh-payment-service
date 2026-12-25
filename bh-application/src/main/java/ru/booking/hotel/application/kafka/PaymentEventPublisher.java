package ru.booking.hotel.application.kafka;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import ru.booking.hotel.application.event.PaymentCompletedEvent;
import ru.booking.hotel.application.event.PaymentFailedEvent;
import ru.booking.hotel.application.event.RefundCompletedEvent;
import ru.booking.hotel.application.event.RefundFailedEvent;
import ru.booking.hotel.domain.payment.Payment;
import ru.booking.hotel.domain.payment.Refund;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PaymentEventPublisher {

    final ObjectMapper objectMapper;
    final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${app.kafka.topics.payment-completed}")
    String paymentCompletedTopic;

    @Value("${app.kafka.topics.payment-failed}")
    String paymentFailedTopic;

    @Value("${app.kafka.topics.refund-completed}")
    String refundCompletedTopic;

    @Value("${app.kafka.topics.refund-failed}")
    String refundFailedTopic;

    public void publishPaymentCompleted(Payment payment) {
        publish(
                paymentCompletedTopic,
                payment.getBookingId(),
                new PaymentCompletedEvent(
                        UUID.randomUUID(),
                        payment.getBookingId(),
                        payment.getUserId(),
                        payment.getId(),
                        payment.getAmount(),
                        payment.getCurrency(),
                        OffsetDateTime.now()
                )
        );
    }

    public void publishPaymentFailed(Payment payment, String reasonCode, String message) {
        publish(
                paymentFailedTopic,
                payment.getBookingId(),
                new PaymentFailedEvent(
                        UUID.randomUUID(),
                        payment.getBookingId(),
                        payment.getUserId(),
                        payment.getId(),
                        reasonCode,
                        message,
                        OffsetDateTime.now()
                )
        );
    }

    public void publishRefundCompleted(Refund refund, Payment payment) {
        publish(
                refundCompletedTopic,
                payment.getBookingId(),
                new RefundCompletedEvent(
                        UUID.randomUUID(),
                        refund.getId(),
                        payment.getId(),
                        payment.getBookingId(),
                        payment.getUserId(),
                        refund.getAmount(),
                        refund.getCurrency(),
                        OffsetDateTime.now()
                )
        );
    }

    public void publishRefundFailed(Payment payment, String reasonCode, String message) {
        publish(
                refundFailedTopic,
                payment.getBookingId(),
                new RefundFailedEvent(
                        UUID.randomUUID(),
                        payment.getBookingId(),
                        payment.getId(),
                        reasonCode,
                        message,
                        OffsetDateTime.now()
                )
        );
    }

    private void publish(String topic, UUID key, Object event) {
        String keyValue = key == null ? "unknown" : key.toString();
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(topic, keyValue, payload)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Не удалось отправить событие в {}: {}", topic, payload, ex);
                        } else {
                            log.info("Событие отправлено в {}: {}", topic, payload);
                        }
                    });
        } catch (Exception ex) {
            log.error("Не удалось сериализовать событие для {}: {}", topic, event, ex);
        }
    }
}
