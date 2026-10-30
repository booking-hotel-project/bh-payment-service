package ru.booking.hotel.application.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI paymentOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Payment API")
                .version("1.0.0")
                .description("""
                        Платежи, возвраты, счета и webhook платёжного провайдера.
                        """)
                .contact(new Contact().email("dsafoev40@gmail.com")));
    }
}
