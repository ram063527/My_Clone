package uk.ac.newcastle.enterprisemiddleware.guestBooking;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponses;
import uk.ac.newcastle.enterprisemiddleware.booking.Booking;
import uk.ac.newcastle.enterprisemiddleware.booking.exception.HotelNotFoundException;
import uk.ac.newcastle.enterprisemiddleware.booking.exception.UniqueBookingException;
import uk.ac.newcastle.enterprisemiddleware.customer.UniqueEmailException;
import uk.ac.newcastle.enterprisemiddleware.util.RestServiceException;

import javax.inject.Inject;
import javax.inject.Named;
import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import javax.validation.ValidationException;
import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

@Path("/guestbookings")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class GuestBookingRestService {

    @Inject
    @Named("logger")
    Logger log;

    @Inject
    GuestBookingService guestBookingService;


    @POST
    @Operation(
            summary = "Create a Guest Booking - Customer and Booking simultaneously",
            description = "Creates a new Customer and a new Booking in a single transaction."
    )
    @APIResponses( value = {
            @APIResponse(responseCode = "201", description = "Guest Booking created successfully, returning the created Booking object"),
            @APIResponse(responseCode = "400", description = "Invalid Customer or Booking data provided"),
            @APIResponse(responseCode = "404", description = "Hotel for Booking not found"),
            @APIResponse(responseCode = "409", description = "Conflict - Customer email already exists OR Booking for hotel/date already exists."),
            @APIResponse(responseCode = "500", description = "An error occurred while processing the Guest Booking")

    })
    public Response createGuestBooking(
            @RequestBody(description = "JSON Object representing Guest Booking with Customer and Booking details", required = true)
             GuestBooking guestBooking
    ){
        log.info("POST /guestbookings requested");
        if(guestBooking == null || guestBooking.getCustomer() == null || guestBooking.getBookingRequest() == null){
            log.warning("POST /guestbookings - Invalid GuestBooking data provided (null objects)");
            throw new RestServiceException("Bad Request: GuestBooking, Customer, and Booking data must be provided", Response.Status.BAD_REQUEST);
        }

        Response.ResponseBuilder builder;
        Booking createdBooking;

        try {
            createdBooking = guestBookingService.performManualTransaction(guestBooking);
            builder = Response.status(Response.Status.CREATED).entity(createdBooking);
            log.info("POST /guestbookings - GuestBooking created successfully with Booking ID: " + createdBooking.getId());
        }
        catch (ConstraintViolationException ce){
            Map<String,String> responseObj = new HashMap<>();
            for(ConstraintViolation<?> violation : ce.getConstraintViolations()) {
                responseObj.put(violation.getPropertyPath().toString(),violation.getMessage());
            }
            log.warning("POST /guestbookings - Validation failed: " + responseObj.toString());
            throw new RestServiceException("Bad Request: Validation failed",responseObj, Response.Status.BAD_REQUEST,ce );
        }
        catch (UniqueEmailException e){
            Map<String,String> responseObj = new HashMap<>();
            responseObj.put("customer.email", "A Customer with the email already exists.");
            log.warning("POST /guestbookings - Conflict: " + responseObj.toString());
            throw new RestServiceException("Conflict: Customer email already exists",responseObj, Response.Status.CONFLICT,e );
        }
        catch (UniqueBookingException e){
            Map<String,String> responseObj = new HashMap<>();
            responseObj.put("booking", "A Booking for the specified hotel and date already exists.");
            log.warning("POST /guestbookings - Conflict: " + responseObj.toString());
            throw new RestServiceException("Conflict: Booking for hotel/date already exists",responseObj, Response.Status.CONFLICT,e );
        }
        catch (HotelNotFoundException e){
            Map<String,String> responseObj = new HashMap<>();
            responseObj.put("booking.hotelId", "The specified Hotel for the Booking was not found.");
            log.warning("POST /guestbookings - Hotel not found: " + responseObj.toString());
            throw new RestServiceException("Not Found: Hotel for Booking not found",responseObj, Response.Status.NOT_FOUND,e );
        }
        catch (ValidationException ve){
            Map<String,String> ressponseObj = new HashMap<>();
            ressponseObj.put("error", ve.getMessage());
            log.warning("POST /guestbookings - Validation exception: " + ve.getMessage());
            throw new RestServiceException(ve.getMessage(),ressponseObj, Response.Status.BAD_REQUEST,ve );
        }
        catch (Exception e){
            log.severe("POST /guestbookings - Internal Server Error: " + e.getMessage());
            throw new RestServiceException("Internal Server Error: An error occurred while processing the Guest Booking",Response.Status.INTERNAL_SERVER_ERROR,e);
        }
        return builder.build();
    }
}
