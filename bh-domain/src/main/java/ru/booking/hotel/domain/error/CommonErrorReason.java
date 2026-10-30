package ru.booking.hotel.domain.error;

import lombok.Builder;

public abstract class CommonErrorReason extends AbstractErrorReason implements ErrorReason {

    @Builder
    public final static class InvalidRequestErrorReason extends CommonErrorReason {
        public String message;
        {
            template("${message}");
        }
    }
}
