package uk.ac.newcastle.enterprisemiddleware.hotel;

import uk.ac.newcastle.enterprisemiddleware.booking.exception.HotelNotFoundException;

import javax.enterprise.context.Dependent;
import javax.inject.Inject;
import javax.inject.Named;
import javax.persistence.NoResultException;
import javax.validation.ConstraintViolationException;
import javax.validation.ValidationException;
import java.util.List;
import java.util.logging.Logger;

/**
 * <p>Service class for managing {@link Hotel} entities.</p>
 *
 * <p>This class provides the business logic for creating, finding,
 * and deleting hotels, and acts as a bridge between the
 * {@link HotelRestService} and the {@link HotelRepository}.</p>
 *
 * */
@Dependent // Initiated once per injection, behaves like the one who injects it
public class HotelService {

    @Inject
    @Named("logger")
    Logger log;

    @Inject
    HotelValidator validator;

    @Inject
    HotelRepository crud;

    /**
     * <p>Returns a list of all persisted {@link Hotel} objects, sorted alphabetically by name</p>
     * @return List of Hotel objects
     */
    List<Hotel> findAllOrderedByName() {
        return crud.findAllOrderedByName();
    }

    /**
     * <p>Returns a single Hotel object, specified by a Long id.<p/>
     *
     * @param id The id field of the Hotel to be returned
     * @return The Hotel with the specified id
     */

    public Hotel findById(Long id) {
        return crud.findById(id);
    }

    /**
     * <p>Returns a single Hotel object, specified by a String phone number.</p>
     *
     * <p>If there is no Hotel with the specified phone number, NoResultException will be thrown.<p/>
     *
     * @param phoneNumber The phone number field of the Hotel to be returned
     * @return The Hotel with the specified phone number
     * @throws NoResultException if no Hotel is found for the given phone number
     */

    Hotel findByPhoneNumber(String phoneNumber) throws NoResultException {
        return crud.findByPhoneNumber(phoneNumber);
    }

    /**
     * <p>Creates a new Hotel object in the database.<p/>
     * <p>Validates the data in the provided Hotel object using a {@link HotelValidator} object.<p/>
     * @param hotel The Hotel object to be created
     * @return The Hotel object that has been successfully created
     * @throws ConstraintViolationException If bean validation fails
     * @throws ValidationException if uniqueness constraints (phone number) fail.
     * @throws Exception for any other persistence errors.
     */
    public Hotel create(Hotel hotel) throws Exception{
        log.info("HotelService.create() - Creating " + hotel.getName());
        // Validate the given Hotel object
        validator.validateHotel(hotel);

        // Create the Hotel object in the database
        return crud.create(hotel);
    }

    /**
     * <p>Deletes a Hotel from the database by its ID.</p>
     * <p>This operation will cascade via JPA to delete all associated bookings.</p>
     *
     * @param id The ID of the Hotel to delete.
     * @return The Hotel object that was deleted.
     * @throws HotelNotFoundException if no Hotel with that ID is found.
     * @throws Exception for any other persistence errors.
     */
    public Hotel delete(Long id) throws Exception{
        log.info("HotelService.delete() - Deleting " + id);
        Hotel hotel = crud.findById(id);
        if (hotel == null){
            throw new HotelNotFoundException("Hotel with ID: " + id + " not found");
        }
        Hotel deletedHotel = crud.delete(hotel);
        log.info("HotelService.delete() - Deleted " + hotel.getName() +" and all its associated booking records");
        return  deletedHotel;
    }
}
