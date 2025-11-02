package uk.ac.newcastle.enterprisemiddleware.hotel;

import javax.enterprise.context.RequestScoped;
import javax.inject.Inject;
import javax.inject.Named;
import javax.persistence.EntityManager;
import javax.persistence.NoResultException;
import javax.persistence.TypedQuery;
import javax.validation.ConstraintViolationException;
import java.util.List;
import java.util.logging.Logger;

/**
 * <p>This is a Repository class and connects the Service/Control layer (see {@link HotelService} with the
 * Domain/Entity Object (see {@link Hotel}).<p/>
 *
 * <p>There are no access modifiers on the methods making them 'package' scope.  They should only be accessed by a
 * Service/Control object.<p/>
 *
 * @author Paritosh Pundlik Pal
 * @see Hotel
 * @see EntityManager
 */
@RequestScoped // Instantiated once per request
public class HotelRepository {

    @Inject
    @Named("logger")
    Logger log;

    @Inject
    EntityManager em;

    /**
     * <p>Returns a List of all persisted {@link Hotel} objects, sorted alphabetically by name.</p>
     *
     * @return List of Hotel objects
     */
    List<Hotel> findAllOrderedByName(){
        TypedQuery<Hotel> query = em.createNamedQuery(Hotel.FIND_ALL, Hotel.class);
        return query.getResultList();
    }

    /**
     * <p>Returns a single Hotel object, specified by a Long id.<p/>
     *
     * @param id The id field of the Hotel to be returned
     * @return The Hotel with the specified id
     */
    Hotel findById(Long id){
        return em.find(Hotel.class, id);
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
    Hotel findByPhoneNumber(String phoneNumber)  {
        TypedQuery<Hotel> query = em.createNamedQuery(Hotel.FIND_BY_PHONE_NUMBER, Hotel.class).setParameter("phoneNumber", phoneNumber);
        return query.getSingleResult();
    }

    /**
     * <p>Persists the provided Hotel object to the application database using the EntityManager.</p>
     *
     * <p>{@link EntityManager#persist(Object) persist(Object)} takes an entity instance, adds it to the
     * context and makes that instance managed (ie future updates to the entity will be tracked)</p>
     *
     * <p>persist(Object) will set the @GeneratedValue @Id for an object.</p>
     *
     * @param hotel The Hotel object to be persisted
     * @return The Hotel object that has been persisted
     * @throws ConstraintViolationException, ValidationException, Exception
     */
    public Hotel create(Hotel hotel){
        log.info("HotelRepository: createHotel() - Creating "+hotel.getName());
        em.persist(hotel);
        return hotel;
    }


    Hotel delete(Hotel hotel){
        log.info("HotelRepository: deleteHotel() - Deleting "+hotel.getName());
        if(hotel.getId()!=null){;
            em.remove(em.merge(hotel));
        }
        else{
            log.info("HotelRepository: deleteHotel() - No ID was found so can't Delete.");
        }
        return hotel;
    }

    /**
     * <p>Deletes all Hotel entities from the database.</p>
     * <p>This method is intended for testing purposes ONLY.</p>
     */
    public void deleteAll() {
        log.info("HotelRepository.deleteAll() - Deleting all Hotels");
        em.createQuery("DELETE FROM Hotel").executeUpdate();
    }

}
