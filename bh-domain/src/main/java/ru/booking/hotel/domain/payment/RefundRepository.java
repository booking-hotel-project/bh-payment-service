package ru.booking.hotel.domain.payment;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import ru.booking.hotel.domain.payment.query.RefundRowMapper;

import jakarta.persistence.EntityManager;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RefundRepository {

    EntityManager entityManager;
    NamedParameterJdbcTemplate jdbcTemplate;

    public Refund save(Refund refund) {
        entityManager.persist(refund);
        return refund;
    }

    public List<Refund> findByPaymentId(UUID paymentId) {
        return jdbcTemplate.query(
                """
                SELECT id, payment_id, amount, currency, status,
                       provider_refund_ref, reason, created_at, updated_at
                FROM refund
                WHERE payment_id = :paymentId
                ORDER BY created_at
                """,
                Map.of("paymentId", paymentId),
                new RefundRowMapper()
        );
    }

    public Refund update(Refund refund) {
        return entityManager.merge(refund);
    }
}
