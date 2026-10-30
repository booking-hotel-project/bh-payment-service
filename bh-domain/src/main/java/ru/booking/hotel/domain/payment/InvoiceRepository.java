package ru.booking.hotel.domain.payment;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import ru.booking.hotel.domain.payment.query.InvoiceRowMapper;

import jakarta.persistence.EntityManager;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class InvoiceRepository {

    EntityManager entityManager;
    NamedParameterJdbcTemplate jdbcTemplate;

    public Invoice save(Invoice invoice) {
        entityManager.persist(invoice);
        entityManager.flush();
        return invoice;
    }

    public Optional<Invoice> findByBookingId(UUID bookingId) {
        List<Invoice> invoices = jdbcTemplate.query(
                """
                SELECT id, booking_id, number, amount, currency, status,
                       issued_at, paid_at
                FROM invoice
                WHERE booking_id = :bookingId
                """,
                Map.of("bookingId", bookingId),
                new InvoiceRowMapper()
        );
        return invoices.stream().findFirst();
    }

    public Invoice update(Invoice invoice) {
        Invoice updated = entityManager.merge(invoice);
        entityManager.flush();
        return updated;
    }
}
