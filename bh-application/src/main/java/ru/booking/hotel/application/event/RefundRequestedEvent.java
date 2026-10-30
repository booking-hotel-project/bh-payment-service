package ru.booking.hotel.application.event;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RefundRequestedEvent(
        UUID eventId,
        UUID bookingId,
        BigDecimal amount,
        String currency,
        String reason,
        OffsetDateTime occurredAt
) {
}
