package ru.booking.hotel.application.event;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PaymentFailedEvent(
        UUID eventId,
        UUID bookingId,
        UUID userId,
        UUID paymentId,
        String reasonCode,
        String message,
        OffsetDateTime occurredAt
) {
}
