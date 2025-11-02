package uk.ac.newcastle.enterprisemiddleware.travelagent.client;


import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import uk.ac.newcastle.enterprisemiddleware.booking.dto.BookingRequestDto;
import uk.ac.newcastle.enterprisemiddleware.travelagent.dtos.FlightBookingRequestDto;
import uk.ac.newcastle.enterprisemiddleware.travelagent.dtos.RemoteBookingResponseDto;
import uk.ac.newcastle.enterprisemiddleware.travelagent.dtos.RemoteCustomerResponseDto;

import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

@RegisterRestClient(configKey = "flight-api")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public interface FlightClient {

    @POST
    @Path("/bookings")
    RemoteBookingResponseDto createFlightBooking(FlightBookingRequestDto bookingRequestDto);

    @DELETE
    @Path("/bookings/{id}")
    void deleteFlightBooking(
            @PathParam("id") Long id
    );

    @GET
    @Path("/customers/email/{email}")
    RemoteCustomerResponseDto getCustomerByEmail(
            @PathParam("email") String email
    );

}
