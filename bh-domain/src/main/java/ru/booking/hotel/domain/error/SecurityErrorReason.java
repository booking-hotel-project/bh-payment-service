package ru.booking.hotel.domain.error;

import lombok.Builder;

public abstract class SecurityErrorReason extends AbstractErrorReason implements ErrorReason {

    @Builder
    public final static class UnauthorizedErrorReason extends SecurityErrorReason {
        {
            template("Требуется авторизация");
        }
    }

    @Builder
    public final static class AccessDeniedErrorReason extends SecurityErrorReason {
        {
            template("Недостаточно прав для выполнения операции");
        }
    }
}
