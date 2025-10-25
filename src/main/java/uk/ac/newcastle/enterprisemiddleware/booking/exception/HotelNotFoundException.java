package uk.ac.newcastle.enterprisemiddleware.booking.exception;

import javax.validation.ValidationException;

public class HotelNotFoundException extends BookingValidationException  {
    public HotelNotFoundException(String message) {
        super(message);
    }

    public HotelNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }

    public HotelNotFoundException(Throwable cause) {
        super(cause);
    }
}
