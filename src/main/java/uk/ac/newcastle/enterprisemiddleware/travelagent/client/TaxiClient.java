package uk.ac.newcastle.enterprisemiddleware.travelagent.client;

import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import uk.ac.newcastle.enterprisemiddleware.booking.dto.BookingRequestDto;
import uk.ac.newcastle.enterprisemiddleware.travelagent.dtos.RemoteBookingResponseDto;
import uk.ac.newcastle.enterprisemiddleware.travelagent.dtos.RemoteCustomerResponseDto;
import uk.ac.newcastle.enterprisemiddleware.travelagent.dtos.TaxiBookingRequestDto;

import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

/**
 * <p>MicroProfile REST Client interface for interacting with the remote Taxi booking service.</p>
 *
 * <p>The base URL for this client is configured in {@code application.properties}
 * with the key {@code quarkus.rest-client.taxi-api.url}.</p>
 *
 */

@RegisterRestClient(configKey = "taxi-api")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public interface TaxiClient {

    @POST
    @Path("/bookings")
    RemoteBookingResponseDto createTaxiBooking(TaxiBookingRequestDto bookingRequestDto);

    @DELETE
    @Path("/bookings/{id}")
    void deleteTaxiBooking(
            @PathParam("id") Long id
    );

    @GET
    @Path("/customers/email/{email}")
    RemoteCustomerResponseDto getCustomerByEmail(
            @PathParam("email") String email
    );


}
