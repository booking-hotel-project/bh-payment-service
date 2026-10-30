package ru.booking.hotel.domain.payment.query;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.jdbc.core.RowMapper;

import ru.booking.hotel.domain.payment.Refund;
import ru.booking.hotel.domain.payment.RefundStatus;

public class RefundRowMapper implements RowMapper<Refund> {

    @Override
    public Refund mapRow(ResultSet rs, int rowNum) throws SQLException {
        return Refund.builder()
                .id(rs.getObject("id", UUID.class))
                .paymentId(rs.getObject("payment_id", UUID.class))
                .amount(rs.getBigDecimal("amount"))
                .currency(rs.getString("currency"))
                .status(RefundStatus.valueOf(rs.getString("status")))
                .providerRefundRef(rs.getString("provider_refund_ref"))
                .reason(rs.getString("reason"))
                .createdAt(rs.getObject("created_at", OffsetDateTime.class))
                .updatedAt(rs.getObject("updated_at", OffsetDateTime.class))
                .build();
    }
}
