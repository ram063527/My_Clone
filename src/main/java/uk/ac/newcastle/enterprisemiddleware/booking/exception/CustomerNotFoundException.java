package uk.ac.newcastle.enterprisemiddleware.booking.exception;

import javax.validation.ValidationException;

public class CustomerNotFoundException extends BookingValidationException  {

    public CustomerNotFoundException(String message) {
        super(message);
    }

    public CustomerNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }

    public CustomerNotFoundException(Throwable cause) {
        super(cause);
    }
}
