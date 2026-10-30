package ru.booking.hotel.domain.payment;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Payment {

    UUID id;
    UUID bookingId;
    UUID userId;
    BigDecimal amount;
    String currency;
    PaymentStatus status;
    String provider;
    String providerRef;
    PaymentChannel channel;
    OffsetDateTime createdAt;
    OffsetDateTime updatedAt;

}
