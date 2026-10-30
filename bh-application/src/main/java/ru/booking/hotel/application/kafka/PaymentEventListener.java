package ru.booking.hotel.application.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import ru.booking.hotel.application.event.PaymentRequestedEvent;
import ru.booking.hotel.application.event.RefundRequestedEvent;
import ru.booking.hotel.application.service.PaymentApplicationService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PaymentEventListener {

    ObjectMapper objectMapper;
    PaymentApplicationService paymentApplicationService;

    @KafkaListener(
            topics = "${app.kafka.topics.payment-requested}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onPaymentRequested(String payload) {
        PaymentRequestedEvent event = readEvent(payload, PaymentRequestedEvent.class);
        if (event == null || event.bookingId() == null) {
            return;
        }

        try {
            paymentApplicationService.handlePaymentRequested(
                    event.bookingId(),
                    event.userId(),
                    event.amount(),
                    event.currency()
            );
        } catch (Exception ex) {
            log.error("Ошибка обработки payment.requested для bookingId={}", event.bookingId(), ex);
            throw ex;
        }
    }

    @KafkaListener(
            topics = "${app.kafka.topics.refund-requested}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onRefundRequested(String payload) {
        RefundRequestedEvent event = readEvent(payload, RefundRequestedEvent.class);
        if (event == null || event.bookingId() == null) {
            return;
        }

        try {
            paymentApplicationService.handleRefundRequested(
                    event.bookingId(),
                    event.amount(),
                    event.currency(),
                    event.reason()
            );
        } catch (Exception ex) {
            log.error("Ошибка обработки refund.requested для bookingId={}", event.bookingId(), ex);
            throw ex;
        }
    }

    private <T> T readEvent(String payload, Class<T> eventType) {
        try {
            return objectMapper.readValue(payload, eventType);
        } catch (Exception ex) {
            log.error("Не удалось прочитать событие {}: {}", eventType.getSimpleName(), payload, ex);
            return null;
        }
    }
}
