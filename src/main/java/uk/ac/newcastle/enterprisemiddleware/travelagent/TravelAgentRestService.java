package uk.ac.newcastle.enterprisemiddleware.travelagent;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponses;
import uk.ac.newcastle.enterprisemiddleware.travelagent.dtos.TravelAgentBookingRequestDto;
import uk.ac.newcastle.enterprisemiddleware.util.RestServiceException;

import javax.inject.Inject;
import javax.inject.Named;
import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import javax.validation.Valid;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * <p>JAX-RS Endpoint for managing aggregate {@link TravelAgentBooking}s.</p>
 *
 * <p>This service orchestrates bookings across multiple services (local Hotel,
 * remote Taxi, remote Flight) and provides create, list, and cancel operations
 * for the aggregate booking.</p>
 *
 */
@Path("/travelagentbookings")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class TravelAgentRestService {

    @Inject
    @Named("logger")
    Logger log;

    @Inject
    TravelAgentBookingService service;

    /**
     * <p>Retrieves all {@link TravelAgentBooking}s for a specific local Customer ID.</p>
     *
     * @param customerId The ID of the local customer.
     * @return A Response containing a list of aggregate bookings, or 404 if the customer is not found.
     */

    @GET
    @Path("/customers/{customerId:[0-9]+}")
    @Operation(summary = "Fetch all Travel Agent Bookings for a Customer", description = "Returns a list of Travel Agent Bookings for the Customer with the given customerId")
    @APIResponses({
            @APIResponse(responseCode = "200", description = "The list of Travel Agent Bookings for the Customer"),
            @APIResponse(responseCode = "404", description = "Customer with customerId not found")
    })
    public Response getBookingByCustomer(
            @Parameter(description = "The customerId of the Customer to retrieve Travel Agent Bookings for", required = true)
            @Schema(minimum = "1")
            @PathParam("customerId") Long customerId
    ){
        log.info("GET /travelagentbookings/customers/" + customerId + " requested");
        try {
            List<TravelAgentBooking> bookings = service.findAllByCustomerId(customerId);
            return Response.ok(bookings).build();
        }catch (RestServiceException e){
            log.warning("GET /travelagentbookings/customers/" + customerId + " - Error: " + e.getMessage());
            throw e;
        }catch (Exception e){
            log.severe("GET /travelagentbookings/customers/" + customerId + " - Internal Server Error: " + e.getMessage());
            throw new RestServiceException("Error retrieving bookings", Response.Status.INTERNAL_SERVER_ERROR, e);
        }
    }

    /**
     * <p>Creates a new aggregate {@link TravelAgentBooking}.</p>
     *
     * @param bookingRequestDto The DTO containing details for the hotel, taxi, and flight.
     * @return A Response containing the created aggregate booking (201), or an error
     * (400, 404, 409, 500, 502) if any part of the process fails.
     */
    @POST
    @Operation(summary = "Create a new Travel Agent Booking", description = "Creates a new Travel Agent Booking with the provided details")
    @APIResponses({
            @APIResponse(responseCode = "201", description = "Aggregate booking created successfully"),
            @APIResponse(responseCode = "400", description = "Bad Request: DTO validation failed (e.g., missing fields, dates in past"),
            @APIResponse(responseCode = "404", description = "Not Found: The specified local customer or local hotel does not exist"),
            @APIResponse(responseCode = "409", description = "Conflict: A local hotel booking for this hotel and date already exists."),
            @APIResponse(responseCode = "500", description = "Internal Server Error: A general server error occurred (e.g., agent email config issue, unexpected database error"),
            @APIResponse(responseCode = "502", description = "Bad Gateway: A remote service (Taxi or Flight) failed to create its booking. Rollback will be attempted.")
    })
    public Response createTravelAgentBooking(
            @RequestBody(description = "DTO containing details for all three bookings", required = true)
            @Valid TravelAgentBookingRequestDto bookingRequestDto
    ){
        log.info("POST /travelagentbookings requested for Customer: " + (bookingRequestDto != null ? bookingRequestDto.getLocalCustomerId() : "null"));
        try {
            TravelAgentBooking createdBooking = service.create(bookingRequestDto);
            return Response.status(Response.Status.CREATED).entity(createdBooking).build();
        }
        catch (ConstraintViolationException ce){
            Map<String,String> responseObj = new HashMap<>();
            for(ConstraintViolation<?> violation: ce.getConstraintViolations()) {
                responseObj.put(violation.getPropertyPath().toString(), violation.getMessage());
            }
            log.warning("POST /travelagentbookings - Validation failed: " + responseObj.toString());
            throw new RestServiceException("Bad Request: Validation failed.", Response.Status.BAD_REQUEST, ce);

        }
        catch (RestServiceException rse){
            throw rse;
        }
        catch (Exception e){
            log.severe("POST /travelagentbookings - Internal Server Error: " + e.getMessage());
            throw new RestServiceException("Internal Server Error: Could not create Travel Agent Booking.", Response.Status.INTERNAL_SERVER_ERROR, e);
        }
    }

    /**
     * <p>Cancels an aggregate {@link TravelAgentBooking} by its ID.</p>
     * <p>This triggers the compensating transactions to cancel the remote bookings
     * and delete the local bookings.</p>
     *
     * @param id The ID of the aggregate booking to cancel.
     * @return A 204 No Content response on success, or 404/500 on failure.
     */
    @DELETE
    @Path("/{id:[0-9]+}")
    @Operation(summary = "Cancel a Travel Agent Booking", description = "Cancels the Travel) Agent Booking with the given id")
    @APIResponses({
            @APIResponse(responseCode = "204", description = "Travel Agent Booking cancelled successfully"),
            @APIResponse(responseCode = "404", description = "Travel Agent Booking with the given id not found"),
            @APIResponse(responseCode = "500", description = "Error cancelling Travel Agent Booking")
    })
    public Response cancelTravelAgentBooking(
            @Parameter(description = "ID of the TravelAgentBooking to cancel", required = true)
            @PathParam("id") Long id) {
        log.info("DELETE /travelagentbookings/" + id + " requested");

        try {
            service.delete(id);
            log.info("DELETE /travelagentbookings/" + id + " - Deleted booking");
            return Response.noContent().build();
        } catch (RestServiceException e) {
            // Re-throw 404 if not found
            log.warning("DELETE /travelagentbookings/" + id + " - Error: " + e.getMessage());
            throw e;
        } catch (Exception e) {
            log.severe("DELETE /travelagentbookings/" + id + " - Internal Server Error: " + e.getMessage());
            throw new RestServiceException(e.getMessage(), Response.Status.INTERNAL_SERVER_ERROR, e);
        }
    }







}
