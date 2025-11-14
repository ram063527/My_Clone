package uk.ac.newcastle.enterprisemiddleware.hotel;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.h2.H2DatabaseTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;
import uk.ac.newcastle.enterprisemiddleware.booking.BookingRepository;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;
import uk.ac.newcastle.enterprisemiddleware.customer.CustomerRepository;
import uk.ac.newcastle.enterprisemiddleware.util.TestUtils;

import javax.inject.Inject;
import javax.persistence.EntityManager;
import javax.transaction.Transactional;
import java.util.Calendar;
import java.util.Date;

import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.when;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@QuarkusTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@QuarkusTestResource(H2DatabaseTestResource.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class HotelRestServiceIntegrationTest {

    @Inject
    HotelRepository hotelRepository;
    @Inject
    BookingRepository bookingRepository;
    @Inject
    CustomerRepository customerRepository;



    // Static fields to hold test data and created IDs
    private static Hotel testHotel;
    private static Hotel testHotel2;
    private static Customer cascadeTestCustomer;

    private static Long createdHotelId; // ID for testHotel
    private static Long createdHotelId2; // ID for testHotel2
    private static Long cascadeTestCustomerId;
    private static Long cascadeBookingId1;
    private static Long cascadeBookingId2;
    private static Date cascadeFutureDate;
    private static Date cascadeFutureDate2;

    @Test
    @Order(0)
    @DisplayName("Setup Database State")
    @Transactional
    void setup() {
        // 1. Clean database before all tests
        bookingRepository.deleteAll();
        customerRepository.deleteAll();
        hotelRepository.deleteAll();


        // 2. Define Test Data POJOs
        testHotel = new Hotel();
        testHotel.setName("Test Hotel");
        testHotel.setPhoneNumber("01234567890");
        testHotel.setPostcode("NE17RU");

        // For sorting test
        testHotel2 = new Hotel();
        testHotel2.setName("Another Hotel"); // "A" comes before "T"
        testHotel2.setPhoneNumber("09876543210");
        testHotel2.setPostcode("NE12AB");

        // 3. Create Entities via  TestUtils

        // Create Hotels
        Hotel createdHotelObj = TestUtils.createHotel(testHotel.getName(), testHotel.getPhoneNumber(), testHotel.getPostcode());
        createdHotelId = createdHotelObj.getId();
        testHotel.setId(createdHotelId);

        Hotel createdHotelObj2 = TestUtils.createHotel(testHotel2.getName(), testHotel2.getPhoneNumber(), testHotel2.getPostcode());
        createdHotelId2 = createdHotelObj2.getId();
        testHotel2.setId(createdHotelId2);

        // Create Customer for cascade test
        cascadeTestCustomer = TestUtils.createCustomer("cascade-hotel@test.com", "01999888777");
        cascadeTestCustomerId = cascadeTestCustomer.getId();
        assertNotNull(cascadeTestCustomerId, "Customer for cascade test was not created.");

        // 4. Create Bookings for cascade test
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 20);
        cascadeFutureDate = cal.getTime();
        cal.add(Calendar.YEAR, 1);
        cascadeFutureDate2 = cal.getTime();

        // create two bookings for the first hotel (testHotel)
        cascadeBookingId1 = TestUtils.createBooking(cascadeTestCustomerId, createdHotelId, cascadeFutureDate).getId();
        cascadeBookingId2 = TestUtils.createBooking(cascadeTestCustomerId, createdHotelId, cascadeFutureDate2).getId();

        assertNotNull(cascadeBookingId1, "Cascade booking 1 was not created.");
        assertNotNull(cascadeBookingId2, "Cascade booking 2 was not created.");
    }



    @Test
    @Order(1)
    @DisplayName("Test GET /hotels - All")
    void testRetrieveAllHotel(){
        Response response = when()
                .get("/hotels")
                .then()
                .statusCode(200)
                .extract().response();

        Hotel[] hotels = response.body().as(Hotel[].class);
        assertEquals(2, hotels.length, "Should retrieve exactly two hotels");
    }

    @Test
    @Order(1)
    @DisplayName("Test GET /hotels - Verify sorting by name (ascending)")
    void testRetrieveHotelsSortedOrder() {
        when()
                .get("/hotels")
                .then()
                .statusCode(200)
                .body("size()", is(2))
                // testHotel2 (Another Hotel) should be first
                .body("[0].name", equalTo(testHotel2.getName()))
                // testHotel (Test Hotel) should be second
                .body("[1].name", equalTo(testHotel.getName()));
    }

    @Test
    @Order(2)
    @DisplayName("Test POST /hotels - Duplicate Phone Number")
    void testCreateInvalidHotelDuplicatePhoneNumber(){
        Hotel duplicate = new Hotel();
        duplicate.setName("Duplicate Phone");
        duplicate.setPhoneNumber(testHotel.getPhoneNumber()); // Duplicate phone from testHotel
        duplicate.setPostcode("NE17BC");

        given()
                .contentType(ContentType.JSON)
                .body(duplicate)
                .when()
                .post("/hotels")
                .then()
                .statusCode(409);
    }


    @Test
    @Order(3)
    @DisplayName("Test POST /hotels - Invalid Phone Number Format")
    void testCreateInvalidHotelPhoneNumberFormat(){
        Hotel invalidHotel = new Hotel();
        invalidHotel.setName("Test Hotel 3");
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
    @Order(3)
    @DisplayName("Test POST /hotels - Invalid name (Empty)")
    void testCreateInvalidHotelEmptyName(){
        Hotel invalidHotel = new Hotel();
        invalidHotel.setName(""); // Empty Name
        invalidHotel.setPhoneNumber("01122334455");
        invalidHotel.setPostcode("NE17RU");

        given()
                .contentType(ContentType.JSON)
                .body(invalidHotel)
                .when()
                .post("/hotels") // Full path
                .then()
                .statusCode(400)
                .body("error",notNullValue())
                .body("reasons.name",notNullValue());
    }

    @Test
    @Order(3)
    @DisplayName("Test POST /hotels - Name with Numbers")
    void testCreateInvalidHotelWithNumbers(){
        Hotel invalidHotel = new Hotel();
        invalidHotel.setName("Hotel@34"); // Invalid Name
        invalidHotel.setPhoneNumber("01122334466"); // Unique phone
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
    @Order(3)
    @DisplayName("Test POST /hotels - Invalid Postcode Format")
    void testCreateInvalidHotelPostcodeFormat(){
        Hotel invalidHotel = new Hotel();
        invalidHotel.setName("Test Hotel 4");
        invalidHotel.setPhoneNumber("01122334477"); // Unique phone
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
    @Order(3)
    @DisplayName("Test POST /hotels - Null Body")
    void testCreateHotelNullBody() {
        given()
                .contentType(ContentType.JSON)
                // No body provided
                .when()
                .post("/hotels")
                .then()
                .statusCode(400);
    }

    @Test
    @Order(6)
    @DisplayName("Test GET /hotels/{id} - Existing")
    void testRetrieveHotelByIdExisting(){
        assertNotNull(createdHotelId, "Created hotel ID is null");
        when()
                .get("/hotels/{id}", createdHotelId)
                .then()
                .statusCode(200)
                .body("id", equalTo(createdHotelId.intValue()))
                .body("name", equalTo(testHotel.getName()))
                .body("phoneNumber", equalTo(testHotel.getPhoneNumber()))
                .body("postcode", equalTo(testHotel.getPostcode()))
                .body("bookings", nullValue()); // Check @JsonIgnore
    }

    @Test
    @Order(6)
    @DisplayName("Test GET /hotels/{id} - Non-Existing")
    void testRetrieveHotelByIdNonExisting(){
        when()
                .get("/hotels/{id}", 9999L)
                .then()
                .statusCode(404);
    }

    @Test
    @Order(7)
    @DisplayName("Test GET /hotels/phonenumber/{phoneNumber} - Existing")
    void testRetrieveHotelByPhoneNumberExisting(){
        assertNotNull(testHotel.getPhoneNumber(), "Test hotel phone number is null");
        when()
                .get("/hotels/phonenumber/{phoneNumber}", testHotel.getPhoneNumber())
                .then()
                .statusCode(200)
                .body("id", equalTo(createdHotelId.intValue()))
                .body("name", equalTo(testHotel.getName()));
    }

    @Test
    @Order(7)
    @DisplayName("Test GET /hotels/phonenumber/{phoneNumber} - Non-Existing")
    void testRetrieveHotelByNonExistentPhoneNumber() {
        String nonExistentPhoneNumber = "00000000000";
        when()
                .get("/hotels/phonenumber/{phoneNumber}", nonExistentPhoneNumber) // Full path
                .then()
                .statusCode(404);
    }


    // CASCADE DELETE TESTS

    @Test
    @Order(10)
    @DisplayName("Test DELETE /hotels/{id} - Hotel without bookings")
    void testDeleteHotelWithoutBookings(){
        // We use createdHotelId2, which has no bookings
        assertNotNull(createdHotelId2, "Second hotel ID is null");

        // Delete the hotel
        when()
                .delete("/hotels/{id}", createdHotelId2)
                .then()
                .statusCode(204);

        // Verify hotel is deleted
        when()
                .get("/hotels/{id}", createdHotelId2)
                .then()
                .statusCode(404);
    }

    @Test
    @Order(11)
    @DisplayName("Test DELETE /hotels/{id} - Cascade Delete Hotel with Bookings")
    void testDeleteHotelByIdWithCascade(){
        // We use createdHotelId, which has 2 bookings
        assertNotNull(createdHotelId, "Created hotel id must not be null");

        // Verify bookings exist before deletion
        given()
                .when()
                .get("/bookings/{id}", cascadeBookingId1)
                .then()
                .statusCode(200)
                .body("id", equalTo(cascadeBookingId1.intValue()));

        given()
                .when()
                .get("/bookings/{id}", cascadeBookingId2)
                .then()
                .statusCode(200)
                .body("id", equalTo(cascadeBookingId2.intValue()));

        // Delete the hotel (testHotel)
        when()
                .delete("/hotels/{id}", createdHotelId)
                .then()
                .statusCode(204);

        // Verify hotel is deleted
        when()
                .get("/hotels/{id}", createdHotelId)
                .then()
                .statusCode(404);

        // Verify bookings are also deleted
        given()
                .when()
                .get("/bookings/{id}", cascadeBookingId1)
                .then()
                .statusCode(404);

        given()
                .when()
                .get("/bookings/{id}", cascadeBookingId2)
                .then()
                .statusCode(404);
    }

    @Test
    @Order(12)
    @DisplayName("Test DELETE /hotels/{id} - Non-Existing")
    void testDeleteHotelNonExisting(){
        when()
                .delete("/hotels/{id}", 9999L)
                .then()
                .statusCode(404);
    }


}