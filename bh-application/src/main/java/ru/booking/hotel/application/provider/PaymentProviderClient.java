package ru.booking.hotel.application.provider;

import java.math.BigDecimal;
import java.util.UUID;

public interface PaymentProviderClient {

    String providerName();

    String initiatePayment(UUID paymentId, BigDecimal amount, String currency);

    String refundPayment(UUID paymentId, String providerRef, BigDecimal amount, String currency);
}
