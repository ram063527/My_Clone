package uk.ac.newcastle.enterprisemiddleware.booking;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.http.TestHTTPEndpoint;
import io.quarkus.test.h2.H2DatabaseTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.*;
import uk.ac.newcastle.enterprisemiddleware.contact.ContactRestService;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;
import uk.ac.newcastle.enterprisemiddleware.customer.CustomerService;
import uk.ac.newcastle.enterprisemiddleware.hotel.Hotel;

import io.restassured.response.Response;
import uk.ac.newcastle.enterprisemiddleware.hotel.HotelService;

import javax.inject.Inject;
import javax.transaction.Transactional;
import java.util.Calendar;
import java.util.Date;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
@TestHTTPEndpoint(BookingRestService.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@QuarkusTestResource(H2DatabaseTestResource.class)
class BookingRestServiceIntegrationTest {

    @Inject
    CustomerService customerService;

    @Inject
    HotelService hotelService;


    private static Booking bookingPayload;
    private static Hotel testHotel1;
    private static Hotel testHotel2;
    private static Customer testCustomer1;
    private static Customer testCustomer2;
    private static Customer testCustomer3; // this one will have no bookings

    private static Long createdCustomer1Id;
    private static Long createdCustomer2Id;
    private static Long createdCustomer3Id;
    private static Long createdHotel1Id;
    private static Long createdHotel2Id;



    private static Date futureDate1;
    private static Date futureDate2;
    private static Date futureDate3;
    private static Date pastDate;

    private static Long bookingId1;
    private static Long bookingId2;
    private static Long bookingId3;
    private static Long bookingId4;

    @BeforeAll
    static void setup() {

        // Create Test Customers --
        testCustomer1 = new Customer();
        testCustomer1.setFirstName("Alice");
        testCustomer1.setLastName("Smith");
        testCustomer1.setEmail("alice.smith@gmail.com");
        testCustomer1.setPhoneNumber("01111111111");

        testCustomer2 = new Customer();
        testCustomer2.setFirstName("Bob");
        testCustomer2.setLastName("Johnson");
        testCustomer2.setEmail("bob.johnson@gmail.com");
        testCustomer2.setPhoneNumber("02222222222");


        testCustomer3 = new Customer();
        testCustomer3.setFirstName("Charlie");
        testCustomer3.setLastName("Brown");
        testCustomer3.setEmail("charlie@gmail.com");
        testCustomer3.setPhoneNumber("05555555555");


        // Create Test Hotels --
        testHotel1 = new Hotel();
        testHotel1.setName("Grand Hotel");
        testHotel1.setPhoneNumber("03333333333");
        testHotel1.setPostcode("NE15PD");

        testHotel2 = new Hotel();
        testHotel2.setName("Seaside Inn");
        testHotel2.setPhoneNumber("04444444444");
        testHotel2.setPostcode("NE45FD");



        // Create Future and Past Dates --
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.YEAR, 1);
        futureDate1 = calendar.getTime();

        calendar.add(Calendar.MONTH, 1);
        futureDate2 = calendar.getTime();

        calendar.add(Calendar.YEAR, 2);
        futureDate3 = calendar.getTime();

        calendar.add(Calendar.YEAR, -4);
        pastDate = calendar.getTime();

//        createdCustomer1Id = createCustomer(testCustomer1);
//        createdCustomer2Id = createCustomer(testCustomer2);
//
//        createdHotel1Id = createHotel(testHotel1);
//        createdHotel2Id = createHotel(testHotel2);

        // Create Booking Payload --
        bookingPayload = new Booking();

    }
//    private static Long createCustomer(Customer customer) {
//        Response response = given()
//                .contentType(ContentType.JSON)
//                .body(customer)
//                .when()
//                .post("/customers")
//                .then()
//                .statusCode(201)
//                .extract().response();
//        return response.jsonPath().getLong("id");
//    }
//    private static Long createHotel(Hotel hotel) {
//        Response response = given()
//                .contentType(ContentType.JSON)
//                .body(hotel)
//                .when()
//                .post("/hotels")
//                .then()
//                .statusCode(201)
//                .extract().response();
//        return response.jsonPath().getLong("id");
//    }

    @Test
    @Order(0)
    @DisplayName("Setup - Create Test Dependencies")
    @Transactional
    void setupDependentEntities() throws Exception {
        Customer createdCustomer1 = customerService.create(testCustomer1);
        createdCustomer1Id = createdCustomer1.getId();

        Customer createdCustomer2 = customerService.create(testCustomer2);
        createdCustomer2Id = createdCustomer2.getId();

        Customer createdCustomer3 = customerService.create(testCustomer3);
        createdCustomer3Id = createdCustomer3.getId();

        Hotel createdHotel1 = hotelService.create(testHotel1);
        createdHotel1Id = createdHotel1.getId();

        Hotel createdHotel2 = hotelService.create(testHotel2);
        createdHotel2Id = createdHotel2.getId();

        // Verify setup
        assertNotNull(createdCustomer1Id, "Customer 1 ID should not be null");
        assertNotNull(createdCustomer2Id, "Customer 2 ID should not be null");
        assertNotNull(createdHotel1Id, "Hotel 1 ID should not be null");
        assertNotNull(createdHotel2Id, "Hotel 2 ID should not be null");
    }

    // --- Test Cases ---

    @Test
    @Order(1)
    @DisplayName("POST /bookings- Valid Booking")
    void testCreateValidBooking(){
        bookingPayload.setCustomerId(createdCustomer1Id);
        bookingPayload.setHotelId(createdHotel1Id);
        bookingPayload.setBookingDate(futureDate1);

        Response response = given()
                .contentType(ContentType.JSON)
                .body(bookingPayload)
                .when()
                .post()
                .then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("customerId", equalTo(createdCustomer1Id.intValue()))
                .body("hotelId", equalTo(createdHotel1Id.intValue()))
                .body("bookingDate", notNullValue())
                .extract().response();

        bookingId1 = response.jsonPath().getLong("id");

    }

    @Test
    @Order(2)
    @DisplayName("POST /bookings- Same Customer, Different Hotel, Same Date")
    void testCreateValidBooking_SameCustomerDiffHotelSameDate() {
        bookingPayload.setCustomerId(createdCustomer1Id);
        bookingPayload.setHotelId(createdHotel2Id); // Different Hotel
        bookingPayload.setBookingDate(futureDate1); // Same Date

        Response response = given()
                .contentType(ContentType.JSON)
                .body(bookingPayload)
                .when()
                .post()
                .then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("customerId", equalTo(createdCustomer1Id.intValue()))
                .body("hotelId", equalTo(createdHotel2Id.intValue()))
                .body("bookingDate", notNullValue())
                .extract().response();
        bookingId2 = response.jsonPath().getLong("id");
    }


    @Test
    @Order(3)
    @DisplayName("POST /bookings - Same Customer, Same Hotel, Different Date")
    void testCreateValidBooking_SameCustomerSameHotelDiffDate() {
        bookingPayload.setCustomerId(createdCustomer1Id);
        bookingPayload.setHotelId(createdHotel1Id); // Same Hotel
        bookingPayload.setBookingDate(futureDate2); // Different Date

        Response response = given()
                .contentType(ContentType.JSON)
                .body(bookingPayload)
                .when()
                .post()
                .then()
                .statusCode(201)
                .extract().response();
        bookingId3 = response.jsonPath().getLong("id");
    }

    // --- NOW test for Different Customer ---
    @Test
    @Order(4)
    @DisplayName("POST /bookings - Different Customer, Same Hotel, Different Date")
    void testCreateValidBooking_DiffCustomerSameHotelDiffDate() {
        bookingPayload.setCustomerId(createdCustomer2Id); // Different Customer
        bookingPayload.setHotelId(createdHotel1Id); // Same Hotel as booking1
        bookingPayload.setBookingDate(futureDate3); // Different Date

        Response response = given()
                .contentType(ContentType.JSON)
                .body(bookingPayload)
                .when()
                .post()
                .then()
                .statusCode(201)
                .extract().response();
        bookingId4 = response.jsonPath().getLong("id");
    }

    // --- Validation Tests ---
    @Test
    @Order(5)
    @DisplayName("POST /bookings - Null CustomerID")
    void testCreateBooking_NullCustomerId() {
        bookingPayload.setCustomerId(null); // Null Customer ID
        bookingPayload.setHotelId(createdHotel1Id);
        bookingPayload.setBookingDate(futureDate1);

        given()
                .contentType(ContentType.JSON)
                .body(bookingPayload)
                .when()
                .post()
                .then()
                .statusCode(400)
                .body("error", containsStringIgnoringCase("Bad Request: Booking validation failed"))
                .body("reasons.customerId", containsString("Customer ID must be provided"));
    }

    @Test
    @Order(6)
    @DisplayName("POST /bookings - Null HotelID")
    void testCreateBooking_NullHotelId() {
        bookingPayload.setCustomerId(createdCustomer1Id);
        bookingPayload.setHotelId(null); // Null Hotel ID
        bookingPayload.setBookingDate(futureDate1);

        given()
                .contentType(ContentType.JSON)
                .body(bookingPayload)
                .when()
                .post()
                .then()
                .statusCode(400)
                .body("error", containsStringIgnoringCase("Bad Request: Booking validation failed"))
                .body("reasons.hotelId", containsString("Hotel ID must be provided"));
    }

    @Test
    @Order(7)
    @DisplayName("POST /bookings - Null Booking Date")
    void testCreateBooking_NullBookingDate() {
        bookingPayload.setCustomerId(createdCustomer1Id);
        bookingPayload.setHotelId(createdHotel1Id);
        bookingPayload.setBookingDate(null); // Null Booking Date

        given()
                .contentType(ContentType.JSON)
                .body(bookingPayload)
                .when()
                .post()
                .then()
                .statusCode(400)
                .body("error", containsStringIgnoringCase("Bad Request: Booking validation failed"))
                .body("reasons.bookingDate", containsString("Booking date must be specified"));
    }

    @Test
    @Order(8)
    @DisplayName("POST /bookings - Past Booking Date")
    void testCreateBooking_PastBookingDate() {
        bookingPayload.setCustomerId(createdCustomer1Id);
        bookingPayload.setHotelId(createdHotel1Id);
        bookingPayload.setBookingDate(pastDate); // Past Booking Date

        given()
                .contentType(ContentType.JSON)
                .body(bookingPayload)
                .when()
                .post()
                .then()
                .statusCode(400)
                .body("error", containsStringIgnoringCase("Bad Request: Booking validation failed"))
                .body("reasons.bookingDate", containsString("Booking date must be in the future"));
    }

    @Test
    @Order(9)
    @DisplayName("POST /bookings - Null Body")
    void testCreateBooking_NullBody() {
        given()
                .contentType(ContentType.JSON)
                // NO Body
                .when()
                .post()
                .then()
                .statusCode(400)
                .body("error", containsStringIgnoringCase("Booking object must be provided"));

    }

    // --- Booking with non-existent Customer or Hotel ---
    @Test
    @Order(10)
    @DisplayName("POST /bookings - Non-existent Customer ID")
    void testCreateBooking_NonExistentCustomerId() {
        Long nonExistentCustomerId = 9999L;
        bookingPayload.setCustomerId(nonExistentCustomerId);
        bookingPayload.setHotelId(createdHotel1Id);
        bookingPayload.setBookingDate(futureDate1);

        given()
                .contentType(ContentType.JSON)
                .body(bookingPayload)
                .when()
                .post()
                .then()
                .statusCode(404)
                .body("reasons.customerId", containsString("Customer with ID " + nonExistentCustomerId + " does not exist."));
    }

    @Test
    @Order(11)
    @DisplayName("POST /bookings - Non-existent Hotel ID")
    void testCreateBooking_NonExistentHotelId() {
        Long nonExistentHotelId = 8888L;
        bookingPayload.setCustomerId(createdCustomer1Id);
        bookingPayload.setHotelId(nonExistentHotelId);
        bookingPayload.setBookingDate(futureDate1);

        given()
                .contentType(ContentType.JSON)
                .body(bookingPayload)
                .when()
                .post()
                .then()
                .statusCode(404)
                .body("reasons.hotelId", containsString("Hotel with ID " + nonExistentHotelId + " does not exist."));
    }

    // ---- Unique Constraint Violation Tests ----

    @Test
    @Order(12)
    @DisplayName("POST /bookings - Duplicate Booking for Same Customer, Hotel, and Date")
    void testCreateBooking_DuplicateBooking() {
        // Use details from first valid booking created in testCreateValidBooking
        bookingPayload.setCustomerId(createdCustomer1Id);
        bookingPayload.setHotelId(createdHotel1Id);
        bookingPayload.setBookingDate(futureDate1);

        given()
                .contentType(ContentType.JSON)
                .body(bookingPayload)
                .when()
                .post()
                .then()
                .statusCode(409)  // Conflict
                .body("error", containsStringIgnoringCase("Conflict"))
                .body("reasons.bookingDate", containsString("A booking already exists for this hotel on the specified date"));
    }

    @Test
    @Order(13)
    @DisplayName("POST /bookings - Duplicate Booking Different Customer Same Hotel Same Date")
    void testCreateBooking_HotelDateConflict(){
        // Same hotel and date as the first booking, but different customer
        bookingPayload.setCustomerId(createdCustomer2Id); // Different Customer
        bookingPayload.setHotelId(createdHotel1Id); // Same Hotel
        bookingPayload.setBookingDate(futureDate1); // Same Date
        given()
                .contentType(ContentType.JSON)
                .body(bookingPayload)
                .when()
                .post()
                .then()
                .statusCode(409)
                .body("error", containsStringIgnoringCase("Conflict"))
                .body("reasons.bookingDate", containsString("A booking already exists for this hotel on the specified date"));
    }


    @Test
    @Order(14)
    @DisplayName("GET /bookings/customer/{customerId} - Retrieve Bookings by Customer ID")
    void testGetBookingsByCustomerId() {
        given()
                .when()
                .get("/customer/{customerId}", createdCustomer1Id)
                .then()
                .statusCode(200)
                .body("size()", equalTo(3)); // Customer 1 has 3 bookings
    }

    @Test
    @Order(15)
    @DisplayName("GET /bookings/customer/{customerId} - No Bookings for Customer ID")
    void testGetBookingsByCustomerId_NoBookings() throws Exception {

        Response response = given()
                .when()
                .get("/customer/{customerId}", createdCustomer3Id)
                .then()
                .statusCode(200)
                .extract().response();
        Booking [] bookings = response.as(Booking[].class);
        assertEquals(0, bookings.length, "Expected no bookings for the new customer");

    }

    @Test
    @Order(16)
    @DisplayName("GET /bookings/customer/{customerId} - Non-existent Customer ID")
    void testGetBookingsByCustomerId_NonExistentCustomer() {
        Long nonExistentCustomerId = 7777L;
        given()
                .when()
                .get("/customer/" + nonExistentCustomerId)
                .then()
                .statusCode(404)
                .body("error", containsString("Customer not found"))
                .body("reasons.customerId", equalTo("Customer with ID " + nonExistentCustomerId + " does not exist."));
    }


    @Test
    @Order(17)
    @DisplayName("GET /bookings/{id} - Retrieve Booking by ID")
    void testGetBookingById() {
        assertNotNull(bookingId1, "Booking ID 1 should not be null");
        given()
                .when()
                .get("/{id}",bookingId1)
                .then()
                .statusCode(200)
                .body("id", equalTo(bookingId1.intValue()))
                .body("customerId", equalTo(createdCustomer1Id.intValue()))
                .body("hotelId", equalTo(createdHotel1Id.intValue()))
                .body("bookingDate", notNullValue());

    }

    @Test
    @Order(18)
    @DisplayName("GET /bookings/{id} - Non-existent Booking ID")
    void testGetBookingById_NonExistentBooking() {
        Long nonExistentBookingId = 6666L;
        given()
                .when()
                .get("/{id}" ,nonExistentBookingId)
                .then()
                .statusCode(404)
                .body("error", equalTo("No Booking with the id " + nonExistentBookingId + " was found!"));
    }

    // Delete bookings



    @Test
    @Order(19)
    @DisplayName("DELETE /bookings/{id} - Delete Booking by ID")
    void testDeleteBookingById() {
        assertNotNull(bookingId2, "Booking ID 2 should not be null");
        given()
                .when()
                .delete("/{id}", bookingId2)
                .then()
                .statusCode(204); // No Content

        // Verify Deletion
        given()
                .when()
                .get("/{id}", bookingId2)
                .then()
                .statusCode(404)
                .body("error", equalTo("No Booking with the id " + bookingId2 + " was found!"));
    }
    @Test
    @Order(20)
    @DisplayName("DELETE /bookings/{id} - Non-existent Booking ID")
    void testDeleteBookingById_NonExistentBooking() {
        Long nonExistentBookingId = 5555L;
        given()
                .when()
                .delete("/{id}", nonExistentBookingId)
                .then()
                .statusCode(404)
                .body("error", equalTo("Booking with ID " + nonExistentBookingId + " does not exist"));
    }

    @Test
    @Order(21)
    @DisplayName("POST /bookings - Create Booking After Deletion")
    void testCreateBooking_AfterDeletion() {
        // Reuse details from the deleted booking (bookingId2)
        bookingPayload.setCustomerId(createdCustomer1Id);
        bookingPayload.setHotelId(createdHotel2Id);
        bookingPayload.setBookingDate(futureDate1);

        Response response = given()
                .contentType(ContentType.JSON)
                .body(bookingPayload)
                .when()
                .post()
                .then()
                .statusCode(201)
                .extract().response();

    }

}