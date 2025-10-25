package uk.ac.newcastle.enterprisemiddleware.booking.exception;

import javax.validation.ValidationException;

public abstract class BookingValidationException extends ValidationException {
    public BookingValidationException(String message) {
        super(message);
    }
    public BookingValidationException(String message, Throwable cause) {
        super(message, cause);
    }
    public BookingValidationException(Throwable cause) {
        super(cause);
    }
}
