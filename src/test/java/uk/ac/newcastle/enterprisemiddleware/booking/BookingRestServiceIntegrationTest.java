package uk.ac.newcastle.enterprisemiddleware.booking;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.h2.H2DatabaseTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;
import uk.ac.newcastle.enterprisemiddleware.booking.dto.BookingRequestDto;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;
import uk.ac.newcastle.enterprisemiddleware.hotel.Hotel;
import uk.ac.newcastle.enterprisemiddleware.util.TestUtils;

import javax.inject.Inject;
import javax.persistence.EntityManager;
import javax.transaction.Transactional;
import java.util.Calendar;
import java.util.Date;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@QuarkusTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@QuarkusTestResource(H2DatabaseTestResource.class)
class BookingRestServiceIntegrationTest {

    @Inject
    EntityManager em;


    private static Customer testCustomer1;
    private static Customer testCustomer2;
    private static Hotel testHotel;


    private static Long customerId1;
    private static Long customerId2;
    private static Long hotelId;



    private static Date futureDate1;
    private static Date futureDate2;
    private static Date pastDate;

    private static BookingRequestDto validBookingRequest;
    private static Long createdBookingId;

    @Test
    @Order(0)
    @DisplayName("Setup Database State")
    @Transactional
    void setup() {

        // 1. Clean database
        em.createNativeQuery("DELETE FROM booking").executeUpdate();
        em.createNativeQuery("DELETE FROM customer").executeUpdate();
        em.createNativeQuery("DELETE FROM hotel").executeUpdate();
        em.flush();

        // 2. Create  entities via Test Utils
        testCustomer1 = TestUtils.createCustomer("booking-user1@test.com", "01111111110");
        customerId1 = testCustomer1.getId();

        testCustomer2 = TestUtils.createCustomer("booking-user2@test.com", "01111111112");
        customerId2 = testCustomer2.getId();

        testHotel = TestUtils.createHotel("Booking Test Hotel", "02222222220", "BK12NG");
        hotelId = testHotel.getId();

        assertNotNull(customerId1);
        assertNotNull(customerId2);
        assertNotNull(hotelId);

        // Create Future and Past Dates --
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.YEAR, 1);
        futureDate1 = calendar.getTime();

        calendar.add(Calendar.MONTH, 1);
        futureDate2 = calendar.getTime();

        calendar.add(Calendar.YEAR, -4);
        pastDate = calendar.getTime();

