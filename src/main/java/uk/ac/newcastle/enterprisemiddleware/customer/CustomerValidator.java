package uk.ac.newcastle.enterprisemiddleware.customer;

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
 * <p>Validates {@link Customer} objects.</p>
 *
 * <p>This class provides validation logic, including bean validation
 * checks and database-driven uniqueness constraints (e.g., checking for
 * duplicate email addresses).</p>
 *
 */
@ApplicationScoped // Because we want only one instance of the validator in the application.
public class CustomerValidator {

    @Inject
    @Named("logger")
    Logger log;

    @Inject
    Validator validator;

    @Inject
    CustomerRepository crud;

    /**
     * <p>Validates the given Customer object and throws validation exceptions based on the type of error. If the error is standard
     * bean validation errors then it will throw a ConstraintValidationException with the set of the constraints violated.<p/>
     *
     *
     * <p>If the error is caused because an existing customer with the same email is registered it throws a regular validation
     * exception so that it can be interpreted separately.</p>
     *
     *
     * @param customer The Customer object to be validated
     * @throws ConstraintViolationException If Bean Validation errors exist
     * @throws ValidationException If customer with the same email already exists
     */
    void validateCustomer(Customer customer) throws ConstraintViolationException, ValidationException {
        Set<ConstraintViolation<Customer>> violations = validator.validate(customer);
        if(!violations.isEmpty()) {
            log.warning("Customer validation failed: " + violations.toString());
            throw new ConstraintViolationException(new HashSet<ConstraintViolation<?>>(violations));
        }
        if(emailAlreadyExists(customer.getEmail(), customer.getId())) {
            log.warning("Customer email conflict: " + customer.getEmail());
            throw new UniqueEmailException("Unique Email Violation");
        }
    }

    /**
     * <p>Checks if a customer with the same email address is already registered. This is the only way to easily capture the
     * "@UniqueConstraint(columnNames = "email")" constraint from the Customer class.</p>
     *
     * @param email The email to check
     * @param id The id of the customer to exclude from the check
     * @return boolean True if the email already exists, false otherwise
     */

    boolean emailAlreadyExists(String email, Long id) {
        Customer customerWithEmail = null;
        try {
            // Find any customer with the same email
            customerWithEmail = crud.findByEmail(email);
        } catch (NoResultException e) {
            return false;
        }
        if(id!=null && !customerWithEmail.getId().equals(id)) {
            // Email exists and doesn't belong to the user identified by id.
            return true;
        } else if(id==null && customerWithEmail!=null)  {
            // Email exists and we are creating a new customer.
            return true;
        } else {
            // Email belongs to the user identified by id.
            return false;
        }


    }
}
