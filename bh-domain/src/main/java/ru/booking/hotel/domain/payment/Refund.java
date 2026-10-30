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
public class Refund {

    UUID id;
    UUID paymentId;
    BigDecimal amount;
    String currency;
    RefundStatus status;
    String providerRefundRef;
    String reason;
    OffsetDateTime createdAt;
    OffsetDateTime updatedAt;

}
