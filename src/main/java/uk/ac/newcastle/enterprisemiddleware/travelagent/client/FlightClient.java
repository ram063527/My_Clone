package uk.ac.newcastle.enterprisemiddleware.travelagent.client;


import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import uk.ac.newcastle.enterprisemiddleware.booking.dto.BookingRequestDto;
import uk.ac.newcastle.enterprisemiddleware.travelagent.dtos.FlightBookingRequestDto;
import uk.ac.newcastle.enterprisemiddleware.travelagent.dtos.RemoteBookingResponseDto;
import uk.ac.newcastle.enterprisemiddleware.travelagent.dtos.RemoteCustomerResponseDto;
import uk.ac.newcastle.enterprisemiddleware.travelagent.dtos.RemoteFlightDto;

import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

/**
 * <p>MicroProfile REST Client interface for interacting with the remote Flight booking service.</p>
 *
 * <p>The base URL for this client is configured in {@code application.properties}
 * with the key {@code quarkus.rest-client.flight-api.url}.</p>
 *
 */
@RegisterRestClient(configKey = "flight-api")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public interface FlightClient {

    @POST
    @Path("/bookings")
    RemoteBookingResponseDto createFlightBooking(FlightBookingRequestDto bookingRequestDto);

    @GET
    @Path("/flights/{id}")
    RemoteFlightDto getFlightInformation(Long id);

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
