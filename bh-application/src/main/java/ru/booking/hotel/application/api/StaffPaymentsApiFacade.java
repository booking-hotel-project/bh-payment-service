package ru.booking.hotel.application.api;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import ru.booking.hotel.application.api.payment.api.StaffPaymentsApiDelegate;
import ru.booking.hotel.application.api.payment.model.CreateStaffPaymentRequest;
import ru.booking.hotel.application.api.payment.model.PaymentResponse;
import ru.booking.hotel.application.security.CurrentUserProvider;
import ru.booking.hotel.application.service.PaymentApplicationService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StaffPaymentsApiFacade implements StaffPaymentsApiDelegate {

    PaymentApplicationService paymentApplicationService;
    CurrentUserProvider currentUserProvider;

    @Override
    public ResponseEntity<PaymentResponse> createStaffPayment(
            CreateStaffPaymentRequest createStaffPaymentRequest) {
        currentUserProvider.requireStaff();

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paymentApplicationService.createStaffPayment(createStaffPaymentRequest));
    }

    @Override
    public ResponseEntity<PaymentResponse> getStaffPayment(UUID bookingId) {
        currentUserProvider.requireStaff();

        return ResponseEntity.ok(paymentApplicationService.getByBookingId(bookingId));
    }
}
