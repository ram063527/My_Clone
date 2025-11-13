package uk.ac.newcastle.enterprisemiddleware.travelagent;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.http.TestHTTPEndpoint;
import io.quarkus.test.h2.H2DatabaseTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.mockito.InjectMock;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.*;
import uk.ac.newcastle.enterprisemiddleware.booking.BookingRepository;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;
import uk.ac.newcastle.enterprisemiddleware.customer.CustomerRepository;
import uk.ac.newcastle.enterprisemiddleware.hotel.Hotel;
import uk.ac.newcastle.enterprisemiddleware.hotel.HotelRepository;
import uk.ac.newcastle.enterprisemiddleware.travelagent.client.FlightClient;
import uk.ac.newcastle.enterprisemiddleware.travelagent.client.TaxiClient;
import uk.ac.newcastle.enterprisemiddleware.travelagent.dtos.*;

import javax.enterprise.context.control.ActivateRequestContext;
import javax.inject.Inject;
import javax.transaction.Transactional;
import javax.ws.rs.WebApplicationException;
import java.util.Calendar;
import java.util.Date;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@QuarkusTest
@TestHTTPEndpoint(TravelAgentRestService.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Travel Agent REST Service Integration Tests")
@TestInstance(TestInstance.Lifecycle.PER_CLASS) // So we can use @BeforeAll non-static method
@QuarkusTestResource(H2DatabaseTestResource.class)
class TravelAgentRestServiceIntegrationTest {

    // Mock the external clients
    @InjectMock
    @RestClient
    TaxiClient taxiClient;

    @InjectMock
    @RestClient
    FlightClient flightClient;

    // Inject the repos

    @Inject
    TravelAgentBookingRepository aggregateRepository;

    @Inject
    CustomerRepository customerRepository;

    @Inject
    HotelRepository hotelRepository;

    @Inject
    BookingRepository bookingRepository;

    @Inject
    @ConfigProperty(name = "travel.agent.email")
    String agentEmail;

    // setup
    private static Customer localCustomer;
    private static Hotel localHotel, remoteTaxiSim, remoteFlightSim;
    private static Date futureDate;

    // Store created IDs
    private static Long localCustomerId;
    private static Long localHotelId, remoteTaxiSimId, remoteFlightSimId;

    // Remote IDs returned by mocks
    private static final Long MOCK_TAXI_BOOKING_ID = 201L;
    private static final Long MOCK_FLIGHT_BOOKING_ID = 301L;
    private static final Long MOCK_AGENT_CUSTOMER_ID_TAXI  = 99L;
    private static final Long MOCK_AGENT_CUSTOMER_ID_FLIGHT = 199L;


    @BeforeAll
    @Transactional
    @ActivateRequestContext
    void setupDbEntities(){
        // 1. Clean
        aggregateRepository.deleteAll();
        bookingRepository.deleteAll();
        customerRepository.deleteAll();
        hotelRepository.deleteAll();

        // 2. Create local customer
        localCustomer = new Customer();
        localCustomer.setFirstName("Local");
        localCustomer.setLastName("Customer");
        localCustomer.setEmail("local@gmail.com");
        localCustomer.setPhoneNumber("09881702990");
        localCustomer = customerRepository.create(localCustomer);
        localCustomerId = localCustomer.getId();

        // 3. Create local hotel
        localHotel = new Hotel();
        localHotel.setName("Local Hotel");
        localHotel.setPostcode("NE17RU");
        localHotel.setPhoneNumber("09834622456");
        localHotel = hotelRepository.create(localHotel);
        localHotelId = localHotel.getId();

        // 4. Create remote taxi sim hotel
        remoteTaxiSim = new Hotel();
        remoteTaxiSim.setName("Remote Taxi");
        remoteTaxiSim.setPostcode("TAX123");
        remoteTaxiSim.setPhoneNumber("01111111111");
        remoteTaxiSim = hotelRepository.create(remoteTaxiSim);
        remoteTaxiSimId = remoteTaxiSim.getId();

        // 5. Create remote flight sim hotel
        remoteFlightSim = new Hotel();
        remoteFlightSim.setName("Remote Flight");
        remoteFlightSim.setPostcode("FLI123");
        remoteFlightSim.setPhoneNumber("02222222222");
        remoteFlightSim = hotelRepository.create(remoteFlightSim);
        remoteFlightSimId = remoteFlightSim.getId();


        // 6. Create a future date
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DATE, 10);
        futureDate = cal.getTime();

        assertNotNull(localCustomerId);
        assertNotNull(localHotelId);
        assertNotNull(remoteTaxiSimId);
        assertNotNull(remoteFlightSimId);



    }

    @BeforeEach
    @Transactional
    void setupMock(){


        // 1. Reset mock
        reset(taxiClient,flightClient);

        // 2. Clean tables
        aggregateRepository.deleteAll();
        bookingRepository.deleteAll();

        // 3. Standard mock
        // Mock getCustomerByEmail calls
        RemoteCustomerResponseDto taxiAgentDto = new RemoteCustomerResponseDto();
        taxiAgentDto.setCustomerId(MOCK_AGENT_CUSTOMER_ID_TAXI);
        taxiAgentDto.setEmail(agentEmail);
        when(taxiClient.getCustomerByEmail(agentEmail)).thenReturn(taxiAgentDto);


        // Mock getFlightInformation call
        RemoteFlightDto mockFlightInfo = new RemoteFlightDto(
                remoteFlightSimId, // Use the ID from your test setup
                "MOCK-FL123",      // Mock flight number
                "MOCK-NCL",        // Mock origin
                "MOCK-LHR"         // Mock destination
        );
        when(flightClient.getFlightInformation(any(Long.class))).thenReturn(mockFlightInfo);

        // Flight agent
        RemoteCustomerResponseDto flightAgentDto = new RemoteCustomerResponseDto();
        flightAgentDto.setCustomerId(MOCK_AGENT_CUSTOMER_ID_FLIGHT);
        flightAgentDto.setEmail(agentEmail);
        flightAgentDto.setName("MockAgentName");
        flightAgentDto.setPhoneNumber("09876543210");
        when(flightClient.getCustomerByEmail(agentEmail)).thenReturn(flightAgentDto);

        // Mock Create booking calls
        RemoteBookingResponseDto taxiBookingDto = new RemoteBookingResponseDto();
        taxiBookingDto.setBookingId(MOCK_TAXI_BOOKING_ID);
        when(taxiClient.createTaxiBooking(any(TaxiBookingRequestDto.class))).thenReturn(taxiBookingDto);

        // Flight booking
        RemoteBookingResponseDto flightBookingDto = new RemoteBookingResponseDto();
        flightBookingDto.setBookingId(MOCK_FLIGHT_BOOKING_ID);
        when(flightClient.createFlightBooking(any(FlightBookingRequestDto.class))).thenReturn(flightBookingDto);

        // Mock deleteBooking calls
        doNothing().when(taxiClient).deleteTaxiBooking(any(Long.class));
        doNothing().when(flightClient).deleteFlightBooking(any(Long.class));


    }

    // Valid request body
    private TravelAgentBookingRequestDto createValidRequest(){
        TravelAgentBookingRequestDto request = new TravelAgentBookingRequestDto();
        request.setLocalCustomerId(localCustomerId);
        request.setHotelId(localHotelId);
        request.setHotelDate(futureDate);
        request.setTaxiId(remoteTaxiSimId);
        request.setTaxiDate(futureDate);
        request.setFlightId(remoteFlightSimId);
        request.setFlightDate(futureDate);
        return request;
    }

    @Test
    @Order(1)
    @DisplayName("Test POST /create Aggregate Booking - Valid")
    void testCreateAggregateBookingValid() {
        TravelAgentBookingRequestDto validRequest = createValidRequest();
        Response response = given()
                .contentType(ContentType.JSON)
                .body(validRequest)
                .when()
                .post()
                .then()
                .statusCode(201)
                .body("id",notNullValue())
                .body("customer.id",equalTo(localCustomer.getId().intValue()))
                .body("hotelBooking.hotel.id",equalTo(localHotel.getId().intValue()))
                .body("taxiBookingId",equalTo(MOCK_TAXI_BOOKING_ID.intValue()))
                .body("flightBookingId",equalTo(MOCK_FLIGHT_BOOKING_ID.intValue()))
                .extract().response();

        // Store created IDs for later tests
       Long createdAggregateId = response.jsonPath().getLong("id");
       Long createLocalHotelBookingId = response.jsonPath().getLong("hotelBooking.id");

        // Verify db
        assertEquals(1, aggregateRepository.count());
        assertEquals(1, bookingRepository.count());
        assertNotNull(bookingRepository.findById(createLocalHotelBookingId));
        assertNotNull(aggregateRepository.findById(createdAggregateId));

        // Verify mock calls were made.
        verify(taxiClient, times(1)).getCustomerByEmail(agentEmail);
        verify(flightClient, times(1)).getCustomerByEmail(agentEmail);
        verify(taxiClient, times(1)).createTaxiBooking(any(TaxiBookingRequestDto.class));
        verify(flightClient, times(1)).createFlightBooking(any(FlightBookingRequestDto.class));

        // Verify no rollback calls were made
        verify(taxiClient, times(0)).deleteTaxiBooking(any());
        verify(flightClient, times(0)).deleteFlightBooking(any());
    }

    @Test
    @Order(2)
    @DisplayName("POST / Test Rollback - Flight Booking Fails")
    void testCreateAggregateBooking_RollbackFlightFailure(){
        // 1. Setup mock to throw exception on flight booking
        when(flightClient.createFlightBooking(any(FlightBookingRequestDto.class)))
                .thenThrow(new WebApplicationException("Flight service is down",500));

        // 2. Create valid request
        TravelAgentBookingRequestDto validRequest = createValidRequest();

        // 3. Call endpoint
        given()
                .contentType(ContentType.JSON)
                .body(validRequest)
                .when()
                .post()
                .then()
                .statusCode(502);

        // 4. Verify no aggregate booking created
        assertEquals(0, aggregateRepository.count());
        assertEquals(0, bookingRepository.count());

        // 5. Verify mock interactions
        verify(taxiClient, times(1)).getCustomerByEmail(agentEmail);
        verify(flightClient, times(1)).getCustomerByEmail(agentEmail);
        verify(taxiClient, times(1)).createTaxiBooking(any(TaxiBookingRequestDto.class));
        verify(flightClient, times(1)).createFlightBooking(any(FlightBookingRequestDto.class));

        // 6. Verify rollback call made to taxi service
        verify(taxiClient, times(1)).deleteTaxiBooking(MOCK_TAXI_BOOKING_ID);
        verify(flightClient, times(0)).deleteFlightBooking(any());
    }

    @Test
    @Order(3)
    @DisplayName("POST / Test Rollback - Taxi Booking Fails")
    void testCreateAggregateBooking_RollbackTaxiFailure(){
        // 1. Setup mock to throw exception on taxi booking
        when(taxiClient.createTaxiBooking(any(TaxiBookingRequestDto.class)))
                .thenThrow(new WebApplicationException("Taxi service is down",500));

        // 2. Create valid request
        TravelAgentBookingRequestDto validRequest = createValidRequest();

        // 3. Call endpoint
        given()
                .contentType(ContentType.JSON)
                .body(validRequest)
                .when()
                .post()
                .then()
                .statusCode(502);

        // 4. Verify no aggregate booking created
        assertEquals(0, aggregateRepository.count());
        assertEquals(0, bookingRepository.count());

        // 5. Verify mock interactions
        verify(taxiClient, times(1)).getCustomerByEmail(agentEmail);
        verify(flightClient, times(1)).getCustomerByEmail(agentEmail);
        verify(taxiClient, times(1)).createTaxiBooking(any(TaxiBookingRequestDto.class));
        verify(flightClient, times(0)).createFlightBooking(any(FlightBookingRequestDto.class));

        // 6. Verify no rollback calls made since taxi booking failed first
        verify(taxiClient, times(0)).deleteTaxiBooking(any());
        verify(flightClient, times(0)).deleteFlightBooking(any());
    }

    @Test
    @Order(4)
    @DisplayName("POST / Test fail on Invalid Local Customer")
    void testCreateAggregateBooking_InvalidLocalCustomer(){
        TravelAgentBookingRequestDto invalidRequest = createValidRequest();
        invalidRequest.setLocalCustomerId(9999L); // Non-existent customer ID

        given()
                .contentType(ContentType.JSON)
                .body(invalidRequest)
                .when()
                .post()
                .then()
                .statusCode(404)
                .body("error",containsString("LOCAL Customer with id "+invalidRequest.getLocalCustomerId()+ " does not exist."));

        // Verify no bookings created
        assertEquals(0, aggregateRepository.count());
        assertEquals(0, bookingRepository.count());

    }

    @Test
    @Order(5)
    @DisplayName("DELETE / Cancel Valid Aggregate Booking")
    void testDeleteAggregateBookingValid(){
        TravelAgentBookingRequestDto validRequest = createValidRequest();
        Response createResponse = given()
                .contentType(ContentType.JSON)
                .body(validRequest)
                .when()
                .post()
                .then()
                .statusCode(201)
                .extract().response();

        Long createdAggregateId = createResponse.jsonPath().getLong("id");
        Long createdHotelBookingId = createResponse.jsonPath().getLong("hotelBooking.id");

        assertEquals(1, aggregateRepository.count());
        assertEquals(1, bookingRepository.count());
        reset(taxiClient,flightClient); // Reset mock interactions before delete test

        // Now delete
        given()
                .when()
                .delete("/{id}",createdAggregateId)
                .then()
                .statusCode(204);

        // Verify deleted
        verify(taxiClient, times(1)).deleteTaxiBooking(MOCK_TAXI_BOOKING_ID);
        verify(flightClient, times(1)).deleteFlightBooking(MOCK_FLIGHT_BOOKING_ID);

        assertEquals(0, aggregateRepository.count());
        assertEquals(0, bookingRepository.count());
    }

    @Test
    @Order(6)
    @DisplayName("DELETE / Non-Existing Booking")
    void testDeleteAggregateBooking_NonExisting(){
        Long nonExistingId = 9999L;
        given()
                .when()
                .delete("/{id}",nonExistingId)
                .then()
                .statusCode(404)
                .body("error",containsString("Cannot delete booking: Travel Agent Booking with ID "+ nonExistingId+ " not found"));

        // Verify no interactions with mocks
        verifyNoInteractions(taxiClient);
        verifyNoInteractions(flightClient);
    }
    @Test
    @Order(7)
    @DisplayName("GET /customers/{customerId} - Retrieve Bookings by Customer ID")
    void testGetBookingsByCustomerId() {
        // --- Setup: Create a booking ---
        TravelAgentBookingRequestDto validRequest = createValidRequest();
        given()
                .contentType(ContentType.JSON)
                .body(validRequest)
                .when()
                .post()
                .then()
                .statusCode(201);

        // --- Test: Retrieve the booking ---
        given()
                .when()
                .get("/customers/{customerId}", localCustomerId)
                .then()
                .statusCode(200)
                .body("size()", equalTo(1))
                .body("[0].customer.id", equalTo(localCustomerId.intValue()))
                .body("[0].taxiBookingId", equalTo(MOCK_TAXI_BOOKING_ID.intValue()));
    }

    @Test
    @Order(8)
    @DisplayName("GET /customers/{customerId} - Non-Existent Customer")
    void testGetBookingsByNonExistentCustomerId() {
        Long nonExistentId = 8888L;
        given()
                .when()
                .get("/customers/{customerId}", nonExistentId)
                .then()
                .statusCode(404)
                .body("error", containsString("not found"));
    }


}
