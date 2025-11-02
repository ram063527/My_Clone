package uk.ac.newcastle.enterprisemiddleware.travelagent;

import javax.enterprise.context.RequestScoped;
import javax.inject.Inject;
import javax.inject.Named;
import javax.persistence.EntityManager;
import javax.persistence.TypedQuery;
import java.util.List;
import java.util.logging.Logger;

@RequestScoped
public class TravelAgentBookingRepository {

    @Inject
    @Named("logger")
    Logger log;

    @Inject
    EntityManager em;

    TravelAgentBooking findById(Long id) {
        return em.find(TravelAgentBooking.class, id);
    }

    List<TravelAgentBooking> findAllByCustomerId(Long customerId) {
        log.info("TravelAgentBooking.findAllByCustomerId(): Finding all TravelAgentBookings for Customer id: " + customerId);
        TypedQuery<TravelAgentBooking> query = em.createNamedQuery(TravelAgentBooking.FIND_BY_CUSTOMER_ID, TravelAgentBooking.class).setParameter("customerId", customerId);
        return query.getResultList();
    }

    public TravelAgentBooking create(TravelAgentBooking travelAgentBooking) {
        log.info("TravelAgentBooking.create(): Creating a new TravelAgentBooking with id: " + travelAgentBooking.getId()+ " for Customer id: " + travelAgentBooking.getCustomer().getId());
        em.persist(travelAgentBooking);
        return travelAgentBooking;
    }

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

    public int count() {
        log.info("TravelAgentBooking.count() - Counting all TA Bookings");
        Long count = em.createQuery("SELECT COUNT(tab) FROM TravelAgentBooking tab", Long.class).getSingleResult();
        return count.intValue();
    }
}
