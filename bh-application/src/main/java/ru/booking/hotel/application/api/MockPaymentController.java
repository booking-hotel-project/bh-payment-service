package ru.booking.hotel.application.api;

import java.util.Set;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import ru.booking.hotel.application.api.payment.model.PaymentResponse;
import ru.booking.hotel.application.security.CurrentUserProvider;
import ru.booking.hotel.application.service.PaymentApplicationService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RestController
@RequestMapping("/api/v1/payment/mock")
@RequiredArgsConstructor
@Tag(name = "Mock Payments", description = "Имитация оплаты для локального стенда")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class MockPaymentController {

    PaymentApplicationService paymentApplicationService;
    CurrentUserProvider currentUserProvider;

    @PostMapping("/bookings/{bookingId}/pay")
    @Operation(summary = "Оплатить бронь (mock)")
    public ResponseEntity<PaymentResponse> pay(@PathVariable("bookingId") UUID bookingId) {
        UUID requesterId = currentUserProvider.requireUserId();
        Set<String> roles = currentUserProvider.roles();
        return ResponseEntity.ok(paymentApplicationService.mockPay(bookingId, requesterId, roles));
    }
}
