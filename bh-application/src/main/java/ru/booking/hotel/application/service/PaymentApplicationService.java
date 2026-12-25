package ru.booking.hotel.application.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.safoev.audit.aop.Audit;
import ru.safoev.audit.aop.AuditDetail;
import ru.booking.hotel.application.api.payment.model.CreateStaffPaymentRequest;
import ru.booking.hotel.application.api.payment.model.InvoiceResponse;
import ru.booking.hotel.application.api.payment.model.PaymentResponse;
import ru.booking.hotel.application.api.payment.model.PaymentWebhookRequest;
import ru.booking.hotel.application.kafka.PaymentEventPublisher;
import ru.booking.hotel.application.provider.PaymentProviderClient;
import ru.booking.hotel.domain.error.BusinessException;
import ru.booking.hotel.domain.error.ForbiddenException;
import ru.booking.hotel.domain.error.SecurityErrorReason;
import ru.booking.hotel.domain.error.CommonErrorReason;
import ru.booking.hotel.domain.error.NotFoundException;
import ru.booking.hotel.domain.error.ValidationException;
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
import ru.booking.hotel.domain.payment.exception.PaymentErrorReason;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PaymentApplicationService {

    PaymentRepository paymentRepository;
    RefundRepository refundRepository;
    InvoiceRepository invoiceRepository;
    PaymentProviderClient paymentProviderClient;
    PaymentEventPublisher eventPublisher;

    @Audit(
            eventType = "PAYMENT_REQUESTED",
            actorId = "#userId",
            targetId = "#bookingId",
            details = {
                    @AuditDetail(key = "amount", value = "#amount"),
                    @AuditDetail(key = "currency", value = "#currency")
            }
    )
    @Transactional
    public PaymentResponse handlePaymentRequested(
            UUID bookingId, UUID userId, BigDecimal amount, String currency) {
        validatePayment(bookingId, userId, amount, currency);

        var existing = paymentRepository.findByBookingId(bookingId);
        if (existing.isPresent()) {
            log.info("Повторный payment.requested для bookingId={}, платёж уже существует", bookingId);
            return toResponse(existing.get());
        }

        OffsetDateTime now = OffsetDateTime.now();
        Payment payment = Payment.builder()
                .bookingId(bookingId)
                .userId(userId)
                .amount(amount)
                .currency(currency)
                .status(PaymentStatus.PENDING)
                .provider(paymentProviderClient.providerName())
                .channel(PaymentChannel.ONLINE)
                .createdAt(now)
                .updatedAt(now)
                .build();

        paymentRepository.save(payment);
        createInvoice(payment, InvoiceStatus.ISSUED, now, null);

        try {
            String providerRef = paymentProviderClient.initiatePayment(
                    payment.getId(), amount, currency);
            payment.setProviderRef(providerRef);
            payment.setUpdatedAt(OffsetDateTime.now());
            paymentRepository.update(payment);

            log.info(
                    "Платёж создан: bookingId={}, paymentId={}, providerRef={}",
                    bookingId,
                    payment.getId(),
                    providerRef
            );
        } catch (Exception ex) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setUpdatedAt(OffsetDateTime.now());
            paymentRepository.update(payment);
            invoiceRepository.findByBookingId(bookingId).ifPresent(invoice -> {
                invoice.setStatus(InvoiceStatus.CANCELLED);
                invoiceRepository.update(invoice);
            });
            eventPublisher.publishPaymentFailed(payment, "PROVIDER_ERROR", ex.getMessage());
            log.error("Не удалось создать платёж для bookingId={}", bookingId, ex);
        }

        return toResponse(payment);
    }

    @Audit(
            eventType = "REFUND_REQUESTED",
            targetId = "#bookingId",
            details = {
                    @AuditDetail(key = "amount", value = "#amount"),
                    @AuditDetail(key = "currency", value = "#currency"),
                    @AuditDetail(key = "reason", value = "#reason")
            }
    )
    @Transactional
    public void handleRefundRequested(
            UUID bookingId, BigDecimal amount, String currency, String reason) {
        Payment payment = paymentRepository.findByBookingId(bookingId).orElseGet(() -> {
            log.warn("refund.requested для bookingId={}: платёж не найден", bookingId);
            return null;
        });
        if (payment == null) {
            return;
        }

        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            log.info("Повторный refund.requested для bookingId={}, возврат уже выполнен", bookingId);
            return;
        }

        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            eventPublisher.publishRefundFailed(
                    payment,
                    "PAYMENT_NOT_COMPLETED",
                    "Возврат возможен только для завершённого платежа"
            );
            return;
        }

        BigDecimal refundAmount = amount == null ? payment.getAmount() : amount.min(payment.getAmount());
        if (refundAmount.signum() <= 0) {
            eventPublisher.publishRefundFailed(payment, "INVALID_REFUND_AMOUNT", "Сумма возврата должна быть больше 0");
            return;
        }

        OffsetDateTime now = OffsetDateTime.now();
        Refund refund = Refund.builder()
                .paymentId(payment.getId())
                .amount(refundAmount)
                .currency(currency == null ? payment.getCurrency() : currency)
                .status(RefundStatus.PENDING)
                .reason(reason)
                .createdAt(now)
                .updatedAt(now)
                .build();

        refundRepository.save(refund);

        try {
            String refundRef = paymentProviderClient.refundPayment(
                    payment.getId(),
                    payment.getProviderRef(),
                    refundAmount,
                    payment.getCurrency()
            );

            refund.setProviderRefundRef(refundRef);
            refund.setStatus(RefundStatus.COMPLETED);
            refund.setUpdatedAt(OffsetDateTime.now());
            refundRepository.update(refund);

            payment.setStatus(PaymentStatus.REFUNDED);
            payment.setUpdatedAt(OffsetDateTime.now());
            paymentRepository.update(payment);

            invoiceRepository.findByBookingId(bookingId).ifPresent(invoice -> {
                invoice.setStatus(InvoiceStatus.CANCELLED);
                invoiceRepository.update(invoice);
            });

            eventPublisher.publishRefundCompleted(refund, payment);

            log.info(
                    "Возврат выполнен: bookingId={}, paymentId={}, refundId={}, amount={}",
                    bookingId,
                    payment.getId(),
                    refund.getId(),
                    refundAmount
            );
        } catch (Exception ex) {
            refund.setStatus(RefundStatus.FAILED);
            refund.setUpdatedAt(OffsetDateTime.now());
            refundRepository.update(refund);
            eventPublisher.publishRefundFailed(payment, "PROVIDER_ERROR", ex.getMessage());
            log.error("Не удалось выполнить возврат для bookingId={}", bookingId, ex);
        }
    }

    @Audit(
            eventType = "PAYMENT_WEBHOOK",
            targetId = "#result.bookingId",
            details = {
                    @AuditDetail(key = "providerRef", value = "#request.providerRef"),
                    @AuditDetail(key = "status", value = "#request.status")
            }
    )
    @Transactional
    public PaymentResponse handleWebhook(PaymentWebhookRequest request) {
        if (request == null || request.getProviderRef() == null || request.getStatus() == null) {
            throw validation("providerRef и status обязательны");
        }

        Payment payment = paymentRepository.findByProviderRef(request.getProviderRef())
                .orElseThrow(() -> new NotFoundException(
                        PaymentErrorReason.PaymentNotFoundByProviderRefErrorReason.builder()
                                .providerRef(request.getProviderRef())
                                .build()
                ));

        if (request.getStatus() == PaymentWebhookRequest.StatusEnum.COMPLETED) {
            if (payment.getStatus() == PaymentStatus.COMPLETED) {
                log.info("Повторный webhook COMPLETED для paymentId={}", payment.getId());
                return toResponse(payment);
            }
            if (payment.getStatus() != PaymentStatus.PENDING) {
                throw invalidTransition(payment, "webhook-completed");
            }

            OffsetDateTime now = OffsetDateTime.now();
            payment.setStatus(PaymentStatus.COMPLETED);
            payment.setUpdatedAt(now);
            paymentRepository.update(payment);

            invoiceRepository.findByBookingId(payment.getBookingId()).ifPresent(invoice -> {
                invoice.setStatus(InvoiceStatus.PAID);
                invoice.setPaidAt(now);
                invoiceRepository.update(invoice);
            });

            eventPublisher.publishPaymentCompleted(payment);

            log.info("Платёж завершён: paymentId={}, bookingId={}", payment.getId(), payment.getBookingId());
            return toResponse(payment);
        }

        if (request.getStatus() == PaymentWebhookRequest.StatusEnum.FAILED) {
            if (payment.getStatus() == PaymentStatus.FAILED) {
                log.info("Повторный webhook FAILED для paymentId={}", payment.getId());
                return toResponse(payment);
            }
            if (payment.getStatus() != PaymentStatus.PENDING) {
                throw invalidTransition(payment, "webhook-failed");
            }

            payment.setStatus(PaymentStatus.FAILED);
            payment.setUpdatedAt(OffsetDateTime.now());
            paymentRepository.update(payment);

            invoiceRepository.findByBookingId(payment.getBookingId()).ifPresent(invoice -> {
                invoice.setStatus(InvoiceStatus.CANCELLED);
                invoiceRepository.update(invoice);
            });

            String reason = request.getReason() == null ? "Платёж отклонён провайдером" : request.getReason();
            eventPublisher.publishPaymentFailed(payment, "PROVIDER_DECLINED", reason);

            log.warn("Платёж отклонён: paymentId={}, reason={}", payment.getId(), reason);
            return toResponse(payment);
        }

        throw validation("Некорректный статус webhook");
    }

    @Audit(
            eventType = "PAYMENT_STAFF_CREATED",
            targetId = "#result.bookingId",
            details = {
                    @AuditDetail(key = "amount", value = "#request.amount"),
                    @AuditDetail(key = "channel", value = "#request.channel")
            }
    )
    @Transactional
    public PaymentResponse createStaffPayment(CreateStaffPaymentRequest request) {
        if (request == null || request.getBookingId() == null) {
            throw validation("bookingId обязателен");
        }
        if (request.getAmount() == null || request.getAmount().signum() < 0) {
            throw validation("Сумма должна быть неотрицательной");
        }
        if (request.getCurrency() == null || request.getCurrency().length() != 3) {
            throw validation("Валюта должна содержать 3 символа");
        }
        if (request.getChannel() == null) {
            throw validation("Канал оплаты обязателен");
        }

        Payment payment = paymentRepository.findByBookingId(request.getBookingId())
                .orElseThrow(() -> new NotFoundException(
                        PaymentErrorReason.PaymentNotFoundByBookingErrorReason.builder()
                                .bookingId(request.getBookingId())
                                .build()
                ));

        if (payment.getStatus() == PaymentStatus.COMPLETED) {
            return toResponse(payment);
        }
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw invalidTransition(payment, "staff-payment");
        }
        if (payment.getAmount().compareTo(request.getAmount()) != 0
                || !payment.getCurrency().equals(request.getCurrency())) {
            throw validation("Сумма и валюта оплаты не совпадают с суммой платежа");
        }

        OffsetDateTime now = OffsetDateTime.now();
        payment.setStatus(PaymentStatus.COMPLETED);
        payment.setChannel(PaymentChannel.valueOf(request.getChannel().getValue()));
        payment.setProvider("STAFF");
        payment.setProviderRef("staff-" + UUID.randomUUID());
        payment.setUpdatedAt(now);
        paymentRepository.update(payment);

        invoiceRepository.findByBookingId(payment.getBookingId()).ifPresent(invoice -> {
            invoice.setStatus(InvoiceStatus.PAID);
            invoice.setPaidAt(now);
            invoiceRepository.update(invoice);
        });

        eventPublisher.publishPaymentCompleted(payment);

        log.info("Оплата на стойке принята: bookingId={}, paymentId={}", payment.getBookingId(), payment.getId());
        return toResponse(payment);
    }

    @Audit(
            eventType = "PAYMENT_MOCK_COMPLETED",
            actorId = "#requesterId",
            targetId = "#bookingId",
            details = {
                    @AuditDetail(key = "amount", value = "#result.amount"),
                    @AuditDetail(key = "currency", value = "#result.currency"),
                    @AuditDetail(key = "providerRef", value = "#result.providerRef")
            }
    )
    @Transactional
    public PaymentResponse mockPay(UUID bookingId, UUID requesterId, Set<String> roles) {
        Payment payment = paymentRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new NotFoundException(
                        PaymentErrorReason.PaymentNotFoundByBookingErrorReason.builder()
                                .bookingId(bookingId)
                                .build()
                ));

        boolean staff = roles != null
                && (roles.contains("ADMIN") || roles.contains("MANAGER"));
        if (requesterId == null
                || (!requesterId.equals(payment.getUserId()) && !staff)) {
            throw new ForbiddenException(
                    SecurityErrorReason.AccessDeniedErrorReason.builder().build());
        }

        if (payment.getStatus() == PaymentStatus.COMPLETED) {
            return toResponse(payment);
        }
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw invalidTransition(payment, "mock-pay");
        }

        OffsetDateTime now = OffsetDateTime.now();
        if (payment.getProviderRef() == null || payment.getProviderRef().isBlank()) {
            payment.setProviderRef("mock-pay-" + UUID.randomUUID());
        }
        payment.setStatus(PaymentStatus.COMPLETED);
        payment.setUpdatedAt(now);
        paymentRepository.update(payment);

        invoiceRepository.findByBookingId(payment.getBookingId()).ifPresent(invoice -> {
            invoice.setStatus(InvoiceStatus.PAID);
            invoice.setPaidAt(now);
            invoiceRepository.update(invoice);
        });

        eventPublisher.publishPaymentCompleted(payment);

        log.info("Mock-платёж подтверждён: paymentId={}, bookingId={}",
                payment.getId(), payment.getBookingId());
        return toResponse(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getByBookingId(UUID bookingId) {
        Payment payment = paymentRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new NotFoundException(
                        PaymentErrorReason.PaymentNotFoundByBookingErrorReason.builder()
                                .bookingId(bookingId)
                                .build()
                ));
        return toResponse(payment);
    }

    private void validatePayment(UUID bookingId, UUID userId, BigDecimal amount, String currency) {
        if (bookingId == null) {
            throw validation("bookingId обязателен");
        }
        if (userId == null) {
            throw validation("userId обязателен");
        }
        if (amount == null || amount.signum() < 0) {
            throw validation("Сумма платежа должна быть неотрицательной");
        }
        if (currency == null || currency.length() != 3) {
            throw validation("Валюта должна содержать 3 символа");
        }
    }

    private Invoice createInvoice(
            Payment payment, InvoiceStatus status, OffsetDateTime issuedAt, OffsetDateTime paidAt) {
        String number = "INV-"
                + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-"
                + payment.getBookingId().toString().substring(0, 8).toUpperCase();

        Invoice invoice = Invoice.builder()
                .bookingId(payment.getBookingId())
                .number(number)
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(status)
                .issuedAt(issuedAt)
                .paidAt(paidAt)
                .build();

        return invoiceRepository.save(invoice);
    }

    private PaymentResponse toResponse(Payment payment) {
        PaymentResponse response = new PaymentResponse()
                .id(payment.getId())
                .bookingId(payment.getBookingId())
                .userId(payment.getUserId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(PaymentResponse.StatusEnum.fromValue(payment.getStatus().name()))
                .provider(payment.getProvider())
                .providerRef(payment.getProviderRef())
                .channel(PaymentResponse.ChannelEnum.fromValue(payment.getChannel().name()))
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt());

        invoiceRepository.findByBookingId(payment.getBookingId())
                .ifPresent(invoice -> response.setInvoice(toResponse(invoice)));

        return response;
    }

    private InvoiceResponse toResponse(Invoice invoice) {
        return new InvoiceResponse()
                .id(invoice.getId())
                .bookingId(invoice.getBookingId())
                .number(invoice.getNumber())
                .amount(invoice.getAmount())
                .currency(invoice.getCurrency())
                .status(InvoiceResponse.StatusEnum.fromValue(invoice.getStatus().name()))
                .issuedAt(invoice.getIssuedAt())
                .paidAt(invoice.getPaidAt());
    }

    private BusinessException invalidTransition(Payment payment, String action) {
        return new BusinessException(PaymentErrorReason.InvalidPaymentStatusTransitionErrorReason.builder()
                .id(payment.getId())
                .status(payment.getStatus())
                .action(action)
                .build());
    }

    private ValidationException validation(String message) {
        return new ValidationException(CommonErrorReason.InvalidRequestErrorReason.builder()
                .message(message)
                .build());
    }
}
