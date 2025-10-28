package uk.ac.newcastle.enterprisemiddleware.hotel;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.http.TestHTTPEndpoint;
import io.quarkus.test.h2.H2DatabaseTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import uk.ac.newcastle.enterprisemiddleware.booking.BookingService;
import uk.ac.newcastle.enterprisemiddleware.booking.dto.BookingRequestDto;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;
import uk.ac.newcastle.enterprisemiddleware.customer.CustomerService;

import javax.inject.Inject;
import javax.persistence.EntityManager;
import javax.transaction.Transactional;

import java.util.Calendar;
import java.util.Date;

import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.when;
import static org.hamcrest.Matchers.*;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
//@TestHTTPEndpoint(HotelRestService.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@QuarkusTestResource(H2DatabaseTestResource.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class HotelRestServiceIntegrationTest {



    @Inject
    BookingService bookingService;

    @Inject
    CustomerService customerService;


    private static final Logger log = LoggerFactory.getLogger(HotelRestServiceIntegrationTest.class);
    private static Hotel hotel;
    private static Hotel hotel2;
    private static Long createdHotelId;
    private static Long createdHotel2Id;


    // Customer and Booking declerations for cascade tests

    private static Customer customer1;
    private static Customer customer2;

    private static Long createdCustomer1Id;
    private static Long createdCustomer2Id;

    // Our Hotel will have 3 bookings associated with it

    private static BookingRequestDto bookingPayload1;
    private static Long createdBooking1Id;
    private static BookingRequestDto bookingPayload2;
    private static Long createdBooking2Id;
    private static BookingRequestDto bookingPayload3;
    private static Long createdBooking3Id;

    // Dates for the bookings (Remember Date + Hotel defines uniqueness)
    private static Date futureDate1;
    private static Date futureDate2;
    private static Date futureDate3;



    @Inject
    EntityManager em;  //

    @BeforeAll  //
    @Transactional
    void cleanDatabase() {
        em.createNativeQuery("DELETE FROM booking").executeUpdate();
        em.createNativeQuery("DELETE FROM customer").executeUpdate();
        em.createNativeQuery("DELETE FROM hotel").executeUpdate();
        em.flush();
    }

    @BeforeAll
    static void setupTestData() {
        hotel = new Hotel();
        hotel.setName("Urban Eats");
        hotel.setPhoneNumber("07788997788"); // Valid Phone
        hotel.setPostcode("NE17RU"); // Valid Postcode

        // Added second for sorting test
        hotel2 = new Hotel();
        hotel2.setName("Alpha Stay");
        hotel2.setPhoneNumber("09876543210"); // Valid Phone
        hotel2.setPostcode("NE45PD"); // Valid Postcode
    }

    @Test
    @Order(0)
    @DisplayName("Test GET /hotels - Empty Database")
    void testRetrieveHotelsEmptyDatabase() {
        Response response = when()
                .get("/hotels")
                .then()
                .statusCode(200)
                .extract()
                .response();
        Hotel[] retrievedHotels = response.body().as(Hotel[].class);
        assertEquals(0, retrievedHotels.length,"Should retrieve an empty hotel list");
    }

    @Test
    @Order(1)
    @DisplayName("Test POST /hotels - Create First Valid Hotel")
    void testCreateValidHotel(){
        Response response = given()
                .contentType(ContentType.JSON)
                .body(hotel)
                .when()
                .post("/hotels")
                .then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("name", equalTo(hotel.getName()))
                .body("phoneNumber", equalTo(hotel.getPhoneNumber()))
                .body("postcode", equalTo(hotel.getPostcode()))
                .extract()
                .response();

        Hotel createdHotel = response.body().as(Hotel.class);
        createdHotelId = createdHotel.getId();
    }

    @Test
    @Order(2)
    @DisplayName("Test POST /hotels - Create Second Valid Hotel (for sorting)")
    void testCreateValidHotel2(){
        Response response = given()
                .contentType(ContentType.JSON)
                .body(hotel2)
                .when()
                .post("/hotels")
                .then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("name", equalTo(hotel2.getName()))
                .body("phoneNumber", equalTo(hotel2.getPhoneNumber()))
                .body("postcode", equalTo(hotel2.getPostcode()))
                .extract()
                .response();
        Hotel createdHotel = response.body().as(Hotel.class);
        createdHotel2Id = createdHotel.getId();

    }


    @Test
    @Order(3)
    @DisplayName("Test POST /hotels - Duplicate Phone Number")
    void testCreateInvalidHotelDuplicatePhoneNumber(){
        given()
                .contentType(ContentType.JSON)
                .body(hotel)
                .when()
                .post("/hotels")
                .then()
                .statusCode(409)
                .body("error",containsStringIgnoringCase("Conflict"))
                .body("reasons.phoneNumber", containsStringIgnoringCase("Unique Phone Number Violation"));
    }

    @Test
    @Order(4)
    @DisplayName("Test POST /hotels - Invalid Phone Number Format")
    void testCreateInvalidHotelPhoneNumberFormat(){
        Hotel invalidHotel = new Hotel();
        invalidHotel.setName("Test Hotel");
        invalidHotel.setPhoneNumber("12345"); // Invalid Phone Number
        invalidHotel.setPostcode("NE17RU");

        given()
                .contentType(ContentType.JSON)
                .body(invalidHotel)
                .when()
                .post("/hotels")
                .then()
                .statusCode(400)
                .body("error",notNullValue())
                .body("reasons.phoneNumber", containsString("Phone number must start with 0 and be exactly 11 digits"));
    }

    @Test
    @Order(4)
    @DisplayName("Test POST /hotels - Invalid name (Empty)")
    void testCreateInvalidHotelEmptyName(){
        Hotel invalidHotel = new Hotel();
        invalidHotel.setName(""); // Empty Name
        invalidHotel.setPhoneNumber("09876543210");
        invalidHotel.setPostcode("NE17RU");

        given()
                .contentType(ContentType.JSON)
                .body(invalidHotel)
                .when()
                .post("/hotels")
                .then()
                .statusCode(400)
                .body("error",notNullValue())
                .body("reasons.name",notNullValue());
    }

    @Test
    @Order(4)
    @DisplayName("Test POST /hotels - Name with Numbers")
    void testCreateInvalidHotelWithNumbers(){
        Hotel invalidHotel = new Hotel();
        invalidHotel.setName("Hotel@34"); // Empty Name
        invalidHotel.setPhoneNumber("09876543210");
        invalidHotel.setPostcode("NE17RU");

        given()
                .contentType(ContentType.JSON)
                .body(invalidHotel)
                .when()
                .post("/hotels")
                .then()
                .statusCode(400)
                .body("error",notNullValue())
                .body("reasons.name",notNullValue());
    }



    @Test
    @Order(4)
    @DisplayName("Test POST /hotels - Invalid Postcode Format")
    void testCreateInvalidHotelPostcodeFormat(){
        Hotel invalidHotel = new Hotel();
        invalidHotel.setName("Test Hotel");
        invalidHotel.setPhoneNumber("01234567890");
        invalidHotel.setPostcode("INVALID"); // Invalid Postcode

        given()
                .contentType(ContentType.JSON)
                .body(invalidHotel)
                .when()
                .post("/hotels")
                .then()
                .statusCode(400)
                .body("error",notNullValue())
                .body("reasons.postcode", containsString("Postcode must be exactly 6 alphanumeric characters"));
    }

    @Test
    @Order(4) // Group invalid POST tests
    @DisplayName("Test POST /hotels - Null Body")
    void testCreateHotelNullBody() {
        given()
                .contentType(ContentType.JSON)
                // No body provided
                .when()
                .post("/hotels")
                .then()
                .statusCode(400); // Expect Bad Request
    }


    @Test
    @Order(5)
    @DisplayName("Test GET /hotels - Retrieve All the Created Hotel")
    void testRetrieveAllHotel(){
        Response response = when()
                .get("/hotels")
                .then()
                .statusCode(200)
                .extract()
                .response();
        Hotel[] retrievedHotels = response.body().as(Hotel[].class);
        assertEquals(2, retrievedHotels.length,"Should retrieve two hotels in the list");
        assertEquals(hotel2.getName(), retrievedHotels[0].getName(), "First hotel in sorted list should be Alpha Stay");
        assertEquals(hotel.getName(), retrievedHotels[1].getName(), "Second hotel in sorted list should be Urban Eats");
        assertEquals(hotel.getBookings().size(), retrievedHotels[1].getBookings().size(), "Bookings list should be empty");
        assertEquals(hotel2.getBookings().size(), retrievedHotels[0].getBookings().size(), "Bookings list should be empty");


        boolean found1 = false;
        boolean found2 = false;
        for (Hotel h : retrievedHotels) {
            if(h.getId().equals(createdHotelId)){
                assertEquals(hotel.getName(), h.getName());
                assertEquals(hotel.getPhoneNumber(), h.getPhoneNumber());
                assertEquals(hotel.getPostcode(), h.getPostcode());
                found1 = true;
            }
            if(h.getId().equals(createdHotel2Id)){
                assertEquals(hotel2.getName(), h.getName());
                assertEquals(hotel2.getPhoneNumber(), h.getPhoneNumber());
                assertEquals(hotel2.getPostcode(), h.getPostcode());
                found2 = true;
            }
        }
        assertTrue(found1, "The first created hotel was not found in the database");
        assertTrue(found2, "The second created hotel was not found in the database");
    }

    @Test
    @Order(6)
    @DisplayName("Test GET /hotels/{id} - Retrieve Hotel by ID")
    void testRetrieveHotelById(){
        assertNotNull(createdHotelId, "Created hotel ID should not be null");
        when()
                .get("/hotels/{id}", createdHotelId)
                .then()
                .statusCode(200)
                .body("id", equalTo(createdHotelId.intValue()))
                .body("name", equalTo(hotel.getName()))
                .body("phoneNumber", equalTo(hotel.getPhoneNumber()))
                .body("postcode", equalTo(hotel.getPostcode()))
                .body("bookings", nullValue());
    }

    @Test
    @Order(6)
    @DisplayName("Test GET /hotels/{id} - Non Existent Hotel ID")
    void testRetrieveHotelByNonExistentId(){
        Long nonExistentId = 444L;
        when()
                .get("/hotels/{id}", nonExistentId)
                .then()
                .statusCode(404);
    }


    @Test
    @Order(7)
    @DisplayName("Test GET /hotels/phonenumber/{phoneNumber} - Existing")
    void testRetrieveHotelByPhoneNumberExisting(){
        assertNotNull(createdHotelId, "Created hotel ID should not be null");
        assertNotNull(hotel, "Hotel object should not be null");
        assertNotNull(hotel.getPhoneNumber(), "Phone number should not be null");
        log.info("Attempting to retrieve hotel with phone number: {}", hotel.getPhoneNumber());
        when()
                .get("hotels/phonenumber/{phoneNumber}", hotel.getPhoneNumber())
                .then()
                .statusCode(200)
                .body("id", equalTo(createdHotelId.intValue()))
                .body("name", equalTo(hotel.getName()))
                .body("phoneNumber", equalTo(hotel.getPhoneNumber()))
                .body("postcode", equalTo(hotel.getPostcode()))
                .body("bookings", nullValue());
    }

    @Test
    @Order(7)
    @DisplayName("Test GET /hotels/phonenumber/{phoneNumber} - Non Existent")
    void testRetrieveHotelByNonExistentPhoneNumber() {
        String nonExistentPhoneNumber = "01111111111";
        when()
                .get("hotels/phonenumber/{phoneNumber}", nonExistentPhoneNumber)
                .then()
                .statusCode(404);
    }

    @Test
    @Order(7)
    @DisplayName("Test GET /hotels/phonenumber/{phoneNumber} - Invalid Format")
    void testRetrieveHotelByInvalidPhoneNumberFormat() {
        String invalidPhoneNumber = "01234234233"; // Invalid format
        when()
                .get("hotels/phonenumber/{phoneNumber}", invalidPhoneNumber)
                .then()
                .statusCode(404);

    }


    @Test
    @Order(8)
    @DisplayName("Setup Customers for Cascade Delete Tests")
    @Transactional
    void setupCustomersForCascadeTests() throws Exception {
        // Customer 1
        customer1 = new Customer();
        customer1.setFirstName("John");
        customer1.setLastName("Doe");
        customer1.setEmail("johnDoe@gmail.com");
        customer1.setPhoneNumber("01999989999");

        Customer createdCustomer1 = customerService.create(customer1);
        createdCustomer1Id = createdCustomer1.getId();
        assertNotNull(createdCustomer1Id, "Created customer 1 ID should not be null");


        // Customer 2
        customer2 = new Customer();
        customer2.setFirstName("Jane");
        customer2.setLastName("Smith");
        customer2.setEmail("jane@gmail.com");
        customer2.setPhoneNumber("01888878888");

        Customer createdCustomer2 = customerService.create(customer2);
        createdCustomer2Id = createdCustomer2.getId();
        assertNotNull(createdCustomer2Id, "Created customer 2 ID should not be null");


        // Setup future dates for bookings
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 10);
        futureDate1 = cal.getTime();
        cal.add(Calendar.DAY_OF_MONTH, 5);
        futureDate2 = cal.getTime();
        cal.add(Calendar.DAY_OF_MONTH, 8);
        futureDate3 = cal.getTime();

    }


    @Test
    @Order(9)
    @DisplayName("Setup Bookings for Cascade Delete Tests")
    @Transactional
    void setupBookingsForCascadeTests() throws Exception {

        // 2 Bookings with Customer 1, 1 Booking with Customer 2
        // All different dates
        bookingPayload1 = new BookingRequestDto();
        bookingPayload1.setCustomerId(createdCustomer1Id);
        bookingPayload1.setHotelId(createdHotelId);
        bookingPayload1.setBookingDate(futureDate1);

        bookingPayload2 = new BookingRequestDto();
        bookingPayload2.setCustomerId(createdCustomer1Id);
        bookingPayload2.setHotelId(createdHotelId);
        bookingPayload2.setBookingDate(futureDate2);

        bookingPayload3 = new BookingRequestDto();
        bookingPayload3.setCustomerId(createdCustomer2Id);
        bookingPayload3.setHotelId(createdHotelId);
        bookingPayload3.setBookingDate(futureDate3);

        // Persists the bookings
        createdBooking1Id = bookingService.createFromRequest(bookingPayload1).getId();
        createdBooking2Id = bookingService.createFromRequest(bookingPayload2).getId();
        createdBooking3Id = bookingService.createFromRequest(bookingPayload3).getId();

        assertNotNull(createdBooking1Id, "Created booking 1 ID should not be null");
        assertNotNull(createdBooking2Id, "Created booking 2 ID should not be null");
        assertNotNull(createdBooking3Id, "Created booking 3 ID should not be null");
    }

    @Test
    @Order(10)
    @DisplayName("Test DELETE /hotels/{id} - Cascade Delete Hotel with Bookings")
    void testDeleteHotelByIdWithCascade(){
        assertNotNull(createdHotelId, "Created hotel ID should not be null");

        // Verify bookings exists before deletion
        when()
                .get("/bookings/{id}", createdBooking1Id)
                .then()
                .statusCode(200);
        when()
                .get("/bookings/{id}", createdBooking2Id)
                .then()
                .statusCode(200);
        when()
                .get("/bookings/{id}", createdBooking3Id)
                .then()
                .statusCode(200);

        // Delete the hotel
        when()
                .delete("/hotels/{id}", createdHotelId)
                .then()
                .statusCode(204);

        // Verify bookings are deleted
        when()
                .get("/bookings/{id}", createdBooking1Id)
                .then()
                .statusCode(404);

        when()
                .get("/bookings/{id}", createdBooking2Id)
                .then()
                .statusCode(404);
        when()
                .get("/bookings/{id}", createdBooking3Id)
                .then()
                .statusCode(404);

    }


    @Test
    @Order(11)
    @DisplayName("Test DELETE /hotels/{id} - Delete Hotel without Bookings")
    void testDeleteHotelByIdWithoutBookings() {
        assertNotNull(createdHotel2Id, "Created hotel 2 ID should not be null");
        // Delete the hotel
        when()
                .delete("/hotels/{id}", createdHotel2Id)
                .then()
                .statusCode(204);

        // Verify hotel is deleted
        when()
                .get("/hotels/{id}", createdHotel2Id)
                .then()
                .statusCode(404);
    }


    @Test
    @Order(12)
    @DisplayName("DELETE /hotels/{id} - Non Existent Hotel")
    void testDeleteNonExistentHotel() {
        Long nonExistentId = 555L;
        when()
                .delete("/hotels/{id}", nonExistentId)
                .then()
                .statusCode(404);
    }



}