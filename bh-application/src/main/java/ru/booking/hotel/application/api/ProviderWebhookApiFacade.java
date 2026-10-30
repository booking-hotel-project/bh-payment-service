package ru.booking.hotel.application.api;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import ru.booking.hotel.application.api.payment.api.ProviderWebhookApiDelegate;
import ru.booking.hotel.application.api.payment.model.PaymentResponse;
import ru.booking.hotel.application.api.payment.model.PaymentWebhookRequest;
import ru.booking.hotel.application.service.PaymentApplicationService;
import ru.booking.hotel.domain.error.SecurityErrorReason;
import ru.booking.hotel.domain.error.UnauthorizedException;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProviderWebhookApiFacade implements ProviderWebhookApiDelegate {

    final PaymentApplicationService paymentApplicationService;

    @Value("${app.payment.webhook-secret}")
    String webhookSecret;

    @Override
    public ResponseEntity<PaymentResponse> paymentWebhook(
            String xProviderSecret, PaymentWebhookRequest paymentWebhookRequest) {
        if (!secretMatches(xProviderSecret)) {
            log.warn("Webhook с неверным секретом отклонён");
            throw new UnauthorizedException(SecurityErrorReason.UnauthorizedErrorReason.builder().build());
        }

        return ResponseEntity.ok(paymentApplicationService.handleWebhook(paymentWebhookRequest));
    }

    private boolean secretMatches(String providedSecret) {
        if (providedSecret == null || webhookSecret == null) {
            return false;
        }
        return MessageDigest.isEqual(
                providedSecret.getBytes(StandardCharsets.UTF_8),
                webhookSecret.getBytes(StandardCharsets.UTF_8)
        );
    }
}
