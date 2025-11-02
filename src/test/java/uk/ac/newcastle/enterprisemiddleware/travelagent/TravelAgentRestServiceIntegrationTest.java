package uk.ac.newcastle.enterprisemiddleware.travelagent;

import io.quarkus.test.Mock;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.http.TestHTTPEndpoint;
import io.quarkus.test.h2.H2DatabaseTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.mockito.InjectMock;
import io.quarkus.test.junit.mockito.InjectSpy;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.*;
import org.mockito.Mockito;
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

import javax.enterprise.context.control.ActivateRequestContext;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.transaction.Transactional;
import javax.ws.rs.Produces;
import java.util.Calendar;
import java.util.Date;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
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
    /*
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
    private static TravelAgentBookingRequestDto validRequest;
    private static Date futureDate;

    // Store created IDs
    private static Long createdAggregateId;
    private static Long createLocalHotelBookingId;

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
        customerRepository.create(localCustomer);

        // 3. Create local hotel
        localHotel = new Hotel();
        localHotel.setName("Local Hotel");
        localHotel.setPostcode("NE17RU");
        localHotel.setPhoneNumber("09834622456");
        hotelRepository.create(localHotel);

        // 4. Create remote taxi sim hotel
        remoteTaxiSim = new Hotel();
        remoteTaxiSim.setName("Remote Taxi");
        remoteTaxiSim.setPostcode("TAX123");
        remoteTaxiSim.setPhoneNumber("01111111111");
        hotelRepository.create(remoteTaxiSim);

        // 5. Create remote flight sim hotel
        remoteFlightSim = new Hotel();
        remoteFlightSim.setName("Remote Flight");
        remoteFlightSim.setPostcode("FLI123");
        remoteFlightSim.setPhoneNumber("02222222222");
        hotelRepository.create(remoteFlightSim);

        // 6. Create a future date
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DATE, 10);
        futureDate = cal.getTime();

        // 7. Prepare a valid booking request
        validRequest = new TravelAgentBookingRequestDto();
        validRequest.setLocalCustomerId(localCustomer.getId());
        validRequest.setHotelId(localHotel.getId());
        validRequest.setHotelDate(futureDate);
        validRequest.setTaxiId(remoteTaxiSim.getId());
        validRequest.setTaxiDate(futureDate);
        validRequest.setFlightId(remoteFlightSim.getId());
        validRequest.setFlightDate(futureDate);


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

        // Flight agent
        RemoteCustomerResponseDto flightAgentDto = new RemoteCustomerResponseDto();
        flightAgentDto.setCustomerId(MOCK_AGENT_CUSTOMER_ID_FLIGHT);
        flightAgentDto.setEmail(agentEmail);
        when(flightClient.getCustomerByEmail(agentEmail)).thenReturn(flightAgentDto);

        // Mock Create booking calls
        RemoteBookingResponseDto taxiBookingDto = new RemoteBookingResponseDto();
        taxiBookingDto.setBookingId(MOCK_TAXI_BOOKING_ID);
        when(taxiClient.createTaxiBooking(any(BookingRequestDto.class))).thenReturn(taxiBookingDto);

        // Flight booking
        RemoteBookingResponseDto flightBookingDto = new RemoteBookingResponseDto();
        flightBookingDto.setBookingId(MOCK_FLIGHT_BOOKING_ID);
        when(flightClient.createFlightBooking(any(BookingRequestDto.class))).thenReturn(flightBookingDto);

        // Mock deleteBooking calls
        doNothing().when(taxiClient).deleteTaxiBooking(any(Long.class));
        doNothing().when(flightClient).deleteFlightBooking(any(Long.class));


    }

    @Test
    @Order(1)
    @DisplayName("Test POST /create Aggregate Booking - Valid")
    void testCreateAggregateBookingValid() {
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
        createdAggregateId = response.jsonPath().getLong("id");
        createLocalHotelBookingId = response.jsonPath().getLong("hotelBooking.id");

        // Verify db
        assertEquals(1, aggregateRepository.count());
        assertEquals(1, bookingRepository.count());
        assertNotNull(bookingRepository.findById(createLocalHotelBookingId));



    }

         */

}
