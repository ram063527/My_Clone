package uk.ac.newcastle.enterprisemiddleware.hotel;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponses;
import org.jboss.resteasy.reactive.Cache;
import uk.ac.newcastle.enterprisemiddleware.booking.exception.HotelNotFoundException;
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

@Path("/hotels")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)

/**
 * <p>JAX-RS Endpoint for managing {@link Hotel} entities.</p>
 *
 * <p>Provides RESTful operations to create, retrieve, and delete hotels.</p>
 *
 */
public class HotelRestService {

    @Inject
    @Named("logger")
    Logger log;

    @Inject
    HotelService service;

    /**
     * <p>Retrieves all Hotels, ordered by name.</p>
     * @return A Response containing a JSON array of all Hotels.
     */

    @GET
    @Operation(summary = "Fetch all Hotels", description = "Returns a JSON array of all Hotels in the database")
    @APIResponse(responseCode = "200", description = "List of all Hotels")
    @APIResponse(responseCode = "500", description = "An unexpected error occurred")
    public Response retrieveAllHotels() {
        log.info("GET /hotels requested");
        List<Hotel> hotels = service.findAllOrderedByName();
        return Response.ok(hotels).build();
    }


    /**
     * <p>Retrieves a specific Hotel by its ID.</p>
     * @param id The ID of the Hotel to retrieve.
     * @return A Response containing the Hotel or 404 if not found.
     */
    @GET
    @Cache
    @Path("/{id:[0-9]+}")
    @Operation(
            summary = "Fetch a Hotel by id",
            description = "Returns a JSON representation of the Hotel object with the provided id."
    )
    @APIResponses(value = {
            @APIResponse(responseCode = "200", description = "Hotel found"),
            @APIResponse(responseCode = "404", description = "Hotel with id not found"),
            @APIResponse(responseCode = "500", description = "An unexpected error occurred")

    })
    public Response retrieveHotelById(

            @Parameter(description = "Id of the Hotel to be fetched", required = true)
            @Schema(minimum = "1")
            @PathParam("id") Long id
    ) {
        log.info("GET /hotels/" + id + " requested");
        Hotel hotel = service.findById(id);
        if (hotel == null) {
            log.warning("GET /hotels/" + id + " - Hotel not found");
            throw new RestServiceException("Hotel with id " + id + " not found", Response.Status.NOT_FOUND);
        }
        return Response.ok(hotel).build();
    }

    /**
     * <p>Retrieves a specific Hotel by its phone number.</p>
     * @param phoneNumber The phone number of the Hotel to retrieve.
     * @return A Response containing the Hotel or 404 if not found.
     */
    @GET
    @Cache
    @Path("/phonenumber/{phoneNumber:0\\d{10}}")
    @Operation(
            summary = "Fetch a Hotel by phone number",
            description = "Returns a JSON representation of the Hotel object with the provided phone number."
    )
    @APIResponses(value = {
            @APIResponse(responseCode = "200", description = "Hotel found"),
            @APIResponse(responseCode = "404", description = "Hotel with phone number not found"),
            @APIResponse(responseCode = "500", description = "An unexpected error occurred")

    })
    public Response retrieveHotelByPhoneNumber(
            @Parameter(description = "Phone number of the Hotel to be fetched", required = true)
            @PathParam("phoneNumber") String phoneNumber
    ) {
        log.info("GET /hotels/phonenumber/" + phoneNumber + " requested");
       Hotel hotel;
       try {
              hotel = service.findByPhoneNumber(phoneNumber);
         } catch (NoResultException e) {
           log.warning("GET /hotels/phonenumber/" + phoneNumber + " - Hotel not found");
              throw new RestServiceException("Hotel with phone number " + phoneNumber + " not found", Response.Status.NOT_FOUND);
       }
        return Response.ok(hotel).build();
    }

