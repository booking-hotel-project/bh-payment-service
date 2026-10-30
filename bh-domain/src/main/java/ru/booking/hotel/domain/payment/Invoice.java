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
public class Invoice {

    UUID id;
    UUID bookingId;
    String number;
    BigDecimal amount;
    String currency;
    InvoiceStatus status;
    OffsetDateTime issuedAt;
    OffsetDateTime paidAt;

}
