package ru.booking.hotel.domain.payment;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import ru.booking.hotel.domain.payment.query.PaymentRowMapper;

import jakarta.persistence.EntityManager;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PaymentRepository {

    EntityManager entityManager;
    NamedParameterJdbcTemplate jdbcTemplate;

    public Payment save(Payment payment) {
        entityManager.persist(payment);
        return payment;
    }

    public Optional<Payment> findByBookingId(UUID bookingId) {
        List<Payment> payments = jdbcTemplate.query(
                """
                SELECT id, booking_id, user_id, amount, currency, status,
                       provider, provider_ref, channel, created_at, updated_at
                FROM payment
                WHERE booking_id = :bookingId
                """,
                Map.of("bookingId", bookingId),
                new PaymentRowMapper()
        );
        return payments.stream().findFirst();
    }

    public Optional<Payment> findByProviderRef(String providerRef) {
        List<Payment> payments = jdbcTemplate.query(
                """
                SELECT id, booking_id, user_id, amount, currency, status,
                       provider, provider_ref, channel, created_at, updated_at
                FROM payment
                WHERE provider_ref = :providerRef
                """,
                Map.of("providerRef", providerRef),
                new PaymentRowMapper()
        );
        return payments.stream().findFirst();
    }

    public Payment update(Payment payment) {
        return entityManager.merge(payment);
    }
}
