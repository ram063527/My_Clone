package uk.ac.newcastle.enterprisemiddleware.hotel;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.inject.Named;
import javax.persistence.NoResultException;
import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import javax.validation.ValidationException;
import javax.validation.Validator;

import java.util.HashSet;
import java.util.Set;
import java.util.logging.Logger;

/**
 * <p>Validates {@link Hotel} objects.</p>
 *
 * <p>This class provides validation logic, including bean validation
 * checks and database-driven uniqueness constraints (e.g., checking for
 * duplicate phone numbers).</p>
 *
 */
@ApplicationScoped
public class HotelValidator {

    @Inject
    @Named("logger")
    Logger log;

    @Inject
    Validator validator;

    @Inject
    HotelRepository crud;
    /**
     * <p>Validates the given Hotel object and throws validation exceptions based on the type of error. If the error is standard
     * bean validation errors then it will throw a ConstraintValidationException with the set of the constraints violated.<p/>
     *
     *
     * <p>If the error is caused because an existing hotel with the same phone number is registered it throws a regular validation
     * exception so that it can be interpreted separately.</p>
     *
     *
     * @param hotel The Hotel object to be validated
     * @throws ConstraintViolationException If Bean Validation errors exist
     * @throws ValidationException If hotel with the same phone number already exists
     */
    void validateHotel(Hotel hotel) throws ConstraintViolationException, ValidationException {
        Set<ConstraintViolation<Hotel>> violations = validator.validate(hotel);
        if(!violations.isEmpty()) {
            log.warning("Hotel validation failed: " + violations.toString());
            throw new ConstraintViolationException(new HashSet<ConstraintViolation<?>>(violations));
        }
        // Unique of phone number
        if(phoneNumberAlreadyExists(hotel.getPhoneNumber(), hotel.getId())) {
            throw new UniquePhoneNumberException("Unique Phone Number Violation");
        }
    }

    /**
     * <p>Checks if a hotel with the same phone number is already registered. This is the only way to easily capture the
     * "@UniqueConstraint(columnNames = "phoneNumber")" constraint from the Hotel class.</p>
     *
     * @param phoneNumber The phone number to check
     * @param hotelId The id of the hotel to exclude from the check
     * @return boolean True if the phone number already exists, false otherwise
     */
    boolean phoneNumberAlreadyExists(String phoneNumber, Long hotelId) {
        Hotel hotelWithPhoneNumber = null;
        try {
            hotelWithPhoneNumber = crud.findByPhoneNumber(phoneNumber);
        } catch (NoResultException e) {
                return false;
        }
        // A hotel with this phone number exists.
        // Check if its the same hotel we might be updating
        if(hotelId!=null){
            // If the found hotel's ID is different, then the phone number already exists for another hotel
            // Return true if IDs are different (conflict), false if they are the same (no conflict)
            return !hotelWithPhoneNumber.getId().equals(hotelId);
        } else {
            // We are creating a new hotel and found a hotel with the same phone number
            return true;
        }
    }
}
