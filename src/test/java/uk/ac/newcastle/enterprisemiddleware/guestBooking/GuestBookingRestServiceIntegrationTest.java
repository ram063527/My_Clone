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
import uk.ac.newcastle.enterprisemiddleware.customer.CustomerRepository;
import uk.ac.newcastle.enterprisemiddleware.customer.CustomerService;
import uk.ac.newcastle.enterprisemiddleware.hotel.Hotel;
import uk.ac.newcastle.enterprisemiddleware.hotel.HotelService;
import uk.ac.newcastle.enterprisemiddleware.util.TestUtils;

import javax.inject.Inject;
import javax.persistence.EntityManager;
import javax.persistence.NoResultException;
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
    EntityManager em;

    @Inject
    CustomerService customerService;

    @Inject
    BookingRepository bookingRepository;


    private static Hotel testHotel;
    private static Long hotelId;

    private static Date futureDate;
    private static Date pastDate;
    private static Date futureDate2;

    private static GuestBooking validGuestBooking;
    private static Long createdGuestCustomerId;


    @Test
    @Transactional
    @Order(0)
    @DisplayName("Setup Database State")
     void setup(){
        // 1. Clean database
            em.createNativeQuery("DELETE FROM booking").executeUpdate();
            em.createNativeQuery("DELETE FROM customer").executeUpdate();
            em.createNativeQuery("DELETE FROM hotel").executeUpdate();
            em.flush();

        // 2. Create Prerequisite Hotel via Test Utils
        testHotel = TestUtils.createHotel("Guest Booking Hotel", "02222222221", "GB12NG");
        hotelId = testHotel.getId();
        assertNotNull(hotelId,"Hotel for guest booking tests was not created");


        // 3 setup future date
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 10);
        futureDate = cal.getTime();
        cal.add(Calendar.YEAR, -1);
        pastDate = cal.getTime();
        cal.add(Calendar.YEAR, 2);
        futureDate2 = cal.getTime();

        // 4. Prepare valid GuestBooking template
        Customer guestCustomer = new Customer();
        guestCustomer.setFirstName("Guest");
        guestCustomer.setLastName("User");
        guestCustomer.setEmail("guest-user@test.com");
        guestCustomer.setPhoneNumber("07000000000");

        Booking guestBooking = new Booking();
        guestBooking.setBookingDate(futureDate);

        Booking bookingPayload = new Booking();
        bookingPayload.setHotel(testHotel);
        bookingPayload.setBookingDate(futureDate);

        validGuestBooking = new GuestBooking();
        validGuestBooking.setCustomer(guestCustomer);
        validGuestBooking.setBooking(bookingPayload);


    }


    @Test
    @Order(1)
    @DisplayName("Test POST /guestbookings - Create Valid Guest Booking")
    void testCreateValidGuestBooking() {
        assertNotNull(validGuestBooking);

        List<Booking> bookingsBefore = bookingRepository.findByHotelIdAndDate(hotelId, futureDate);
        assertEquals(0, bookingsBefore.size());

        int customerId = given()
                .contentType(ContentType.JSON)
                .body(validGuestBooking)
                .when()
                .post("/guestbookings")
                .then()
                .statusCode(201)
                .body("customer.firstName", equalTo(validGuestBooking.getCustomer().getFirstName()))
                .body("customer.lastName", equalTo(validGuestBooking.getCustomer().getLastName()))
                .body("customer.email", equalTo(validGuestBooking.getCustomer().getEmail()))
                .body("customer.phoneNumber", equalTo(validGuestBooking.getCustomer().getPhoneNumber()))
                .extract()
                .jsonPath().getInt("customer.id");

        createdGuestCustomerId = (long) customerId;

        // Verify Customer was created
        assertNotNull(customerService.findById(createdGuestCustomerId), "Customer was not created properly.");
        // Verify Booking was created
        List<Booking> bookingsAfter = bookingRepository.findByHotelIdAndDate(hotelId, futureDate);
        assertEquals(1, bookingsAfter.size(), "Booking was not created properly.");

    }


    @Test
    @Order(2)
    @DisplayName("Test POST /guestbookings - Rollback due to Past Booking Date")
    void testCreateGuestBookingWithPastDate()  {

        // Create valid Customer Template
        Customer guestCustomer = new Customer();
        guestCustomer.setFirstName("Rollback");
        guestCustomer.setLastName("User");
        guestCustomer.setEmail("rollback-user@test.com");
        guestCustomer.setPhoneNumber("03333344444");

        Booking bookingPayload = new Booking();
        bookingPayload.setHotel(testHotel);
        bookingPayload.setBookingDate(pastDate);

        GuestBooking rollbackRequest = new GuestBooking();
        rollbackRequest.setCustomer(guestCustomer);
        rollbackRequest.setBooking(bookingPayload);

     given()
                .contentType(ContentType.JSON)
                .body(rollbackRequest)
                .when()
                .post("/guestbookings")
                .then()
                .statusCode(400)
                .body("error", containsStringIgnoringCase("Validation failed"))
                .body("reasons.bookingDate", containsString("must be in the future"));

        // Verify that neither Customer nor Booking were created

        assertThrows(NoResultException.class, () -> {
            customerService.findByEmail(guestCustomer.getEmail());
        }, "Customer should not have been created due to transaction rollback.");

    }

    @Test
    @Order(3)
    @DisplayName("POST /guestbookings - Rollback due to invalid Customer Email")
    void testCreateGuestBookingWithInvalidEmail()  {
        // Count before test
        List<Booking> bookingsBefore = bookingRepository.findByHotelIdAndDate(hotelId, futureDate2);
        assertEquals(0, bookingsBefore.size());


        // Create valid Customer Template
        Customer guestCustomer = new Customer();
        guestCustomer.setFirstName("Rollback");
        guestCustomer.setLastName("User");
        guestCustomer.setEmail("bad-email.com"); // <-- Invalid email
        guestCustomer.setPhoneNumber("03333355555");

        Booking bookingPayload = new Booking();
        bookingPayload.setHotel(testHotel);
        bookingPayload.setBookingDate(futureDate2);

        GuestBooking rollbackRequest = new GuestBooking();
        rollbackRequest.setCustomer(guestCustomer);
        rollbackRequest.setBooking(bookingPayload);


        given()
                .contentType(ContentType.JSON)
                .body(rollbackRequest)
                .when()
                .post("/guestbookings")
                .then()
                .statusCode(400)
                .body("error", containsStringIgnoringCase("Validation failed"))
                .body("reasons.email", containsString("The email address must be in the format of name@domain.com"));


        List<Booking> foundBookings = bookingRepository.findByHotelIdAndDate(hotelId, futureDate2);
        assertEquals(0, foundBookings.size(), "Booking should NOT have been created due to transaction rollback.");
    }


    @Test
    @Order(4)
    @DisplayName("POST /guestbookings - Conflict due to Duplicate Customer Email")
    void testCreateGuestBookingWithDuplicateEmail()  {
        List<Booking> bookingsBefore = bookingRepository.findByHotelIdAndDate(hotelId, futureDate2);
        assertEquals(0, bookingsBefore.size());

        Customer duplicateCustomer = new Customer();
        duplicateCustomer.setFirstName("Duplicate");
        duplicateCustomer.setLastName("Email");
        duplicateCustomer.setEmail(validGuestBooking.getCustomer().getEmail()); // <-- Duplicate
        duplicateCustomer.setPhoneNumber("09999988888");

        Booking bookingPayload = new Booking();
        bookingPayload.setHotel(testHotel);
        bookingPayload.setBookingDate(futureDate2);

        GuestBooking conflictRequest = new GuestBooking();
        conflictRequest.setCustomer(duplicateCustomer);
        conflictRequest.setBooking(bookingPayload);


        Response response = given()
                .contentType(ContentType.JSON)
                .body(conflictRequest)
                .when()
                .post("/guestbookings")
                .then()
                .statusCode(409)
                .body("error", containsStringIgnoringCase("Customer email already exists"))
                .body("reasons.'customer.email'", containsString("A Customer with the email already exists."))
                .extract().response();

        List<Booking> bookingsAfter = bookingRepository.findByHotelIdAndDate(hotelId, futureDate2);
        assertEquals(0, bookingsAfter.size(),
                "Booking should not have been created on email conflict.");


    }

    @Test
    @Order(5)
    @DisplayName("POST /guestbookings - Conflict due to Duplicate Booking for Hotel/Date")
    void testCreateGuestBookingWithDuplicateBooking() {
        Customer uniqueCustomer = new Customer();
        uniqueCustomer.setFirstName("Unique");
        uniqueCustomer.setLastName("Customer");
        uniqueCustomer.setEmail("unique-guest@test.com"); // <-- Unique email
        uniqueCustomer.setPhoneNumber("09999977777");

        Booking bookingPayload = new Booking();
        bookingPayload.setHotel(testHotel);
        bookingPayload.setBookingDate(futureDate);

        GuestBooking conflictRequest = new GuestBooking();
        conflictRequest.setCustomer(uniqueCustomer);
        conflictRequest.setBooking(bookingPayload);

        // New customer but booking for same hotel/date
        Response response = given()
                .contentType(ContentType.JSON)
                .body(conflictRequest)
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
            assertNotEquals(uniqueCustomer.getEmail(), c.getEmail());
        }
        // Booking should not be created
        List<Booking> foundBookings = bookingRepository.findByHotelIdAndDate(hotelId
                , futureDate);;
        // There should be only one booking from previous valid test
        assertEquals(1, foundBookings.size(), "Booking should NOT have been created due to transaction rollback.");


    }

    @Test
    @Order(6)
    @DisplayName("TEST /guestbookings - Bad Request Missing Customer Data")
    void testCreateGuestBookingMissingCustomerData()  {

        // Prepare GuestBooking data with missing Customer

        Booking bookingPayload = new Booking();
        bookingPayload.setHotel(testHotel);
        bookingPayload.setBookingDate(futureDate);

        GuestBooking missingCustomerBooking = new GuestBooking();
        missingCustomerBooking.setCustomer(null);
        missingCustomerBooking.setBooking(bookingPayload);

        given()
                .contentType(ContentType.JSON)
                .body(missingCustomerBooking)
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

        Customer validCustomer = new Customer();
        validCustomer.setFirstName("Unique");
        validCustomer.setLastName("Customer");
        validCustomer.setEmail("unique-guest@test.com");
        validCustomer.setPhoneNumber("09999977777");

        GuestBooking invalidBooking = new GuestBooking();
        invalidBooking.setCustomer(validCustomer);
        invalidBooking.setBooking(null);

        given()
                .contentType(ContentType.JSON)
                .body(invalidBooking)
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

        Customer uniqueCustomer = new Customer();
        uniqueCustomer.setFirstName("Unique");
        uniqueCustomer.setLastName("Customer");
        uniqueCustomer.setEmail("unique-guest@test.com"); // <-- Unique email
        uniqueCustomer.setPhoneNumber("09999977777");

        Booking bookingPayload = new Booking();
        bookingPayload.setHotel(null);
        bookingPayload.setBookingDate(futureDate);

        GuestBooking invalidBooking = new GuestBooking();
        invalidBooking.setCustomer(uniqueCustomer);
        invalidBooking.setBooking(bookingPayload);

    given()
                .contentType(ContentType.JSON)
                .body(invalidBooking)
                .when()
                .post("/guestbookings")
                .then()
                .statusCode(400)
                .body("error", containsStringIgnoringCase("Hotel information must be provided"));
    }



}