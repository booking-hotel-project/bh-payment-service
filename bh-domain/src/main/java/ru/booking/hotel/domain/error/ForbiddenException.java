package ru.booking.hotel.domain.error;

public class ForbiddenException extends BusinessException {

    public ForbiddenException(final ErrorReason reason) {
        super(reason);
    }

}
