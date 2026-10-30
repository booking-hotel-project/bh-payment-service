package ru.booking.hotel.application.service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ru.booking.hotel.application.api.payment.model.CreateStaffPaymentRequest;
import ru.booking.hotel.application.api.payment.model.PaymentWebhookRequest;
import ru.booking.hotel.application.kafka.PaymentEventPublisher;
import ru.booking.hotel.application.provider.PaymentProviderClient;
import ru.booking.hotel.domain.payment.Invoice;
import ru.booking.hotel.domain.payment.InvoiceRepository;
import ru.booking.hotel.domain.payment.InvoiceStatus;
import ru.booking.hotel.domain.payment.Payment;
import ru.booking.hotel.domain.payment.PaymentChannel;
import ru.booking.hotel.domain.payment.PaymentRepository;
import ru.booking.hotel.domain.payment.PaymentStatus;
import ru.booking.hotel.domain.payment.Refund;
import ru.booking.hotel.domain.payment.RefundRepository;
import ru.booking.hotel.domain.payment.RefundStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentApplicationServiceTest {

    private static final UUID BOOKING_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID USER_ID = UUID.fromString("99999999-9999-4999-8999-999999999999");
    private static final UUID PAYMENT_ID = UUID.fromString("aaaaaaaa-1111-4111-8111-111111111111");
    private static final String PROVIDER_REF = "mock-pay-ref";

    @Mock
    PaymentRepository paymentRepository;

    @Mock
    RefundRepository refundRepository;

    @Mock
    InvoiceRepository invoiceRepository;

    @Mock
    PaymentProviderClient paymentProviderClient;

    @Mock
    PaymentEventPublisher eventPublisher;

    @InjectMocks
    PaymentApplicationService service;

    @Test
    void paymentRequestedCreatesPendingPaymentAndInvoice() {
        when(paymentRepository.findByBookingId(BOOKING_ID)).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            payment.setId(PAYMENT_ID);
            return payment;
        });
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice invoice = invocation.getArgument(0);
            invoice.setId(UUID.randomUUID());
            return invoice;
        });
        lenient().when(invoiceRepository.findByBookingId(BOOKING_ID))
                .thenReturn(Optional.of(invoice(InvoiceStatus.ISSUED)));
        when(paymentProviderClient.providerName()).thenReturn("MOCK");
        when(paymentProviderClient.initiatePayment(PAYMENT_ID, amount(), "RUB"))
                .thenReturn(PROVIDER_REF);
        when(paymentRepository.update(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.handlePaymentRequested(BOOKING_ID, USER_ID, amount(), "RUB");

        assertEquals(PaymentStatus.PENDING.name(), response.getStatus().getValue());
        assertEquals(PROVIDER_REF, response.getProviderRef().get());
        verify(invoiceRepository).save(any(Invoice.class));
        verify(eventPublisher, never()).publishPaymentCompleted(any());
    }

    @Test
    void completedWebhookCompletesPaymentAndPublishesEvent() {
        Payment payment = payment(PaymentStatus.PENDING);
        payment.setProviderRef(PROVIDER_REF);
        Invoice invoice = invoice(InvoiceStatus.ISSUED);
        when(paymentRepository.findByProviderRef(PROVIDER_REF)).thenReturn(Optional.of(payment));
        when(paymentRepository.update(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(invoiceRepository.findByBookingId(BOOKING_ID)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.update(any(Invoice.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.handleWebhook(webhook("COMPLETED"));

        assertEquals(PaymentStatus.COMPLETED.name(), response.getStatus().getValue());
        assertEquals(InvoiceStatus.PAID, invoice.getStatus());
        verify(eventPublisher).publishPaymentCompleted(payment);
    }

    @Test
    void failedWebhookFailsPaymentAndPublishesEvent() {
        Payment payment = payment(PaymentStatus.PENDING);
        payment.setProviderRef(PROVIDER_REF);
        Invoice invoice = invoice(InvoiceStatus.ISSUED);
        when(paymentRepository.findByProviderRef(PROVIDER_REF)).thenReturn(Optional.of(payment));
        when(paymentRepository.update(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(invoiceRepository.findByBookingId(BOOKING_ID)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.update(any(Invoice.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.handleWebhook(webhook("FAILED"));

        assertEquals(PaymentStatus.FAILED.name(), response.getStatus().getValue());
        assertEquals(InvoiceStatus.CANCELLED, invoice.getStatus());
        verify(eventPublisher).publishPaymentFailed(eq(payment), eq("PROVIDER_DECLINED"), any());
    }

    @Test
    void refundRequestedRefundsCompletedPayment() {
        Payment payment = payment(PaymentStatus.COMPLETED);
        payment.setProviderRef(PROVIDER_REF);
        Invoice invoice = invoice(InvoiceStatus.PAID);
        when(paymentRepository.findByBookingId(BOOKING_ID)).thenReturn(Optional.of(payment));
        when(paymentRepository.update(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(refundRepository.save(any(Refund.class))).thenAnswer(invocation -> {
            Refund refund = invocation.getArgument(0);
            refund.setId(UUID.randomUUID());
            return refund;
        });
        when(refundRepository.update(any(Refund.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(invoiceRepository.findByBookingId(BOOKING_ID)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.update(any(Invoice.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(paymentProviderClient.refundPayment(PAYMENT_ID, PROVIDER_REF, amount(), "RUB"))
                .thenReturn("mock-refund-ref");

        service.handleRefundRequested(BOOKING_ID, amount(), "RUB", "Отмена");

        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        assertEquals(InvoiceStatus.CANCELLED, invoice.getStatus());
        verify(eventPublisher).publishRefundCompleted(any(Refund.class), eq(payment));
    }

    @Test
    void staffPaymentCompletesPendingPayment() {
        Payment payment = payment(PaymentStatus.PENDING);
        Invoice invoice = invoice(InvoiceStatus.ISSUED);
        when(paymentRepository.findByBookingId(BOOKING_ID)).thenReturn(Optional.of(payment));
        when(paymentRepository.update(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(invoiceRepository.findByBookingId(BOOKING_ID)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.update(any(Invoice.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CreateStaffPaymentRequest request = new CreateStaffPaymentRequest()
                .bookingId(BOOKING_ID)
                .amount(amount())
                .currency("RUB")
                .channel(CreateStaffPaymentRequest.ChannelEnum.CASH);

        var response = service.createStaffPayment(request);

        assertEquals(PaymentStatus.COMPLETED.name(), response.getStatus().getValue());
        assertEquals(PaymentChannel.CASH, payment.getChannel());
        assertEquals(InvoiceStatus.PAID, invoice.getStatus());
        verify(eventPublisher).publishPaymentCompleted(payment);
    }

    @Test
    void duplicatePaymentRequestedIsIdempotent() {
        Payment payment = payment(PaymentStatus.PENDING);
        when(paymentRepository.findByBookingId(BOOKING_ID)).thenReturn(Optional.of(payment));
        when(invoiceRepository.findByBookingId(BOOKING_ID))
                .thenReturn(Optional.of(invoice(InvoiceStatus.ISSUED)));

        service.handlePaymentRequested(BOOKING_ID, USER_ID, amount(), "RUB");

        verify(paymentRepository, never()).save(any());
        verifyNoInteractions(paymentProviderClient);
        verifyNoInteractions(eventPublisher);
    }

    private Payment payment(PaymentStatus status) {
        OffsetDateTime now = OffsetDateTime.now();
        return Payment.builder()
                .id(PAYMENT_ID)
                .bookingId(BOOKING_ID)
                .userId(USER_ID)
                .amount(amount())
                .currency("RUB")
                .status(status)
                .provider("MOCK")
                .channel(PaymentChannel.ONLINE)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    private Invoice invoice(InvoiceStatus status) {
        return Invoice.builder()
                .id(UUID.randomUUID())
                .bookingId(BOOKING_ID)
                .number("INV-20261026-11111111")
                .amount(amount())
                .currency("RUB")
                .status(status)
                .issuedAt(OffsetDateTime.now())
                .build();
    }

    private PaymentWebhookRequest webhook(String status) {
        PaymentWebhookRequest request = new PaymentWebhookRequest();
        request.setProviderRef(PROVIDER_REF);
        request.setStatus(PaymentWebhookRequest.StatusEnum.fromValue(status));
        request.setReason("test");
        return request;
    }

    private BigDecimal amount() {
        return new BigDecimal("9800.00");
    }

    private static <T> T eq(T value) {
        return org.mockito.ArgumentMatchers.eq(value);
    }
}
