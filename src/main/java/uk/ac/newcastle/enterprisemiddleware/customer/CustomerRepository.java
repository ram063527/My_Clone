package uk.ac.newcastle.enterprisemiddleware.customer;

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
 * <p>This is a Repository class and connects the Service/Control layer (see {@link CustomerService} with the
 * Domain/Entity Object (see {@link Customer}).<p/>
 *
 * <p>There are no access modifiers on the methods making them 'package' scope.  They should only be accessed by a
 * Service/Control object.<p/>
 *
 * @author Paritosh Pundlik Pal
 * @see Customer
 * @see EntityManager
 */
@RequestScoped // Instantiated per request
public class CustomerRepository {

    @Inject
    @Named("logger")
    Logger log;

    @Inject
    EntityManager em;

    /**
     * <p>Returns a List of all persisted {@link Customer} objects, sorted alphabetically by last name, then first name.</p>
     *
     * @return List of Customer objects
     */
    List<Customer> findAllOrderedByName(){
        TypedQuery<Customer> query = em.createNamedQuery(Customer.FIND_ALL, Customer.class);
        return query.getResultList();
    }


    /**
     * <p>Returns a single Customer object, specified by a Long id.<p/>
     *
     * @param id The id field of the Customer to be returned
     * @return The Customer with the specified id
     */
    Customer findById(Long id){
        return em.find(Customer.class, id);
    }

    /**
     * <p>Returns a single Customer object, specified by a String email.</p>
     *
     * <p>If there is no Customer with the specified email, NoResultException will be thrown.<p/>
     *
     * @param email The email field of the Customer to be returned
     * @return The Customer with the specified email
     * @throws NoResultException if no Customer found
     */
    Customer findByEmail(String email) {
        TypedQuery<Customer> query = em.createNamedQuery(Customer.FIND_BY_EMAIL, Customer.class).setParameter("email", email);
        return query.getSingleResult();
    }

    /**
     * <p>Persists the provided Customer object to the application database using the EntityManager.</p>
     *
     * <p>{@link EntityManager#persist(Object) persist(Object)} takes an entity instance, adds it to the
     * context and makes that instance managed (ie future updates to the entity will be tracked)</p>
     *
     * <p>persist(Object) will set the @GeneratedValue @Id for an object.</p>
     *
     * @param customer The Customer object to be persisted
     * @return The Customer object that has been persisted
     * @throws ConstraintViolationException, ValidationException, Exception
     */
    public Customer create(Customer customer) {
        log.info("CustomerRepository.createCustomer() - Creating " + customer.getFirstName() + " " + customer.getLastName());
        em.persist(customer);
        return customer;
    }

    Customer delete(Customer customer) {
        log.info("CustomerRepository.delete() - Deleting " + customer.getId());
        if(customer.getId()!= null){
            em.remove(em.merge(customer));
        }
        else {
            log.info("CustomerRepository.delete() - No ID was found so can't Delete.");

        }
        return customer;

    }

    /**
     * <p>Deletes all Customer entities from the database.</p>
     * <p>This method is intended for testing purposes ONLY.</p>
     */
    public void deleteAll() {
        log.info("CustomerRepository.deleteAll() - Deleting all Customers");
        em.createQuery("DELETE FROM Customer").executeUpdate();
    }


    public int count() {
        log.info("CustomerRepository.count() - Counting Customers");
        Long count = em.createQuery("SELECT COUNT(c) FROM Customer c", Long.class).getSingleResult();
        return count.intValue();
    }
}