        // Create Booking Payload --
        validBookingRequest = new BookingRequestDto();
        validBookingRequest.setCustomerId(customerId1);
        validBookingRequest.setHotelId(hotelId);
        validBookingRequest.setBookingDate(futureDate1);

    }

    // --- Test Cases ---

    @Test
    @Order(1)
    @DisplayName("Test POST /bookings- Create Valid Booking")
    void testCreateValidBooking(){

        Response response = given()
                .contentType(ContentType.JSON)
                .body(validBookingRequest)
                .when()
                .post("/bookings")
                .then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("customer.id", equalTo(customerId1.intValue()))
                .body("hotel.id", equalTo(hotelId.intValue()))
                .body("bookingDate", notNullValue())
                .extract().response();

        createdBookingId = response.jsonPath().getLong("id");

    }

    @Test
    @Order(2)
    @DisplayName("Test POST /bookings- Hotel-Date Conflict")
    void testCreateBooking_HotelDateConflict() {
        // Create same booking again
        Response response = given()
                .contentType(ContentType.JSON)
                .body(validBookingRequest)
                .when()
                .post("/bookings")
                .then()
                .statusCode(409)
                .body("error", containsStringIgnoringCase("Conflict"))
                .body("reasons.bookingDate", containsString("A booking already exists for this hotel on the specified date"))
                .extract().response();
    }



    @Test
    @Order(2)
    @DisplayName("Test POST /bookings - Past Booking Date")
    void testCreateBooking_PastBookingDate() {
        BookingRequestDto pastBooking = new BookingRequestDto();
        pastBooking.setCustomerId(customerId1);
        pastBooking.setHotelId(hotelId);
        pastBooking.setBookingDate(pastDate); // Date in the past

        given()
                .contentType(ContentType.JSON)
                .body(pastBooking)
                .when()
                .post("/bookings")
                .then()
                .statusCode(400)
                .body("error", containsStringIgnoringCase("Bad Request: Booking validation failed"))
                .body("reasons.bookingDate", containsString("Booking date must be in the future"));
    }


    @Test
    @Order(2)
    @DisplayName("Test POST /bookings - Non-existent Customer")
    void testCreateBooking_NonExistentCustomer() {
        BookingRequestDto badCustomerBooking = new BookingRequestDto();
        badCustomerBooking.setCustomerId(9999L); // Non-existent ID
        badCustomerBooking.setHotelId(hotelId);
        badCustomerBooking.setBookingDate(futureDate2);

        given()
                .contentType(ContentType.JSON)
                .body(badCustomerBooking)
                .when()
                .post("/bookings")
                .then()
                .statusCode(404)
                .body("reasons.customerId", containsString("Customer with ID " + 9999L + " does not exist."));
    }

    @Test
    @Order(2)
    @DisplayName("Test POST /bookings - Non-existent Hotel")
    void testCreateBooking_NonExistentHotel() {
        Long nonExistentHotelId = 8888L;
        BookingRequestDto badHotelBooking = new BookingRequestDto();
        badHotelBooking.setCustomerId(customerId1);
        badHotelBooking.setHotelId(nonExistentHotelId); // Non-existent ID
        badHotelBooking.setBookingDate(futureDate2);

        given()
                .contentType(ContentType.JSON)
                .body(badHotelBooking)
                .when()
                .post("/bookings")
                .then()
                .statusCode(404)
                .body("error", containsString("Hotel not found"))
                .body("reasons.hotelId", containsString("Hotel with ID " + nonExistentHotelId + " does not exist."));
    }

    @Test
    @Order(2)
    @DisplayName("Test POST /bookings - Invalid DTO (Missing fields)")
    void testCreateBooking_InvalidDTO() {
        BookingRequestDto badDto = new BookingRequestDto();
        badDto.setCustomerId(null); // Missing
        badDto.setHotelId(null); // Missing
        badDto.setBookingDate(null); // Missing

        given()
                .contentType(ContentType.JSON)
                .body(badDto)
                .when()
                .post("/bookings")
                .then()
                .statusCode(400)
                .body("reasons.customerId", notNullValue())
                .body("reasons.hotelId", notNullValue())
                .body("reasons.bookingDate", notNullValue());
    }

    @Test
    @Order(3)
    @DisplayName("Test GET /bookings - Retrieve All Bookings")
    void testGetAllBookings() {
        given()
                .when()
                .get("/bookings")
                .then()
                .statusCode(200)
                .body("size()", greaterThanOrEqualTo(1));
    }

    @Test
    @Order(3)
    @DisplayName("Test GET /bookings/{id} - Existing")
    void testGetBookingById() {
        assertNotNull(createdBookingId, "Created booking ID is null");
        given()
                .when()
                .get("/bookings/{id}",createdBookingId)
                .then()
                .statusCode(200)
                .body("id", equalTo(createdBookingId.intValue()))
                .body("customer.id", equalTo(customerId1.intValue()))
                .body("hotel.id", equalTo(hotelId.intValue()))
                .body("bookingDate", notNullValue());

    }
    @Test
    @Order(3)
    @DisplayName("Test GET /bookings/{id} - Non-existent Booking ID")
    void testGetBookingById_NonExistentBooking() {
        Long nonExistentBookingId = 6666L;
        given()
                .when()
                .get("/bookings/{id}" ,nonExistentBookingId)
                .then()
                .statusCode(404)
                .body("error", equalTo("No Booking with the id " + nonExistentBookingId + " was found!"));
    }



    @Test
    @Order(3)
    @DisplayName("Test GET /bookings/customer/{customerId} - Existing")
    void testGetBookingsByCustomerId() {
         given()
                .when()
                .get("/bookings/customer/{customerId}", customerId1)
                .then()
                .statusCode(200)
                .body("size()", equalTo(1))
                .body("[0].id", equalTo(createdBookingId.intValue()))
                .body("[0].customer.id", equalTo(customerId1.intValue()))
                .body("[0].hotel.id",equalTo(hotelId.intValue()));
    }

    @Test
    @Order(3)
    @DisplayName("Test GET /bookings/customer/{customerId} - No Bookings for Customer")
    void testGetBookingsByCustomerId_NoBookings() {
        // Customer2 has no bookings
            given()
                .when()
                .get("/bookings/customer/{customerId}",customerId2).then()
                .statusCode(200)
                .body("size()", equalTo(0));

    }


    @Test
    @Order(3)
    @DisplayName("Test GET /bookings/customer/{customerId} - Non-existent Customer")
    void testGetBookingsByCustomerId_NonExistentCustomer() {
        Long nonExistentCustomerId = 7777L;
        given()
                .when()
                .get("/bookings/customer/{customerId}", nonExistentCustomerId)
                .then()
                .statusCode(404)
                .body("error", containsString("Customer not found"))
                .body("reasons.customerId", equalTo("Customer with ID " + nonExistentCustomerId + " does not exist."));
    }

    @Test
    @Order(4)
    @DisplayName("Test DELETE /bookings/{id} - Existing")
    void testDeleteBookingById() {
        assertNotNull(createdBookingId, "Booking ID should not be null");

        given()
                .when()
                .delete("/bookings/{id}", createdBookingId)
                .then()
                .statusCode(204);

        // Verify Deletion
        given()
                .when()
                .get("/bookings/{id}", createdBookingId)
                .then()
                .statusCode(404)
                .body("error", equalTo("No Booking with the id " + createdBookingId + " was found!"));
    }
    @Test
    @Order(5)
    @DisplayName("Test DELETE /bookings/{id} - Non-existent")
    void testDeleteBookingById_NonExistentBooking() {
        Long nonExistentBookingId = 5555L;
        given()
                .when()
                .delete("/bookings/{id}", nonExistentBookingId)
                .then()
                .statusCode(404)
                .body("error", equalTo("Booking with ID " + nonExistentBookingId + " does not exist"));
    }

    @Test
    @Order(6)
    @DisplayName("Test POST /bookings - Create Booking After Deletion")
    void testCreateBooking_AfterDeletion() {
        // Reuse details from the deleted booking (bookingId2)
        BookingRequestDto bookingPayload = new BookingRequestDto();
        bookingPayload.setCustomerId(customerId1);
        bookingPayload.setHotelId(hotelId);
        bookingPayload.setBookingDate(futureDate1);

      given()
                .contentType(ContentType.JSON)
                .body(bookingPayload)
                .when()
                .post("/bookings")
                .then()
                .statusCode(201);

    }

}