    /**
     * <p>Creates a new Hotel.</p>
     * @param hotel The Hotel object to create.
     * @return A Response containing the created Hotel and a 201 status,
     * or 400/409 on validation/conflict failure.
     */
    @POST
    @Operation(
            summary = "Add a new Hotel",
            description = "Add a new Hotel object in the database."
    )
    @APIResponses(value = {
            @APIResponse(responseCode = "201", description = "Hotel created successfully"),
            @APIResponse(responseCode = "400", description = "Invalid Hotel object supplied"),
            @APIResponse(responseCode = "409", description = "Hotel with given phone number already exists"),
            @APIResponse(responseCode = "500", description = "An unexpected error occurred")
    })
    @Transactional
    public Response createHotel(
            @RequestBody(
                    description = "JSON representation of the Hotel object to be added to the database",
                    required = true)
             Hotel hotel
    ) {
        log.info("POST /hotels requested for hotel: " + (hotel != null ? hotel.getName() : "null"));
        if (hotel == null) {
            throw new RestServiceException("Bad Request: Hotel object must be provided", Response.Status.BAD_REQUEST);
        }
        Response.ResponseBuilder builder;
        try{
            // clear the id before creation if accidentally set
            hotel.setId(null);
            service.create(hotel);
            builder = Response.status(Response.Status.CREATED).entity(hotel);
        }
        catch (ConstraintViolationException ex){
            // Handle bean validation issues
            Map<String, String> responseObj = new HashMap<>();

            for(ConstraintViolation<?> violation : ex.getConstraintViolations()) {
                responseObj.put(violation.getPropertyPath().toString(), violation.getMessage());
            }
            log.warning("POST /hotels - Validation failed: " + responseObj.toString());
            throw new RestServiceException("Bad Request: Constraint Violation", responseObj, Response.Status.BAD_REQUEST,ex);
        }
        catch (UniquePhoneNumberException ex){
            Map<String, String> responseObj = new HashMap<>();
            responseObj.put("phoneNumber",ex.getMessage());
            log.warning("POST /hotels - Conflict: " + responseObj.toString());
            throw new RestServiceException("Bad Request: Phone number conflict", responseObj, Response.Status.CONFLICT,ex);
        }
        catch (Exception ex) {
            log.severe("POST /hotels - Internal Server Error: " + ex.getMessage());
            throw new RestServiceException(ex.getMessage(), Response.Status.INTERNAL_SERVER_ERROR, ex);
        }
        log.info("POST /hotels - Created Hotel " + hotel.getId());
        return builder.build();

    }

    /**
     * <p>Deletes a Hotel by its ID.</p>
     * <p>This operation will cascade and delete all associated {@link uk.ac.newcastle.enterprisemiddleware.booking.Booking}s
     * for this hotel.</p>
     *
     * @param id The ID of the Hotel to delete.
     * @return A 204 No Content response on success, or 404 if not found.
     */
    @DELETE
    @Path("/{id:[0-9]+}")
    @Operation(
            summary = "Delete a Hotel by id",
            description = "Deletes a Hotel object with the provided id from the database."
    )
    @APIResponses(value = {
            @APIResponse(responseCode = "204", description = "Hotel deleted successfully"),
            @APIResponse(responseCode = "404", description = "Hotel with id not found"),
            @APIResponse(responseCode = "409", description = "Cannot delete hotel due to existing active bookings"),
            @APIResponse(responseCode = "500", description = "An unexpected error occurred")
    })
    @Transactional
    public Response deleteHotelById(
            @Parameter(description = "Id of the Hotel to be deleted", required = true)
            @Schema(minimum = "1")
            @PathParam("id") Long id
    ) {
        log.info("DELETE /hotels/" + id + " requested");
        Response.ResponseBuilder builder;
        try {
            service.delete(id);
            builder = Response.status(Response.Status.NO_CONTENT);
        }
        catch (HotelNotFoundException ex){
            log.warning("DELETE /hotels/" + id + " - Hotel not found");
            throw new RestServiceException(ex.getMessage(), Response.Status.NOT_FOUND, ex);
        }
        catch (Exception ex) {
            log.severe("DELETE /hotels/" + id + " - Internal Server Error: " + ex.getMessage());
            throw new RestServiceException(ex.getMessage(), Response.Status.INTERNAL_SERVER_ERROR, ex);
        }
        log.info("DELETE /hotels/" + id + " - Deleted Hotel");
        return builder.build();
    }


}
