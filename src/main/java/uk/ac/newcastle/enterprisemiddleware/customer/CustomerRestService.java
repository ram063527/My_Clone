package uk.ac.newcastle.enterprisemiddleware.customer;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponses;
import org.jboss.resteasy.reactive.Cache;
import uk.ac.newcastle.enterprisemiddleware.booking.exception.CustomerNotFoundException;
import uk.ac.newcastle.enterprisemiddleware.contact.UniqueEmailException;
import uk.ac.newcastle.enterprisemiddleware.util.RestServiceException;
import javax.persistence.NoResultException;
import javax.inject.Inject;
import javax.inject.Named;
import javax.transaction.Transactional;
import javax.validation.ConstraintViolation;
import javax.validation.constraints.*;
import javax.validation.ConstraintViolationException;
import javax.validation.Valid;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

@Path("/customers")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class CustomerRestService {

    @Inject
    @Named("logger")
    Logger log;

    @Inject
    CustomerService service;

    @GET
    @Operation(summary = "Fetch all Customers", description = "Returns a JSON array of all stored Customers objects.")
    @APIResponse(responseCode = "200", description = "List of all Customers")
    public Response retrieveAllCustomers(
    ) {
        List<Customer> customers = service.findAllOrderedByName();
        return Response.ok(customers).build();
    }


    @GET
    @Cache
    @Path("/{id:[0-9]+}")
    @Operation(
            summary = "Fetch a Customer by id",
            description = "Returns a JSON representation of the Customer object with the provided id."
    )
    @APIResponses(value = {
            @APIResponse(responseCode = "200", description = "Customer found"),
            @APIResponse(responseCode = "404", description = "Customer with id not found")
    })
    public Response retrieveCustomerById(
            @Parameter(description = "Id of the Customer to be fetched", required = true)
            @Schema(minimum = "1")
            @PathParam("id") Long id
    ) {
        Customer customer = service.findById(id);
        if (customer == null) {
            throw new RestServiceException("No Customer with the id " + id + " was found!", Response.Status.NOT_FOUND);
        }
        return Response.ok(customer).build();
    }


    @GET
    @Cache
    @Path("/email/{email:.+}")
    @Operation(
            summary = "Fetch a Customer by email",
            description = "Returns a JSON representation of the Customer object with the provided email."
    )
    @APIResponses(value = {
            @APIResponse(responseCode = "200", description = "Customer found"),
            @APIResponse(responseCode = "404", description = "Customer with email not found")
    })
    public Response retrieveCustomerByEmail(
            @Parameter(description = "Email of the Customer to be fetched", required = true)
            @PathParam("email") String email
    ) {
        Customer customer;
        try {
            customer = service.findByEmail(email);
        } catch (NoResultException e) {
            throw new RestServiceException("No Customer with the email " + email + " was found!", Response.Status.NOT_FOUND);
        }
        return Response.ok(customer).build();
    }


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
        if(customer == null) {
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
            throw new RestServiceException("Bad Request: Validation failed",responseObj, Response.Status.BAD_REQUEST,ce );

        }
        catch (UniqueEmailException e){
            // Handle the unique email violation
            Map<String,String> responseObj = new HashMap<>();
            responseObj.put("email", "A Customer with the email address " + customer.getEmail() + " already exists. Please use a unique email address.");
            throw new RestServiceException("Bad Request: Unique email violation ",responseObj, Response.Status.CONFLICT,e);
        }
        catch (Exception e){
            // Handle generic exceptions
            throw new RestServiceException(e.getMessage(), Response.Status.INTERNAL_SERVER_ERROR, e);
        }
       log.info("createCusotomer() - Created Customer " + customer.getFirstName() + " " + customer.getLastName());
         return builder.build();
    }


    @DELETE
    @Path("/{id:[0-9]+}")
    @Operation(
            summary = "Delete a Customer by id",
            description = "Deletes the Customer object with the provided id from the database. This will also delete all associated bookings."
    )
    @APIResponses(value = {
            @APIResponse(responseCode = "200", description = "Customer deleted successfully"),
            @APIResponse(responseCode = "404", description = "Customer with id not found"),
            @APIResponse(responseCode = "500", description = "An unexpected error occurred")
    })
    @Transactional
    public Response deleteCustomerById(
            @Parameter(description = "Id of the Customer to be deleted", required = true)
            @Schema(minimum = "1")
            @PathParam("id") Long id
    ) {
        Response.ResponseBuilder builder;
        try {
            service.delete(id);
            builder = Response.status(Response.Status.NO_CONTENT);
        }
        catch (CustomerNotFoundException e){
            throw new RestServiceException("Customer with id " + id + " not found!", Response.Status.NOT_FOUND, e);
        }
        catch (Exception e){
            throw new RestServiceException(e.getMessage(), Response.Status.INTERNAL_SERVER_ERROR, e);
        }
        log.info("deleteCustomerById() - Deleted Customer with id " + id);
        return builder.build();
    }
}
