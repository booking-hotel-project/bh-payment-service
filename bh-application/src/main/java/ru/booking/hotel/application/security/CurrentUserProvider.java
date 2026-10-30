package ru.booking.hotel.application.security;

import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import ru.booking.hotel.domain.error.ForbiddenException;
import ru.booking.hotel.domain.error.SecurityErrorReason;
import ru.booking.hotel.domain.error.UnauthorizedException;

@Component
public class CurrentUserProvider {

    private static final String USER_ID_HEADER = "X-User-Id";
    private static final String USER_ROLES_HEADER = "X-User-Roles";

    public UUID requireUserId() {
        String value = header(USER_ID_HEADER);
        if (value == null || value.isBlank()) {
            throw new UnauthorizedException(SecurityErrorReason.UnauthorizedErrorReason.builder().build());
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            throw new UnauthorizedException(SecurityErrorReason.UnauthorizedErrorReason.builder().build());
        }
    }

    public Set<String> roles() {
        String value = header(USER_ROLES_HEADER);
        if (value == null || value.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(role -> !role.isEmpty())
                .map(String::toUpperCase)
                .collect(Collectors.toSet());
    }

    public void requireStaff() {
        if (!isStaff(roles())) {
            throw new ForbiddenException(SecurityErrorReason.AccessDeniedErrorReason.builder().build());
        }
    }

    public boolean isStaff(Set<String> roles) {
        return roles.contains("ADMIN") || roles.contains("MANAGER");
    }

    private String header(String name) {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest().getHeader(name);
        }
        return null;
    }
}
