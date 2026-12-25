package ru.booking.hotel.application.event;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PaymentCompletedEvent(
        UUID eventId,
        UUID bookingId,
        UUID userId,
        UUID paymentId,
        BigDecimal amount,
        String currency,
        OffsetDateTime occurredAt
) {
}
