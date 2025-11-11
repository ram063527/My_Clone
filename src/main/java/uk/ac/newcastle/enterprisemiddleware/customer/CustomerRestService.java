package uk.ac.newcastle.enterprisemiddleware.customer;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponses;
import org.jboss.resteasy.reactive.Cache;
import uk.ac.newcastle.enterprisemiddleware.booking.exception.CustomerNotFoundException;
import uk.ac.newcastle.enterprisemiddleware.util.RestServiceException;

import javax.inject.Inject;
import javax.inject.Named;
import javax.persistence.NoResultException;
import javax.transaction.Transactional;
import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * <p>JAX-RS Endpoint for managing {@link Customer} entities.</p>
 *
 * <p>Provides RESTful operations to create, retrieve, and delete customers.</p>
 *
 */

@Path("/customers")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class CustomerRestService {

    @Inject
    @Named("logger")
    Logger log;

    @Inject
    CustomerService service;

    /**
     * <p>Returns a JSON array of all stored Customers.</p>
     *
     * @return A Response containing a JSON array of all Customers
     */
    @GET
    @Operation(summary = "GET TEST  all Customers", description = "Returns a JSON array of all stored Customers objects.")
    @APIResponse(responseCode = "200", description = "List of all Customers")
    @APIResponse(responseCode = "500", description = "An unexpected error occurred")
    public Response retrieveAllCustomers(
    ) {
        log.info("GET /customers requested");
        List<Customer> customers = service.findAllOrderedByName();
        return Response.ok(customers).build();
    }


    /**
     * <p>Retrieves a specific Customer by their ID.</p>
     * @param id The ID of the Customer to retrieve.
     * @return A Response containing the Customer or 404 if not found.
     */
    @GET
    @Cache
    @Path("/{id:[0-9]+}")
    @Operation(
            summary = "Fetch a Customer by id",
            description = "Returns a JSON representation of the Customer object with the provided id."
    )
    @APIResponses(value = {
            @APIResponse(responseCode = "200", description = "Customer found"),
            @APIResponse(responseCode = "404", description = "Customer with id not found"),
            @APIResponse(responseCode = "500", description = "An unexpected error occurred")

    })
    public Response retrieveCustomerById(
            @Parameter(description = "Id of the Customer to be fetched", required = true)
            @Schema(minimum = "1")
            @PathParam("id") Long id
    ) {
        log.info("GET /customers/" + id + " requested");
        Customer customer = service.findById(id);
        if (customer == null) {
            log.warning("GET /customers/" + id + " - Customer not found");
            throw new RestServiceException("No Customer with the id " + id + " was found!", Response.Status.NOT_FOUND);
        }
        return Response.ok(customer).build();
    }

    /**
     * <p>Retrieves a specific Customer by their email address.</p>
     * @param email The email of the Customer to retrieve.
     * @return A Response containing the Customer or 404 if not found.
     */

    @GET
    @Cache
    @Path("/email/{email:.+}")
    @Operation(
            summary = "Fetch a Customer by email",
            description = "Returns a JSON representation of the Customer object with the provided email."
    )
    @APIResponses(value = {
            @APIResponse(responseCode = "200", description = "Customer found"),
            @APIResponse(responseCode = "404", description = "Customer with email not found"),
            @APIResponse(responseCode = "500", description = "An unexpected error occurred")

    })
    public Response retrieveCustomerByEmail(
            @Parameter(description = "Email of the Customer to be fetched", required = true)
            @PathParam("email") String email
    ) {
        log.info("GET /customers/email/" + email + " requested");
        Customer customer;
        try {
            customer = service.findByEmail(email);
        } catch (NoResultException e) {
            log.warning("GET /customers/email/" + email + " - Customer not found");
            throw new RestServiceException("No Customer with the email " + email + " was found!", Response.Status.NOT_FOUND);
        }
        return Response.ok(customer).build();
    }

    /**
     * <p>Creates a new Customer.</p>
     * @param customer The Customer object to create.
     * @return A Response containing the created Customer and a 201 status,
     * or 400/409 on validation/conflict failure.
     */
    @POST
    @Operation(
            summary = "Add a new Customer",
            description = "Add a new Customer object in the database."
    )
    @APIResponses(value = {
            @APIResponse(responseCode = "201", description = "Customer created successfully"),
            @APIResponse(responseCode = "400", description = "Invalid Customer object supplied in the request body"),
            @APIResponse(responseCode = "409", description = "Customer with the same email already exists"),
            @APIResponse(responseCode = "500", description = "An unexpected error occurred")
    })
    @Transactional
    public Response createCustomer(
            @RequestBody(description = "JSON representation of the Customer object to be added to the database", required = true)
            Customer customer // No need of @Valid here // since we are handlinmg it in our service layer
    ) {
        log.info("POST /customers requested for email: " + (customer != null ? customer.getEmail() : "null"));
        if(customer == null) {
            log.warning("POST /customers - Bad Request: null customer object");
            throw new RestServiceException("Bad Request: Customer object must be provided", Response.Status.BAD_REQUEST);
        }

        Response.ResponseBuilder builder;

        try {
            // Clear the ID if accidentally set
            customer.setId(null);
            service.create(customer);
            builder = Response.status(Response.Status.CREATED).entity(customer);
        }
        catch (ConstraintViolationException ce){
            // Handle bean validation issues
            Map<String,String> responseObj = new HashMap<>();

            for(ConstraintViolation<?> violation : ce.getConstraintViolations()) {
                responseObj.put(violation.getPropertyPath().toString(), violation.getMessage());
            }
            log.warning("POST /customers - Validation failed: " + responseObj.toString());
            throw new RestServiceException("Bad Request: Validation failed",responseObj, Response.Status.BAD_REQUEST,ce );

        }
        catch (UniqueEmailException e){
            // Handle the unique email violation
            Map<String,String> responseObj = new HashMap<>();
            responseObj.put("email", "A Customer with the email address " + customer.getEmail() + " already exists. Please use a unique email address.");
            log.warning("POST /customers - Conflict: " + responseObj.toString());
            throw new RestServiceException("Bad Request: Unique email violation ",responseObj, Response.Status.CONFLICT,e);
        }
        catch (Exception e){
            // Handle generic exceptions
            log.severe("POST /customers - Internal Server Error: " + e.getMessage());
            throw new RestServiceException(e.getMessage(), Response.Status.INTERNAL_SERVER_ERROR, e);
        }
       log.info("createCusotomer() - Created Customer " + customer.getFirstName() + " " + customer.getLastName());
         return builder.build();
    }


    /**
     * <p>Deletes a Customer by their ID.</p>
     * <p>This operation will cascade and delete all associated {@link uk.ac.newcastle.enterprisemiddleware.booking.Booking}s
     * for this customer.</p>
     *
     * @param id The ID of the Customer to delete.
     * @return A 204 No Content response on success, or 404 if not found.
     */
    @DELETE
    @Path("/{id:[0-9]+}")
    @Operation(
            summary = "Delete a Customer by id",
            description = "Deletes the Customer object with the provided id from the database. This will also delete all associated bookings."
    )
    @APIResponses(value = {
            @APIResponse(responseCode = "204", description = "Customer deleted successfully"),
            @APIResponse(responseCode = "404", description = "Customer with id not found"),
            @APIResponse(responseCode = "409", description = "Cannot delete customer due to existing active bookings"),
            @APIResponse(responseCode = "500", description = "An unexpected error occurred")
    })
    @Transactional
    public Response deleteCustomerById(
            @Parameter(description = "Id of the Customer to be deleted", required = true)
            @Schema(minimum = "1")
            @PathParam("id") Long id
    ) {
        log.info("DELETE /customers/" + id + " requested");
        Response.ResponseBuilder builder;
        try {
            service.delete(id);
            builder = Response.status(Response.Status.NO_CONTENT);
        }
        catch (CustomerNotFoundException e){
            log.warning("DELETE /customers/" + id + " - Customer not found");
            throw new RestServiceException("Customer with id " + id + " not found!", Response.Status.NOT_FOUND, e);
        }
        catch (Exception e){
            log.severe("DELETE /customers/" + id + " - Internal Server Error: " + e.getMessage());
            throw new RestServiceException(e.getMessage(), Response.Status.INTERNAL_SERVER_ERROR, e);
        }
        log.info("DELETE /customers/" + id + " - Deleted Customer");
        return builder.build();
    }
}
