package uk.ac.newcastle.enterprisemiddleware.guestBooking;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.http.TestHTTPEndpoint;
import io.quarkus.test.h2.H2DatabaseTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;
import uk.ac.newcastle.enterprisemiddleware.booking.Booking;
import uk.ac.newcastle.enterprisemiddleware.booking.BookingRepository;
import uk.ac.newcastle.enterprisemiddleware.booking.BookingService;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;
import uk.ac.newcastle.enterprisemiddleware.customer.CustomerService;
import uk.ac.newcastle.enterprisemiddleware.hotel.Hotel;
import uk.ac.newcastle.enterprisemiddleware.hotel.HotelService;

import javax.inject.Inject;
import javax.persistence.EntityManager;
import javax.transaction.Transactional;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
//@TestHTTPEndpoint(BookingRestService.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@QuarkusTestResource(H2DatabaseTestResource.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class GuestBookingRestServiceIntegrationTest {

    @Inject
    GuestBookingRestService guestBookingRestService;

    @Inject
    BookingRepository bookingRepository;

    @Inject
    EntityManager em;

    @Inject
    HotelService hotelService;

    @Inject
    BookingService bookingService;
    @Inject
    CustomerService customerService;

    @BeforeAll
    @Transactional
    void cleanDatabase() {
        em.createNativeQuery("DELETE FROM booking").executeUpdate();
        em.createNativeQuery("DELETE FROM customer").executeUpdate();
        em.createNativeQuery("DELETE FROM hotel").executeUpdate();
        em.flush();
    }

    private static Hotel hotelTemplate;
    private static Long createdHotelId;

    private static Customer customerTemplate;
    private static Booking bookingTemplate;

    private static Date futureDate;
    private static Date pastDate;

    @BeforeAll
    @Transactional
    static void setup(){

        // setup future date
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 10);
        futureDate = cal.getTime();
        cal.add(Calendar.YEAR, -1);
        pastDate = cal.getTime();

        // Prepare Hotel Template
        hotelTemplate = new Hotel();
        hotelTemplate.setName("Urban Eats");
        hotelTemplate.setPhoneNumber("09403191675");
        hotelTemplate.setPostcode("NE17RU");

        // Prepare Customer data
        customerTemplate = new Customer();
        customerTemplate.setFirstName("Alice");
        customerTemplate.setLastName("Smith");
        customerTemplate.setEmail("alice@gmail.com");
        customerTemplate.setPhoneNumber("07123456789");

        // Prepare Booking data

    }

    @Test
    @Order(0)
    @DisplayName("Create Hotel for Guest Booking")
    @Transactional
    void testCreateHotel() throws Exception {
        Hotel persistedHotel = hotelService.create(hotelTemplate);
        assertNotNull(persistedHotel);
        createdHotelId = persistedHotel.getId();
        assertNotNull(createdHotelId);
    }

    @Test
    @Order(1)
    @DisplayName("POST /guestbookings - Create Guest Booking")
    void testCreateValidGuestBooking()  {

        bookingTemplate = new Booking();
        Hotel hotelRef = new Hotel();
        hotelRef.setId(createdHotelId);
        bookingTemplate.setHotel(hotelRef);
        // Prepare GuestBooking data

        Booking newBookingData = new Booking();
        newBookingData.setHotel(bookingTemplate.getHotel());
        newBookingData.setBookingDate(futureDate);

        GuestBooking payload = new  GuestBooking();
        payload.setCustomer(customerTemplate);
        payload.setBooking(newBookingData);

        Response response = given()
                .contentType(ContentType.JSON)
                .body(payload)
                .when()
                .post("/guestbookings")
                .then()
                .statusCode(201)
                .body("id",notNullValue())
                .body("customer", notNullValue())
                .body("customer.id", notNullValue())
                .body("customer.email",equalTo(customerTemplate.getEmail()))
                .body("hotel", notNullValue())
                .body("hotel.id", equalTo(createdHotelId.intValue()))
                .extract().response();

        Booking createdBookingResponse = response.as(Booking.class);
        Long createdCustomerId = createdBookingResponse.getCustomer().getId();
        Long createdBookingId = createdBookingResponse.getId();
        assertNotNull(createdCustomerId);
        assertNotNull(createdBookingId);

        // Verify if the customer and booking are created
        // 1. Verify Customer
        given()
                .when()
                .get("/customers/{id}", createdCustomerId)
                .then()
                .statusCode(200)
                .body("email", equalTo(customerTemplate.getEmail()));

        // 2. Verify Booking
        given()
                .when()
                .get("/bookings/{id}", createdBookingId)
                .then()
                .statusCode(200)
                .body("id", equalTo(createdBookingId.intValue()))
                .body("customer.id", equalTo(createdCustomerId.intValue()))
                .body("hotel.id", equalTo(createdHotelId.intValue()));
    }


    @Test
    @Order(2)
    @DisplayName("POST /guestbookings - Rollback due to Past Booking Date")
    void testCreateGuestBookingWithPastDate()  {

        // Create valid Customer Template
        Customer validCustomerTemplate = new Customer();
        validCustomerTemplate.setFirstName("Bob");
        validCustomerTemplate.setLastName("Johnson");
        validCustomerTemplate.setEmail("BobJohnValid@gmail.com");
        validCustomerTemplate.setPhoneNumber("07987654321");

        // Reuse hotel
        bookingTemplate = new Booking();
        Hotel hotelRef = new Hotel();
        hotelRef.setId(createdHotelId);
        bookingTemplate.setHotel(hotelRef);

        // Prepare GuestBooking data
        Booking newBookingData = new Booking();
        newBookingData.setHotel(bookingTemplate.getHotel());
        newBookingData.setBookingDate(pastDate);

        GuestBooking payload = new GuestBooking();
        payload.setCustomer(validCustomerTemplate);
        payload.setBooking(newBookingData);

     given()
                .contentType(ContentType.JSON)
                .body(payload)
                .when()
                .post("/guestbookings")
                .then()
                .statusCode(400)
                .body("error", containsStringIgnoringCase("Validation failed"))
                .body("reasons.bookingDate", containsString("must be in the future"));

        // Verify that neither Customer nor Booking were created
        // 1. Verify Customer does not exist
        given()
                .when()
                .get("/customers/email/{email}",validCustomerTemplate.getEmail())
                .then()
                .statusCode(404);

        // 2. Will have to think of a way to verify Booking non-existence without ID

        List<Booking> foundBookings = bookingRepository.findByHotelIdAndDate(createdHotelId, pastDate);
        assertEquals(0, foundBookings.size(), "Booking should NOT have been created due to transaction rollback.");


    }

    @Test
    @Order(3)
    @DisplayName("POST /guestbookings - Rollback due to invalid Customer Email")
    void testCreateGuestBookingWithInvalidEmail()  {
        // Create valid Customer Template
        Customer inValidCustomerTemplate = new Customer();
        inValidCustomerTemplate.setFirstName("Bob");
        inValidCustomerTemplate.setLastName("Johnson");
        inValidCustomerTemplate.setEmail("invalidJohngmail.com");
        inValidCustomerTemplate.setPhoneNumber("07927654321");

        // Reuse hotel
        bookingTemplate = new Booking();
        Hotel hotelRef = new Hotel();
        hotelRef.setId(createdHotelId);
        bookingTemplate.setHotel(hotelRef);

        // Prepare GuestBooking data
        Booking newBookingData = new Booking();
        newBookingData.setHotel(bookingTemplate.getHotel());
        newBookingData.setBookingDate(futureDate);

        GuestBooking payload = new GuestBooking();
        payload.setCustomer(inValidCustomerTemplate);
        payload.setBooking(newBookingData);

        given()
                .contentType(ContentType.JSON)
                .body(payload)
                .when()
                .post("/guestbookings")
                .then()
                .statusCode(400)
                .body("error", containsStringIgnoringCase("Validation failed"))
                .body("reasons.email", containsString("The email address must be in the format of name@domain.com"));

        // Verify customer not creaated
        List<Customer> customers = customerService.findAllOrderedByName();
        for(Customer c : customers){
            assertNotEquals(inValidCustomerTemplate.getEmail(), c.getEmail());
        }
        // Verify booking not created
        List<Booking> foundBookings = bookingRepository.findByHotelIdAndDate(createdHotelId, futureDate);
        // There should be only one booking from previous valid test
        assertEquals(1, foundBookings.size(), "Booking should NOT have been created due to transaction rollback.");
    }


    @Test
    @Order(4)
    @DisplayName("POST /guestbookings - Conflict due to Duplicate Customer Email")
    void testCreateGuestBookingWithDuplicateEmail()  {

        bookingTemplate = new Booking();
        Hotel hotelRef = new Hotel();
        hotelRef.setId(createdHotelId);
        bookingTemplate.setHotel(hotelRef);
        // Prepare GuestBooking data

        Booking newBookingData = new Booking();
        newBookingData.setHotel(bookingTemplate.getHotel());
        newBookingData.setBookingDate(futureDate);

        GuestBooking payload = new  GuestBooking();
        payload.setCustomer(customerTemplate);
        payload.setBooking(newBookingData);

        Response response = given()
                .contentType(ContentType.JSON)
                .body(payload)
                .when()
                .post("/guestbookings")
                .then()
                .statusCode(409)
                .body("error", containsStringIgnoringCase("Customer email already exists"))
                .body("reasons.'customer.email'", containsString("A Customer with the email already exists."))
                .extract().response();

        List<Customer> customers = customerService.findAllOrderedByName();
        assertEquals(1,customers.size(),"Only one customer should exist in the database");

    }

    @Test
    @Order(5)
    @DisplayName("POST /guestbookings - Conflict due to Duplicate Booking for Hotel/")
    void testCreateGuestBookingWithDuplicateBooking() {

        // Create valid Customer Template
        Customer validCustomerTemplate = new Customer();
        validCustomerTemplate.setFirstName("Charlie");
        validCustomerTemplate.setLastName("Brown");
        validCustomerTemplate.setEmail("charlie@gmail.com");
        validCustomerTemplate.setPhoneNumber("07333456789");

        // Reuse hotel
        bookingTemplate = new Booking();
        Hotel hotelRef = new Hotel();
        hotelRef.setId(createdHotelId);
        bookingTemplate.setHotel(hotelRef);
        // Prepare GuestBooking data

        Booking newBookingData = new Booking();
        newBookingData.setHotel(bookingTemplate.getHotel());
        newBookingData.setBookingDate(futureDate); // Same date as previous booking


        GuestBooking payload = new GuestBooking();
        payload.setCustomer(validCustomerTemplate); // New customer
        payload.setBooking(newBookingData);

        // New customer but booking for same hotel/date
        Response response = given()
                .contentType(ContentType.JSON)
                .body(payload)
                .when()
                .post("/guestbookings")
                .then()
                .statusCode(409)
                .body("error", containsStringIgnoringCase("Booking for hotel/date already exists"))
                .body("reasons.booking", containsString("A Booking for the specified hotel and date already exists."))
                .extract().response();

        // Customer should not be created
        List<Customer> customers = customerService.findAllOrderedByName();
        for (Customer c : customers) {
            assertNotEquals(validCustomerTemplate.getEmail(), c.getEmail());
        }
        // Booking should not be created
        List<Booking> foundBookings = bookingRepository.findByHotelIdAndDate(createdHotelId
                , futureDate);;
        // There should be only one booking from previous valid test
        assertEquals(1, foundBookings.size(), "Booking should NOT have been created due to transaction rollback.");


    }

    @Test
    @Order(6)
    @DisplayName("TEST /guestbookings - Bad Request Missing Customer Data")
    void testCreateGuestBookingMissingCustomerData()  {

        // Prepare GuestBooking data with missing Customer
        Booking newBookingData = new Booking();
        Hotel hotelRef = new Hotel();
        hotelRef.setId(createdHotelId);
        newBookingData.setHotel(hotelRef);
        newBookingData.setBookingDate(futureDate);

        GuestBooking payload = new GuestBooking();
        payload.setCustomer(null); // Missing Customer
        payload.setBooking(newBookingData);

        given()
                .contentType(ContentType.JSON)
                .body(payload)
                .when()
                .post("/guestbookings")
                .then()
                .statusCode(400)
                .body("error", containsStringIgnoringCase("GuestBooking, Customer, and Booking data must be provided"));

    }

    @Test
    @Order(7)
    @DisplayName("TEST /guestbookings - Bad Request Missing Booking Data")
    void testCreateGuestBookingMissingBookingData()  {
        // Prepare GuestBooking data with missing Booking
        GuestBooking payload = new GuestBooking();
        payload.setCustomer(customerTemplate);
        payload.setBooking(null); // Missing Booking

        given()
                .contentType(ContentType.JSON)
                .body(payload)
                .when()
                .post("/guestbookings")
                .then()
                .statusCode(400)
                .body("error", containsStringIgnoringCase("GuestBooking, Customer, and Booking data must be provided"));
    }

    @Test
    @Order(8)
    @DisplayName("TEST /guestbookings - Bad Request Missing Hotel Data")
    void testCreateGuestBookingMissingHotelData()  {

        Customer validCustomerTemplate = new Customer();
        validCustomerTemplate.setFirstName("Diana");
        validCustomerTemplate.setLastName("Prince");
        validCustomerTemplate.setEmail("diane@gmail.com");
        validCustomerTemplate.setPhoneNumber("07001234567");


        // Prepare GuestBooking data with missing Hotel
        Booking newBookingData = new Booking();
        newBookingData.setHotel(null); // Missing Hotel
        newBookingData.setBookingDate(futureDate);

        GuestBooking payload = new GuestBooking();
        payload.setCustomer(validCustomerTemplate);
        payload.setBooking(newBookingData);

    given()
                .contentType(ContentType.JSON)
                .body(payload)
                .when()
                .post("/guestbookings")
                .then()
                .statusCode(400)
                .body("error", containsStringIgnoringCase("Hotel information must be provided"));
    }



}