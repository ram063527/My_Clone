package uk.ac.newcastle.enterprisemiddleware.travelagent;

import io.quarkus.test.common.http.TestHTTPEndpoint;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.mockito.InjectMock;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.*;
import uk.ac.newcastle.enterprisemiddleware.booking.BookingRepository;
import uk.ac.newcastle.enterprisemiddleware.booking.dto.BookingRequestDto;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;
import uk.ac.newcastle.enterprisemiddleware.customer.CustomerRepository;
import uk.ac.newcastle.enterprisemiddleware.hotel.Hotel;
import uk.ac.newcastle.enterprisemiddleware.hotel.HotelRepository;
import uk.ac.newcastle.enterprisemiddleware.travelagent.client.FlightClient;
import uk.ac.newcastle.enterprisemiddleware.travelagent.client.TaxiClient;
import uk.ac.newcastle.enterprisemiddleware.travelagent.dtos.RemoteBookingResponseDto;
import uk.ac.newcastle.enterprisemiddleware.travelagent.dtos.RemoteCustomerResponseDto;
import uk.ac.newcastle.enterprisemiddleware.travelagent.dtos.TravelAgentBookingRequestDto;

import javax.inject.Inject;
import javax.transaction.Transactional;
import javax.ws.rs.WebApplicationException;

