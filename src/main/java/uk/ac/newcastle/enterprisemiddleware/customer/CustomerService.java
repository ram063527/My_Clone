package uk.ac.newcastle.enterprisemiddleware.customer;


import uk.ac.newcastle.enterprisemiddleware.booking.exception.CustomerNotFoundException;

import javax.enterprise.context.Dependent;
import javax.inject.Inject;
import javax.inject.Named;
import javax.validation.ValidationException;
import java.util.List;
import java.util.logging.Logger;
@Dependent // Instantiated per injection point - Will behave like the one who is injecting it.
public class CustomerService {

    @Inject
    @Named("logger")
    Logger log;

    @Inject
    CustomerValidator validator;

    @Inject
    CustomerRepository crud;


    /**
     * <p>Returns a list of all persisted {@link Customer} objects, sorted alphabetically by last name</p>
     * @return List of Customer objects
     */
    public List<Customer> findAllOrderedByName(){
        return crud.findAllOrderedByName();
    }

    /**
     * <p>Returns a single Customer object, specified by a Long id.<p/>
     *
     * @param id The id field of the Customer to be returned
     * @return The Customer with the specified id
     */
    public Customer findById(Long id) {
        return crud.findById(id);
    }

    /**
     * <p>Returns a single Customer object, specified by a String email.</p>
     *
     * <p>If there is no Customer with the specified email, NoResultException will be thrown.<p/>
     *
     * @param email The email field of the Customer to be returned
     * @return The first Customer with the specified email
     * @throws javax.persistence.NoResultException
     */
    public Customer findByEmail(String email) {
        return crud.findByEmail(email);
    }

    /**
     * <p>Creates a new Customer object in the database.<p/>
     * <p>Validates the data in the provided Customer object using a {@link CustomerValidator} object.<p/>
     * @param customer The Customer object to be created
     * @return The Customer object that has been successfully created
     * @throws javax.validation.ConstraintViolationException, ValidationException, Exception
     */

   public Customer create(Customer customer) throws Exception {
       log.info("CustomerService.create() - Creating " + customer.getFirstName() + " " + customer.getLastName());
         // Validate the customer using the bean validator.
        validator.validateCustomer(customer);
        // Write the customer to the database.
        return crud.create(customer);
   }


   public Customer delete(Long id) throws Exception {
         log.info("CustomerService.delete() - Deleting Customer with ID: " + id);
            Customer customer = crud.findById(id);
            if(customer == null){
                throw new CustomerNotFoundException("Customer with ID: " + id + " not found");
            }
            Customer deletedCustomer = crud.delete(customer);
            log.info("CustomerService.delete() - Deleted Customer with ID: " + id + " and all its associate bookings" );
            return deletedCustomer;

   }


}
