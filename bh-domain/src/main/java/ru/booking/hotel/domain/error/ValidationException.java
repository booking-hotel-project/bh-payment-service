package ru.booking.hotel.domain.error;

public class ValidationException extends BusinessException {

    public ValidationException(final ErrorReason reason) {
        super(reason);
    }

}