import java.time.Instant;
import java.util.Calendar;
import java.util.Date;
import static org.mockito.Mockito.verify;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
//import static org.junit.jupiter.api.Assertions.assertTrue;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.Mockito.*;
//
@QuarkusTest
@TestHTTPEndpoint(TravelAgentRestService.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Travel Agent REST Service Integration Tests")
class TravelAgentRestServiceIntegrationTest {
/*
    @InjectMock
    @RestClient
    TaxiClient taxiClient;

    @InjectMock
    @RestClient
    FlightClient flightClient;

    @Inject
    TravelAgentBookingRepository aggregateRepository;

    @Inject
    CustomerRepository customerRepository;

    @Inject
    BookingRepository bookingRepository;

    @Inject
    HotelRepository hotelRepository;

    @Inject
    @ConfigProperty(name = "travel.agent.email")
    String agentEmail;

    static Customer localCustomer;
    static Hotel hotel, taxiSimHotel, flightSimHotel;
    static TravelAgentBookingRequestDto validRequest;

    static Date futureDate;

    static Long createdAggregatedId;
    static Long createdLocalHotelBookingId;

    // Setup the DB with our local entities (Customer, Hotel)
    // And define mock behavior for external service clients (Taxi, Flight)
    @BeforeEach
    @Transactional
    void setup() {


        // Clen up db from previous tests
        aggregateRepository.deleteAll();
        bookingRepository.deleteAll();
        customerRepository.deleteAll();
        hotelRepository.deleteAll();

        // Define a future date for bookings

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DATE, 10); // 10 days in the future
        futureDate = cal.getTime();

        // Create local Customer
        localCustomer = new Customer();
        localCustomer.setFirstName("Test");
        localCustomer.setLastName("User");
        localCustomer.setEmail("test@gmail.com");
        localCustomer.setPhoneNumber("09881702990");
        customerRepository.create(localCustomer);

        // Create local Hotel
        hotel = new Hotel();
        hotel.setName("Test Hotel");
        hotel.setPostcode("NE17RU");
        hotel.setPhoneNumber("09889898996");
        hotelRepository.create(hotel);

        // create Taxi and Flight Simulated as Hotels
        taxiSimHotel = new Hotel();
        taxiSimHotel.setName("Taxi Simulated Hotel");
        taxiSimHotel.setPostcode("TAX123");
        taxiSimHotel.setPhoneNumber("00000000001");
        hotelRepository.create(taxiSimHotel);

        // Flight simulated hotel
        flightSimHotel = new Hotel();
        flightSimHotel.setName("Flight Simulated Hotel");
        flightSimHotel.setPostcode("FLI5PD");
        flightSimHotel.setPhoneNumber("00000000002");
        hotelRepository.create(flightSimHotel);

        // Define a valid Travel Agent Booking Request DTO
        validRequest = new TravelAgentBookingRequestDto();
        validRequest.setLocalCustomerId(localCustomer.getId());
        validRequest.setHotelId(hotel.getId());
        validRequest.setHotelDate(futureDate);
        validRequest.setTaxiId(taxiSimHotel.getId());
        validRequest.setTaxiDate(futureDate);
        validRequest.setFlightId(flightSimHotel.getId());
        validRequest.setFlightDate(futureDate);

        // Define mock behavior for TaxiClient and FlightClient
        // 1. Mock getCustomerByEmail Calls
        RemoteCustomerResponseDto agentDto = new RemoteCustomerResponseDto();
        agentDto.setCustomerId(99L);
        agentDto.setEmail(agentEmail);
        // when the service calls getCustomerByEmail with agentEmail, return agentDto
        when(taxiClient.getCustomerByEmail(agentEmail)).thenReturn(agentDto);
        when(flightClient.getCustomerByEmail(agentEmail)).thenReturn(agentDto);

        // Mock the createBooking calls
        RemoteBookingResponseDto taxiBookingDto = new RemoteBookingResponseDto();
        taxiBookingDto.setBookingId(201L);
        when(taxiClient.createTaxiBooking(any(BookingRequestDto.class))).thenReturn(taxiBookingDto);

        RemoteBookingResponseDto flightBookingDto = new RemoteBookingResponseDto();
        flightBookingDto.setBookingId(301L);
        when(flightClient.createFlightBooking(any(BookingRequestDto.class))).thenReturn(flightBookingDto);

        // 3. Mock the "deleteBooking" calls (for the delete test)
        // By default, do nothing when delete is called
        doNothing().when(taxiClient).deleteTaxiBooking(any(Long.class));
        doNothing().when(flightClient).deleteFlightBooking(any(Long.class));

    }

    @Test
    @Order(1)
    @DisplayName("Test 1: Create Aggregate Booking (Happy Path)")
    void testCreateAggregateBooking_Success() {
        Response response = given()
                .contentType(ContentType.JSON)
                .body(validRequest)
                .when()
                .post()
                .then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("customer.id", equalTo(localCustomer.getId().intValue()))
                .body("hotelBooking.hotel.id", equalTo(hotel.getId().intValue()))
                .body("taxiBookingId", equalTo(202))
                .body("flightBookingId", equalTo(303))
                .extract().response();

        // Save the IDs for our other tests
        createdAggregatedId = response.jsonPath().getLong("id");
        createdLocalHotelBookingId = response.jsonPath().getLong("hotelBooking.id");

        // Verify local database state
        assertEquals(1, aggregateRepository.count());
        assertEquals(1, bookingRepository.count());
    }

    @Test
    @Order(2)
    @DisplayName("Test 2: Create Aggregate Booking (Rollback Path)")
    void testCreateAggregateBooking_Rollback() {
        // --- TEST SETUP: OVERRIDE MOCK ---
        // We redefine the mock for *this test only*.
        // We tell the FlightClient to FAIL.
        when(flightClient.createFlightBooking(any(BookingRequestDto.class)))
                .thenThrow(new WebApplicationException("No flights available", 409)); // 409 Conflict

        given()
                .contentType(ContentType.JSON)
                .body(validRequest)
                .when()
                .post()
                .then()
                // Our service's catch-all turns this into a 500
                .statusCode(500);

        // --- VERIFY ROLLBACK ---

        // 1. Verify LOCAL database was rolled back (due to @Transactional)
        assertEquals(0, aggregateRepository.count(), "Aggregate booking should NOT have been created");
        assertEquals(0, bookingRepository.count(), "Local hotel booking should have been ROLLED BACK");

        // 2. Verify REMOTE rollback was *attempted*
        // We check that taxiClient.deleteTaxiBooking(202L) was called by the catch block.
        verify(taxiClient, times(1)).deleteTaxiBooking(202L);
    }

    @Test
    @Order(3)
    @DisplayName("Test 3: Delete Aggregate Booking (Happy Path)")
    void testDeleteAggregateBooking_Success() {
        // First, create a successful booking to delete
        testCreateAggregateBooking_Success();

        // Verify it exists before deleting
        assertEquals(1, aggregateRepository.count());
        assertEquals(1, bookingRepository.count());

        // Now, test the DELETE endpoint
        given()
                .when()
                .delete("/" + createdAggregatedId)
                .then()
                .statusCode(204);

        // --- Verify Deletion ---

        // 1. Verify local entities are gone
        assertEquals(0, aggregateRepository.count(), "Aggregate booking should be deleted");

        // 2. Verify local Hotel booking was CASCADE-DELETED
        assertTrue(bookingRepository.findById(createdLocalHotelBookingId) == null,
                "Local hotel booking should be cascade-deleted");

        // 3. Verify remote services were called to delete
        verify(taxiClient, times(1)).deleteTaxiBooking(202L);
        verify(flightClient, times(1)).deleteFlightBooking(303L);
    }

    @Test
    @Order(4)
    @DisplayName("Test 4: Get Bookings By Customer")
    void testGetBookingsByCustomer() {
        // Create a booking to find
        testCreateAggregateBooking_Success();

        given()
                .when()
                .get("/customer/" + localCustomer.getId())
                .then()
                .statusCode(200)
                .body("size()", equalTo(1))
                .body("[0].id", equalTo(createdAggregatedId.intValue()));
    }

    @Test
    @Order(5)
    @DisplayName("Test 5: Validation Failure (Bad Request)")
    void testCreateAggregateBooking_ValidationFailure() {
        // Create an invalid request
        TravelAgentBookingRequestDto badRequest = new TravelAgentBookingRequestDto();
        badRequest.setLocalCustomerId(localCustomer.getId());
        badRequest.setHotelId(hotel.getId());
        badRequest.setHotelDate(Date.from(Instant.now().minus(1, ChronoUnit.DAYS))); // Date in the past

        given()
                .contentType(ContentType.JSON)
                .body(badRequest)
                .when()
                .post()
                .then()
                .statusCode(400) // Bad Request
                .body("hotelDate", equalTo("Hotel Booking Date must be in the future"));

        // Verify nothing was created
        assertEquals(0, aggregateRepository.count());
        assertEquals(0, bookingRepository.count());
    }

*/
}