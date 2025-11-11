package uk.ac.newcastle.enterprisemiddleware.booking;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponses;
import org.jboss.resteasy.reactive.Cache;
import uk.ac.newcastle.enterprisemiddleware.booking.dto.BookingRequestDto;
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

/**
 * <p>JAX-RS Endpoint for managing {@link Booking} entities.</p>
 *
 * <p>Provides RESTful operations to create, retrieve, and delete bookings.</p>
 *
 */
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
     * <p>Returns a list of all persisted {@link Booking} objects.</p>
     *
     * @return A Response containing a JSON array of Booking objects
     */

    @GET
    @Operation(
            summary = "Fetch all Bookings",
            description = "Returns a JSON array of all Booking objects."
    )
    @APIResponses( value = {
            @APIResponse(responseCode = "200", description = "List of all Bookings"),
            @APIResponse(responseCode = "500", description = "An unexpected error occurred")
    })
    public Response retrieveAllBookings() {
        log.info("GET /bookings requested");
        List<Booking> bookings = service.findAllBookings();
        return Response.ok(bookings).build();
    }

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
    @APIResponses (value = {
            @APIResponse(responseCode = "200", description = "List of Bookings for the specified Customer ID"),
            @APIResponse(responseCode = "404", description = "Customer with id not found"),
            @APIResponse(responseCode = "500", description = "An unexpected error occurred")
    })
    public Response retrieveBookingsByCustomerId(
            @Parameter(description = "Id of the Customer whose Bookings are to be fetched", required = true)
            @Schema(minimum = "1")
            @PathParam("customerId") Long customerId
    ) {
        log.info("GET /bookings/customer/" + customerId + " requested");
       try {
           List<Booking> bookings = service.findAllBookingsByCustomerId(customerId);
           return Response.ok(bookings).build();
       } catch (ValidationException ve) {
           Map<String,String> responseObj = new HashMap<>();
              responseObj.put("customerId", ve.getMessage());
           log.warning("GET /bookings/customer/" + customerId + " - Customer not found");
           throw new RestServiceException("Customer not found", responseObj, Response.Status.NOT_FOUND, ve);

       }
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
            @APIResponse(responseCode = "404", description = "Booking with id not found"),
            @APIResponse(responseCode = "500", description = "An unexpected error occurred")
    })
    public Response retrieveBookingById(
            @Parameter(description = "Id of the Booking to be fetched", required = true)
            @Schema(minimum = "1")
            @PathParam("id") Long id
    ) {
        log.info("GET /bookings/" + id + " requested");
        Booking booking = service.findBookingById(id);
        if (booking == null) {
            log.warning("GET /bookings/" + id + " - Booking not found");
            throw new RestServiceException("No Booking with the id " + id + " was found!", Response.Status.NOT_FOUND);
        }

        log.info("BookingRestService.retrieveBookingById() - Found booking with ID: " + id);
        return Response.ok(booking).build();
    }

    /**
     * <p>Creates a new Booking from the values provided in the request body.</p>
     *
     * <p>Validates the Booking object and then persists it to the database.<p/>
     *
     * @param bookingRequest The BookingRequestDto object to be created
     * @return A Response containing the created Booking
     */
    @POST
    @Operation(
            summary = "Add a new Booking to the database",
            description = "Creates a new Booking object in the database."
    )
    @APIResponses(value = {
            @APIResponse(responseCode = "201", description = "Booking created successfully"),
            @APIResponse(responseCode = "400", description = "Invalid Booking object supplied in request body or validation failed"),
            @APIResponse(responseCode = "404", description = "Customer or Hotel not found"),
            @APIResponse(responseCode = "409", description = "Booking conflicts with existing booking (hotel-date combination already exists)"),
            @APIResponse(responseCode = "500", description = "An unexpected error occurred")
    })
    @Transactional
    public Response createBooking(
            @RequestBody(description = "JSON representation of Booking object to be added to the database", required = true)
            BookingRequestDto bookingRequest
    ) {
        log.info("POST /bookings requested for Customer: " + (bookingRequest != null ? bookingRequest.getCustomerId() : "null") + " and Hotel: " + (bookingRequest != null ? bookingRequest.getHotelId() : "null"));
        if (bookingRequest == null) {
            throw new RestServiceException("Bad Request: BookingCreateRequest object must be provided", Response.Status.BAD_REQUEST);
        }

        Response.ResponseBuilder builder;
        Booking createdBooking;
        try {
            // convert DTO to entity and create booking
            createdBooking = service.createFromRequest(bookingRequest);

            builder = Response.status(Response.Status.CREATED).entity(createdBooking);

        } catch (ConstraintViolationException ce) {
            // Handle bean validation issues
            Map<String, String> responseObj = new HashMap<>();

            for (ConstraintViolation<?> violation : ce.getConstraintViolations()) {
                responseObj.put(violation.getPropertyPath().toString(), violation.getMessage());
            }
            log.warning("POST /bookings - Validation failed: " + responseObj.toString());
            throw new RestServiceException("Bad Request: Booking validation failed", responseObj, Response.Status.BAD_REQUEST, ce);

        } catch (CustomerNotFoundException e) {
            Map<String, String> responseObj = new HashMap<>();
            responseObj.put("customerId", e.getMessage());
            log.warning("POST /bookings - Customer not found: " + responseObj.toString());
            throw new RestServiceException("Bad Request: Customer not found", responseObj, Response.Status.NOT_FOUND, e);
        }
        catch (HotelNotFoundException e) {
            Map<String, String> responseObj = new HashMap<>();
            responseObj.put("hotelId", e.getMessage());
            log.warning("POST /bookings - Hotel not found: " + responseObj.toString());
            throw new RestServiceException("Bad Request: Hotel not found", responseObj, Response.Status.NOT_FOUND, e);
        }
        catch (UniqueBookingException e) {
            Map<String, String> responseObj = new HashMap<>();
            responseObj.put("bookingDate", "A booking already exists for this hotel on the specified date");
            log.warning("POST /bookings - Conflict: " + responseObj.toString());
            throw new RestServiceException("Conflict", responseObj, Response.Status.CONFLICT, e);
        }
        catch (Exception e) {
            // Handle unexpected exceptions
            log.severe("POST /bookings - Internal Server Error: " + e.getMessage());
            throw new RestServiceException(e.getMessage(), Response.Status.INTERNAL_SERVER_ERROR, e);
        }
        log.info("POST /bookings - Created booking with ID: " + createdBooking.getId());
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
            @APIResponse(responseCode = "404", description = "Booking with id not found"),
            @APIResponse(responseCode = "500", description = "An unexpected error occurred whilst processing the request")
    })
    @Transactional
    public Response deleteBooking(
            @Parameter(description = "Id of Booking to be deleted", required = true)
            @Schema(minimum = "1")
            @PathParam("id") Long id
    ) {
        log.info("DELETE /bookings/" + id + " requested");
        Response.ResponseBuilder builder;
        Booking booking = service.findBookingById(id);
        if (booking == null) {
            throw new RestServiceException("Booking with ID " + id + " does not exist", Response.Status.NOT_FOUND);
        }
        try {
            service.delete(id);
            builder = Response.status(Response.Status.NO_CONTENT);
        } catch (Exception e) {
            log.severe("DELETE /bookings/" + id + " - Internal Server Error: " + e.getMessage());
            throw new RestServiceException(e.getMessage(), Response.Status.INTERNAL_SERVER_ERROR, e);
        }
        log.info("DELETE /bookings/" + id + " - Deleted booking");
        return builder.build();
    }
}
