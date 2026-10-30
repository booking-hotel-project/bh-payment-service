package ru.booking.hotel.application.provider;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "mock", matchIfMissing = true)
public class MockPaymentProviderClient implements PaymentProviderClient {

    @Override
    public String providerName() {
        return "MOCK";
    }

    @Override
    public String initiatePayment(UUID paymentId, BigDecimal amount, String currency) {
        String providerRef = "mock-pay-" + UUID.randomUUID();
        log.info(
                "Mock провайдер: создана транзакция paymentId={}, amount={} {}, providerRef={}",
                paymentId,
                amount,
                currency,
                providerRef
        );
        return providerRef;
    }

    @Override
    public String refundPayment(
            UUID paymentId, String providerRef, BigDecimal amount, String currency) {
        String refundRef = "mock-refund-" + UUID.randomUUID();
        log.info(
                "Mock провайдер: возврат по paymentId={}, providerRef={}, amount={} {}, refundRef={}",
                paymentId,
                providerRef,
                amount,
                currency,
                refundRef
        );
        return refundRef;
    }
}
