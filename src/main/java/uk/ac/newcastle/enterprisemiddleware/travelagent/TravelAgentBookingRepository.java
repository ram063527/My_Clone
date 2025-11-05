package uk.ac.newcastle.enterprisemiddleware.travelagent;

import javax.enterprise.context.RequestScoped;
import javax.inject.Inject;
import javax.inject.Named;
import javax.persistence.EntityManager;
import javax.persistence.TypedQuery;
import java.util.List;
import java.util.logging.Logger;

/**
 * <p>Repository for {@link TravelAgentBooking} entities.</p>
 *
 * <p>Provides database access methods for creating, finding, and deleting
 * aggregate travel agent bookings.</p>
 *
 */
@RequestScoped
public class TravelAgentBookingRepository {

    @Inject
    @Named("logger")
    Logger log;

    @Inject
    EntityManager em;

    /**
     * Finds a TravelAgentBooking by its primary key ID.
     * @param id The primary key ID of the TravelAgentBooking to find.
     * @return The TravelAgentBooking entity if found, otherwise null.
     */
    TravelAgentBooking findById(Long id) {
        return em.find(TravelAgentBooking.class, id);
    }

    /**
     * Finds all TravelAgentBooking entities associated with a specific Customer ID.
     * @param customerId The ID of the Customer whose TravelAgentBookings are to be found.
     * @return A list of TravelAgentBooking entities associated with the specified Customer ID.
     */
    List<TravelAgentBooking> findAllByCustomerId(Long customerId) {
        log.info("TravelAgentBooking.findAllByCustomerId(): Finding all TravelAgentBookings for Customer id: " + customerId);
        TypedQuery<TravelAgentBooking> query = em.createNamedQuery(TravelAgentBooking.FIND_BY_CUSTOMER_ID, TravelAgentBooking.class).setParameter("customerId", customerId);
        return query.getResultList();
    }


    /**
     * Persists a new {@link TravelAgentBooking} to the database.
     *
     * @param travelAgentBooking The entity to persist.
     * @return The persisted entity (with ID populated).
     */
    public TravelAgentBooking create(TravelAgentBooking travelAgentBooking) {
        log.info("TravelAgentBooking.create(): Creating a new TravelAgentBooking with id: " + travelAgentBooking.getId()+ " for Customer id: " + travelAgentBooking.getCustomer().getId());
        em.persist(travelAgentBooking);
        return travelAgentBooking;
    }

    /**
     * Deletes a {@link TravelAgentBooking} from the database.
     *
     * @param travelAgentBooking The entity to delete.
     * @return The entity that was deleted.
     */
    TravelAgentBooking delete(TravelAgentBooking travelAgentBooking) {
        if(travelAgentBooking != null && travelAgentBooking.getId() != null) {
            em.remove(em.merge(travelAgentBooking));
        }else {
            log.info("TravelAgentBooking.delete(): No TravelAgentBooking was found to delete.");
        }
        return travelAgentBooking;
    }

    /**
     * <p>Deletes all TravelAgentBooking entities from the database.</p>
     * <p>This method is intended for testing purposes ONLY.</p>
     */
    void deleteAll() {
        log.info("TravelAgentBookingRepository.deleteAll() - Deleting all TA Bookings");
        em.createQuery("DELETE FROM TravelAgentBooking").executeUpdate();
    }

    /**
     * Counts the total number of {@link TravelAgentBooking} entities.
     *
     * @return The total count.
     */
    public int count() {
        log.info("TravelAgentBooking.count() - Counting all TA Bookings");
        Long count = em.createQuery("SELECT COUNT(tab) FROM TravelAgentBooking tab", Long.class).getSingleResult();
        return count.intValue();
    }
}
