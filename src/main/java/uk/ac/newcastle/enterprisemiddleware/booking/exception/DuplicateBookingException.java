package uk.ac.newcastle.enterprisemiddleware.booking.exception;

import javax.validation.ValidationException;

public class DuplicateBookingException extends BookingValidationException  {
    public DuplicateBookingException(String message) {
        super(message);
    }

    public DuplicateBookingException(String message, Throwable cause) {
        super(message, cause);
    }

    public DuplicateBookingException(Throwable cause) {
        super(cause);
    }
}
