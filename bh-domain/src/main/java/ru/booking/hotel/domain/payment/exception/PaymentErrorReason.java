package ru.booking.hotel.domain.payment.exception;

import java.util.UUID;

import ru.booking.hotel.domain.error.AbstractErrorReason;
import ru.booking.hotel.domain.error.ErrorReason;
import ru.booking.hotel.domain.payment.PaymentStatus;

import lombok.Builder;

public abstract class PaymentErrorReason extends AbstractErrorReason implements ErrorReason {

    @Builder
    public final static class PaymentNotFoundByBookingErrorReason extends PaymentErrorReason {
        public UUID bookingId;
        {
            template("Платёж по брони ${bookingId} не найден");
        }
    }

    @Builder
    public final static class PaymentNotFoundByProviderRefErrorReason extends PaymentErrorReason {
        public String providerRef;
        {
            template("Платёж с providerRef=${providerRef} не найден");
        }
    }

    @Builder
    public final static class InvalidPaymentStatusTransitionErrorReason extends PaymentErrorReason {
        public UUID id;
        public PaymentStatus status;
        public String action;
        {
            template("Действие ${action} невозможно для платежа ${id} в статусе ${status}");
        }
    }

    @Builder
    public final static class InvoiceNotFoundErrorReason extends PaymentErrorReason {
        public UUID bookingId;
        {
            template("Счёт по брони ${bookingId} не найден");
        }
    }
}
