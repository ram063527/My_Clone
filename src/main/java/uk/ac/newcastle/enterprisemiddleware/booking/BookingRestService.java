package uk.ac.newcastle.enterprisemiddleware.booking;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponses;
import org.jboss.resteasy.reactive.Cache;
import uk.ac.newcastle.enterprisemiddleware.booking.exception.CustomerNotFoundException;
import uk.ac.newcastle.enterprisemiddleware.booking.exception.HotelNotFoundException;
import uk.ac.newcastle.enterprisemiddleware.booking.exception.UniqueBookingException;
import uk.ac.newcastle.enterprisemiddleware.util.RestServiceException;

import javax.inject.Inject;
import javax.inject.Named;
import javax.transaction.Transactional;
import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import javax.validation.ValidationException;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

@Path("/bookings")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class BookingRestService {
    @Inject
    @Named("logger")
    Logger log;

    @Inject
    BookingService service;

    /**
     * <p>Returns a list of all persisted {@link Booking} objects for a given Customer ID.</p>
     *
     * @param customerId The Long parameter value provided as a Customer's id
     * @return A Response containing a JSON array of Booking objects
     */
    @GET
    @Path("/customer/{customerId:[0-9]+}")
    @Operation(
            summary = "Fetch all Bookings for a Customer",
            description = "Returns a JSON array of all Booking objects for the specified Customer ID."
    )
    @APIResponse(responseCode = "200", description = "List of Bookings for the specified Customer ID")
    public Response retrieveBookingsByCustomerId(
            @Parameter(description = "Id of the Customer whose Bookings are to be fetched", required = true)
            @Schema(minimum = "1")
            @PathParam("customerId") Long customerId
    ) {
        if(customerId == null) {
            throw new RestServiceException("Customer ID must be provided", Response.Status.BAD_REQUEST);
        }
        List<Booking> bookings = service.findAllBookingsByCustomerId(customerId);
        log.info("BookingRestService.retrieveBookingsByCustomerId() - Found " + bookings.size
                () + " bookings for customer ID: " + customerId);
        return Response.ok(bookings).build();
    }

    /**
     * <p>Search for and return a Booking identified by id.</p>
     *
     * @param id The long parameter value provided as a Booking's id
     * @return A Response containing a single Booking
     */
    @GET
    @Cache
    @Path("/{id:[0-9]+}")
    @Operation(
            summary = "Fetch a Booking by id",
            description = "Returns a JSON representation of the Booking object with the provided id."
    )
    @APIResponses(value = {
            @APIResponse(responseCode = "200", description = "Booking found"),
            @APIResponse(responseCode = "404", description = "Booking with id not found")
    })
    public Response retrieveBookingById(
            @Parameter(description = "Id of the Booking to be fetched", required = true)
            @Schema(minimum = "1")
            @PathParam("id") Long id
    ) {
        Booking booking = service.findBookingById(id);
        if (booking == null) {
            throw new RestServiceException("No Booking with the id " + id + " was found!", Response.Status.NOT_FOUND);
        }

        log.info("BookingRestService.retrieveBookingById() - Found booking with ID: " + id);
        return Response.ok(booking).build();
    }

    /**
     * <p>Creates a new Booking from the values provided. Performs validation and will return a JAX-RS response with
     * either 201 (Resource created) or with a map of fields, and related errors.</p>
     *
     * @param booking The Booking object, constructed automatically from JSON input, to be <i>created</i> via
     * {@link BookingService#create(Booking)}
     * @return A Response indicating the outcome of the create operation
     */
    @POST
    @Operation(
            summary = "Add a new Booking to the database",
            description = "Creates a new Booking object in the database."
    )
    @APIResponses(value = {
            @APIResponse(responseCode = "201", description = "Booking created successfully"),
            @APIResponse(responseCode = "400", description = "Invalid Booking object supplied in request body or validation failed"),
            @APIResponse(responseCode = "409", description = "Booking conflicts with existing booking (hotel-date combination already exists)"),
            @APIResponse(responseCode = "500", description = "An unexpected error occurred")
    })
    @Transactional
    public Response createBooking(
            @RequestBody(description = "JSON representation of Booking object to be added to the database", required = true)
            Booking booking
    ) {
        if (booking == null) {
            throw new RestServiceException("Bad Request: Booking object must be provided", Response.Status.BAD_REQUEST);
        }

        Response.ResponseBuilder builder;

        try {
            // Clear the ID if accidentally set
            booking.setId(null);

            // Create the booking
            service.create(booking);
            builder = Response.status(Response.Status.CREATED).entity(booking);

        } catch (ConstraintViolationException ce) {
            // Handle bean validation issues
            Map<String, String> responseObj = new HashMap<>();

            for (ConstraintViolation<?> violation : ce.getConstraintViolations()) {
                responseObj.put(violation.getPropertyPath().toString(), violation.getMessage());
            }
            throw new RestServiceException("Bad Request: Validation failed", responseObj, Response.Status.BAD_REQUEST, ce);

        } catch (CustomerNotFoundException e) {
            Map<String, String> responseObj = new HashMap<>();
            responseObj.put("customerId", e.getMessage());
            throw new RestServiceException("Bad Request: Customer not found", responseObj, Response.Status.BAD_REQUEST, e);
        }
        catch (HotelNotFoundException e) {
            Map<String, String> responseObj = new HashMap<>();
            responseObj.put("hotelId", e.getMessage());
            throw new RestServiceException("Bad Request: Hotel not found", responseObj, Response.Status.BAD_REQUEST, e);
        }
        catch (UniqueBookingException e) {
            Map<String, String> responseObj = new HashMap<>();
            responseObj.put("booking", e.getMessage());
            throw new RestServiceException("Conflict: A booking for this customer at this hotel on this date already exists", responseObj, Response.Status.CONFLICT, e);
        }
        catch (Exception e) {
            // Handle unexpected exceptions
            throw new RestServiceException(e.getMessage(), Response.Status.INTERNAL_SERVER_ERROR, e);
        }

        log.info("BookingRestService.createBooking() - Created booking with ID: " + booking.getId() +
                " for customer: " + booking.getCustomerId() + " and hotel: " + booking.getHotelId());
        return builder.build();
    }

    /**
     * <p>Deletes a Booking using the ID provided. If the ID is not present then nothing can be deleted.</p>
     *
     * <p>Will return a JAX-RS response with either 204 NO CONTENT or with a map of fields, and related errors.</p>
     *
     * @param id The Long parameter value provided as the id of the Booking to be deleted
     * @return A Response indicating the outcome of the delete operation
     */
    @DELETE
    @Path("/{id:[0-9]+}")
    @Operation(
            summary = "Delete a Booking",
            description = "Delete a Booking from the database"
    )
    @APIResponses(value = {
            @APIResponse(responseCode = "204", description = "The booking has been successfully deleted"),
            @APIResponse(responseCode = "400", description = "Invalid Booking id supplied"),
            @APIResponse(responseCode = "404", description = "Booking with id not found"),
            @APIResponse(responseCode = "500", description = "An unexpected error occurred whilst processing the request")
    })
    @Transactional
    public Response deleteBooking(
            @Parameter(description = "Id of Booking to be deleted", required = true)
            @Schema(minimum = "1")
            @PathParam("id") Long id
    ) {
        Response.ResponseBuilder builder;
        Booking booking = service.findBookingById(id);
        if (booking == null) {
            throw new RestServiceException("Booking with ID " + id + " does not exist", Response.Status.NOT_FOUND);
        }
        try {
            service.delete(id);
            builder = Response.status(Response.Status.NO_CONTENT);
        } catch (Exception e) {
            throw new RestServiceException(e.getMessage(), Response.Status.INTERNAL_SERVER_ERROR, e);
        }
        log.info("BookingRestService.deleteBooking() - Deleted booking with ID: " + id);
        return builder.build();
    }
}
