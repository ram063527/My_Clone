package uk.ac.newcastle.enterprisemiddleware.booking;

import uk.ac.newcastle.enterprisemiddleware.booking.dto.BookingRequestDto;
import uk.ac.newcastle.enterprisemiddleware.booking.exception.UniqueBookingException;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.inject.Named;
import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import javax.validation.ValidationException;
import javax.validation.Validator;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.Logger;

/**
 * <p>Validates {@link Booking} and {@link BookingRequestDto} objects.</p>
 *
 * <p>This class provides validation logic, including bean validation
 * checks and database-driven uniqueness constraints (e.g., checking for
 * duplicate hotel/date combinations).</p>
 *
 */
@ApplicationScoped // We want only one instance of the validator
public class BookingValidator {

    @Inject
    @Named("logger")
    Logger log;

    @Inject
    Validator validator;

    @Inject
    BookingRepository repository;

    /**
     * <p>Validates the given Booking object and throws validation exceptions based on the type of error. If the error is standard
     * bean validation errors then it will throw a ConstraintValidationException with the set of the constraints violated.<p/>
     *
     *
     * <p>If the error is caused because an existing booking with the same hotel and booking date combination is registered it throws a regular validation
     * exception so that it can be interpreted separately.</p>
     *
     *
     * @param booking The Booking object to be validated
     * @throws ConstraintViolationException If Bean Validation errors exist
     * @throws ValidationException If booking with the same hotel and booking date combination already exists
     */

    void validateBooking(Booking booking) throws ConstraintViolationException, ValidationException{
        Set<ConstraintViolation<Booking>> violations = validator.validate(booking);
        if(!violations.isEmpty()) {
            log.warning("Booking validation failed: " + violations.toString());
            throw new ConstraintViolationException(new HashSet<ConstraintViolation<?>>(violations));
        }

        // Unique HotelId and BookingDate combination
        if((bookingDateAlreadyExists(booking.getHotel().getId(), booking.getBookingDate(), booking.getId()))) {
            throw new UniqueBookingException("Unique Booking Violation: A booking for the given hotel on the specified date already exists.");
        }


    }
    void validateBookingRequest(BookingRequestDto request) throws ConstraintViolationException {
        Set<ConstraintViolation<BookingRequestDto>> violations = validator.validate(request);

        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }

    /**
     * <p>Checks if a booking with the same hotel and booking date combination is already registered. This is the only way to easily capture the
     * "@UniqueConstraint(columnNames = {"hotel_id", "booking_date"})" constraint from the Booking class.</p>
     *
     * @param hotelId The hotel ID to check
     * @param bookingDate The booking date to check
     * @param bookingId The id of the booking to exclude from the check
     * @return boolean True if the booking date for the hotel already exists, false otherwise
     */

    boolean bookingDateAlreadyExists(Long hotelId, java.util.Date bookingDate, Long bookingId) {
        for(Booking existingBooking : repository.findByHotelIdAndDate(hotelId, bookingDate)) {
            // Check if the found booking is DIFFERENT from the one being validated.
            // This correctly handles the UPDATE case where we expect to find the booking itself.
            // If bookingId is null (CREATE case), any found booking is a conflict.
            // existingBooking.getId() should never be null for a persisted entity.
            // Using !equals handles the null check implicitly for bookingId (object.equals(null) is false).
            if( bookingId==null || !existingBooking.getId().equals(bookingId)) {
                return true; // Found a different booking with same hotelId and bookingDate
            }
        }
        return false;
    }
}
