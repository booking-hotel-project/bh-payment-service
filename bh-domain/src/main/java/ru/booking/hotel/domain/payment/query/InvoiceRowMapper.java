package ru.booking.hotel.domain.payment.query;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.jdbc.core.RowMapper;

import ru.booking.hotel.domain.payment.Invoice;
import ru.booking.hotel.domain.payment.InvoiceStatus;

public class InvoiceRowMapper implements RowMapper<Invoice> {

    @Override
    public Invoice mapRow(ResultSet rs, int rowNum) throws SQLException {
        return Invoice.builder()
                .id(rs.getObject("id", UUID.class))
                .bookingId(rs.getObject("booking_id", UUID.class))
                .number(rs.getString("number"))
                .amount(rs.getBigDecimal("amount"))
                .currency(rs.getString("currency"))
                .status(InvoiceStatus.valueOf(rs.getString("status")))
                .issuedAt(rs.getObject("issued_at", OffsetDateTime.class))
                .paidAt(rs.getObject("paid_at", OffsetDateTime.class))
                .build();
    }
}
