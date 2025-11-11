package uk.ac.newcastle.enterprisemiddleware.booking;

import javax.enterprise.context.RequestScoped;
import javax.inject.Inject;
import javax.inject.Named;
import javax.persistence.EntityManager;
import javax.persistence.TypedQuery;
import javax.validation.ConstraintViolationException;
import java.awt.print.Book;
import java.util.List;
import java.util.logging.Logger;
import java.util.Date;

/**
 * <p>This is a Repository class and connects the Service/Control layer (see {@link BookingService} with the
 * Domain/Entity Object (see {@link Booking}).<p/>
 *
 * <p>There are no access modifiers on the methods making them 'package' scope.  They should only be accessed by a
 * Service/Control object.<p/>
 *
 * @author Paritosh Pundlik Pal
 * @see Booking
 * @see EntityManager
 */
@RequestScoped // - Instantiated Once Per HTTP Request
public class BookingRepository {

    @Inject
    @Named("logger")
    Logger log;

    @Inject
    EntityManager em;

    /**
     * <p>Returns a List of all persisted {@link Booking} objects, sorted by booking date in descending order.</p>
     *
     * @return List of Booking objects
     */

    public List<Booking> findAll() {
        TypedQuery<Booking> query = em.createQuery("SELECT b FROM Booking b ORDER BY b.bookingDate DESC", Booking.class);
        return query.getResultList();
    }


    /**
     * <p>Returns a List of all persisted {@link Booking} objects.</p>
     * @param id the id of the booking
     * @return List of Booking objects
     */
    public Booking findById(Long id){
        return em.find(Booking.class, id);
    }

    /**
     * <p>Returns a List of all persisted {@link Booking} objects for a given Customer ID.</p>
     * @param customerId the ID of the customer
     * @return List of Booking objects
     */

    List<Booking> findAllByCustomerId(Long customerId){
        TypedQuery<Booking> query = em.createNamedQuery("Booking.findByCustomerId", Booking.class).setParameter("customerId", customerId);
        return query.getResultList();
    }

    /**
     * <p>Returns a List of all persisted {@link Booking} objects for a given Hotel ID and Booking Date.</p>
     * Used primarily for uniqueness validation.
     * @param hotelId The ID of the Hotel.
     * @param bookingDate The date of the booking.
     * @return A List containing matching Bookings (should contain 0 or 1 if constraint holds).
     */

    public List<Booking> findByHotelIdAndDate(Long hotelId, Date bookingDate){
        TypedQuery<Booking> query = em.createQuery("SELECT b FROM Booking b WHERE b.hotel.id = :hotelId AND b.bookingDate = :bookingDate", Booking.class)
                .setParameter("hotelId", hotelId)
                .setParameter("bookingDate", bookingDate);
        return query.getResultList();
    }

    /**
     * <p>Persists the provided Booking object to the application database using the EntityManager.</p>
     *
     * <p>{@link EntityManager#persist(Object) persist(Object)} takes an entity instance, adds it to the
     * context and makes that instance managed (ie future updates to the entity will be tracked)</p>
     *
     * <p>persist(Object) will set the @GeneratedValue @Id for an object.</p>
     *
     * @param booking  The Booking object to be persisted
     * @return The Booking object that has been persisted
     * @throws ConstraintViolationException, ValidationException, Exception
     */

    public Booking create(Booking booking) {
        log.info("BookingRepository.create() - Creating " + booking.getId() + ": for Customer " + booking.getCustomer().getId() + " at Hotel " + booking.getHotel().getId() + " on " + booking.getBookingDate());
        em.persist(booking);
        return booking;
    }

    /**
     * <p>Deletes the provided Booking object from the application database if found using the EntityManager.</p>
     *
     * @param booking The Booking object to be deleted
     * @return The Booking object that has been deleted
     * @throws Exception if something goes wrong
     */

    Booking delete(Booking booking) {
        log.info("BookingRepository.delete() - Deleting " + booking.getId() + ": for Customer " + booking.getCustomer().getId() + " at Hotel " + booking.getHotel().getId() + " on " + booking.getBookingDate());
        if(booking.getId() != null) {
            em.remove(em.merge(booking));
        }
        else {
            log.info("BookingRepository.delete() - No ID was found so cannot Delete");

        }
        return booking;

    }

    /**
     * <p>Deletes all Booking entities from the database.</p>
     * <p>This method is intended for testing purposes ONLY.</p>
     */
    public void deleteAll() {
        log.info("BookingRepository.deleteAll() - Deleting all Bookings");
        em.createQuery("DELETE FROM Booking").executeUpdate();
    }


    public int count() {
        log.info("BookingRepository.count() - Counting all Bookings");
        Long count = em.createQuery("SELECT COUNT(b) FROM Booking b", Long.class).getSingleResult();
        return count.intValue();
    }
}
