package ru.booking.hotel.domain.payment.query;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.jdbc.core.RowMapper;

import ru.booking.hotel.domain.payment.Payment;
import ru.booking.hotel.domain.payment.PaymentChannel;
import ru.booking.hotel.domain.payment.PaymentStatus;

public class PaymentRowMapper implements RowMapper<Payment> {

    @Override
    public Payment mapRow(ResultSet rs, int rowNum) throws SQLException {
        return Payment.builder()
                .id(rs.getObject("id", UUID.class))
                .bookingId(rs.getObject("booking_id", UUID.class))
                .userId(rs.getObject("user_id", UUID.class))
                .amount(rs.getBigDecimal("amount"))
                .currency(rs.getString("currency"))
                .status(PaymentStatus.valueOf(rs.getString("status")))
                .provider(rs.getString("provider"))
                .providerRef(rs.getString("provider_ref"))
                .channel(PaymentChannel.valueOf(rs.getString("channel")))
                .createdAt(rs.getObject("created_at", OffsetDateTime.class))
                .updatedAt(rs.getObject("updated_at", OffsetDateTime.class))
                .build();
    }
}
