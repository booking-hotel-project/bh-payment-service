package ru.booking.hotel.application.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import ru.booking.hotel.domain.payment.InvoiceRepository;
import ru.booking.hotel.domain.payment.PaymentRepository;
import ru.booking.hotel.domain.payment.RefundRepository;

import jakarta.persistence.EntityManager;

@Configuration
public class DomainConfig {

    @Bean
    public PaymentRepository paymentRepository(
            EntityManager entityManager, NamedParameterJdbcTemplate jdbcTemplate) {
        return new PaymentRepository(entityManager, jdbcTemplate);
    }

    @Bean
    public RefundRepository refundRepository(
            EntityManager entityManager, NamedParameterJdbcTemplate jdbcTemplate) {
        return new RefundRepository(entityManager, jdbcTemplate);
    }

    @Bean
    public InvoiceRepository invoiceRepository(
            EntityManager entityManager, NamedParameterJdbcTemplate jdbcTemplate) {
        return new InvoiceRepository(entityManager, jdbcTemplate);
    }
}
