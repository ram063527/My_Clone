package uk.ac.newcastle.enterprisemiddleware.booking;

import javax.validation.ValidationException;

/**
 * <p>ValidationException caused if a Booking's hotel and booking date combination conflicts with that of another Booking.</p>
 *
 * <p>This violates the uniqueness constraint.</p>
 *
 * @author Paritosh Pundlik Pal
 * @see Booking
 */
public class UniqueBookingException extends ValidationException {

    public UniqueBookingException(String message) {
        super(message);
    }

    public UniqueBookingException(String message, Throwable cause) {
        super(message, cause);
    }

    public UniqueBookingException(Throwable cause) {
        super(cause);
    }
}
