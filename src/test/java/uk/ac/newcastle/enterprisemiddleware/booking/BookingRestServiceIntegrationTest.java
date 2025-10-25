package uk.ac.newcastle.enterprisemiddleware.booking;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.http.TestHTTPEndpoint;
import io.quarkus.test.h2.H2DatabaseTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.*;
import uk.ac.newcastle.enterprisemiddleware.contact.ContactRestService;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;
import uk.ac.newcastle.enterprisemiddleware.hotel.Hotel;

import io.restassured.response.Response;
import java.util.Calendar;
import java.util.Date;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
@TestHTTPEndpoint(BookingRestService.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@QuarkusTestResource(H2DatabaseTestResource.class)
class BookingRestServiceIntegrationTest {

    private static Booking booking;
    private static Hotel testHotel1;
    private static Hotel testHotel2;
    private static Customer testCustomer1;
    private static Customer testCustomer2;

    private static Long createdCustomer1Id;
    private static Long createdCustomer2Id;
    private static Long createdHotel1Id;
    private static Long createdHotel2Id;
    private static Long createdBookingId;
    private static Date futureDate1;
    private static Date futureDate2;
    private static Date pastDate;

    @BeforeAll
    static void setup() {
        // Create test customers
        testCustomer1 = new Customer();
        testCustomer1.setFirstName("Paritosh");
        testCustomer1.setLastName("Pal");
        testCustomer1.setEmail("paritoshpal@gmail.com");
        testCustomer1.setPhoneNumber("01234567890");

        testCustomer2 = new Customer();
        testCustomer2.setFirstName("Samruddhi");
        testCustomer2.setLastName("Pal");
        testCustomer2.setEmail("samruddhipal@gmail.com");
        testCustomer2.setPhoneNumber("09876543210");

        // Create test hotels

        testHotel1 = new Hotel();
        testHotel1.setName("Urban Eats");
        testHotel1.setPhoneNumber("01111111111");
        testHotel1.setPostcode("NE17RU");

        testHotel2 = new Hotel();
        testHotel2.setName("Shawarma King");
        testHotel2.setPhoneNumber("02222222222");
        testHotel2.setPostcode("NE45PD");

        // Create future and past date
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.YEAR, 1);
        futureDate1 = calendar.getTime();

        calendar.add(Calendar.YEAR, 2);
        futureDate2 = calendar.getTime();

        calendar.add(Calendar.YEAR, -3);
        pastDate = calendar.getTime();

        // test booking with valid date
        booking = new Booking();

        // Customer and Hotel IDs will be set after their creation
        Response customerResponse1 = given().
                contentType("application/json").
                body(testCustomer1).
        when().
                post("/customers").
        then().
                statusCode(201).
                extract().response();
        createdCustomer1Id = customerResponse1.jsonPath().getLong("id");

        Response customerResponse2 = given().
                contentType("application/json").
                body(testCustomer2).
        when().
                post("/customers").
        then().
                statusCode(201).
                extract().response();
        createdCustomer2Id = customerResponse2.jsonPath().getLong("id");

        Response hotelResponse1 = given().
                contentType("application/json").
                body(testHotel1).
        when().
                post("/hotels").
        then().
                statusCode(201).
                extract().response();
        createdHotel1Id = hotelResponse1.jsonPath().getLong("id");

        Response hotelResponse2 = given().
                contentType("application/json").
                body(testHotel2).
        when().
                post("/hotels").
        then().
                statusCode(201).
                extract().response();
        createdHotel2Id = hotelResponse2.jsonPath().getLong("id");


    }


    @Test
    @Order(0)
    @DisplayName("Test GET /bookings/customer/{customerId} - Empty Database")
    public void testRetrieveBookingForCustomer_Empty(){
        Response response = given().
                when().
                get("/customer/" + createdCustomer1Id).
                then().
                statusCode(200).
                extract().response();
        Booking[] bookings = response.getBody().as(Booking[].class);
        assertEquals(0, bookings.length, "Expected no bookings for the customer");
    }

    @Test
    @Order(1)
    @DisplayName("TEST GET /bookings/{id} - Not Found")
    public void testRetrieveBookingById_NotFound(){
        Long nonExistentBookingId = 9999L;
        given().
                when().
                get("/" + nonExistentBookingId).
        then().
                statusCode(404).
                body("message", equalTo("No Booking with the id " + nonExistentBookingId + " was found!"));
    }


    @Test
    @Order(2)
    @DisplayName("Test POST /bookings - Create Booking")
    public void testCreateValidBooking(){
        booking.setCustomerId(createdCustomer1Id);
        booking.setHotelId(createdHotel1Id);
        booking.setBookingDate(futureDate1);

        Response response = given().
                contentType(ContentType.JSON).
                body(booking).
        when().
                post().
        then().
                statusCode(201)
                .body("id", notNullValue())
                .body("customerId",equalTo(createdCustomer1Id))
                .body("hotelId",equalTo(createdHotel1Id))
                .body("bookingDate",equalTo(futureDate1)).
        extract().response();
        createdBookingId = response.jsonPath().getLong("id");
    }

    @Test
    @Order(3)
    @DisplayName("Test POST /bookings - Duplicate Booking")
    void testCreateBooking_Duplicate(){
        given()
                .contentType(ContentType.JSON)
                .body(booking).
        when()
                .post().
        then()
                .statusCode(409)
                .body("reasons.booking", equalTo("A booking for the given customer, hotel and date already exists"));
    }

    @Test
    @Order(4)
    @DisplayName("Test POST /bookings - Same Hotel Same Date Different Customer")
    void testCreateBooking_SameHotelSameDateDifferentCustomer(){
        booking.setCustomerId(createdCustomer2Id);
        booking.setHotelId(createdHotel1Id);
        booking.setBookingDate(futureDate1);

        given()
                .contentType(ContentType.JSON)
                .body(booking).
        when()
                .post().
        then()
                .statusCode(409)
                .body("reasons.booking", equalTo("A booking already exists for this hotel on the specified date"));
    }

    /*
        1. booking with valid customer valid hotel valid date
        2. booking with invalid customer valid hotel valid date
        3. booking with valid customer invalid hotel valid date
        4. booking with valid customer valid hotel past date
        5. booking with valid customer valid hotel missing date

        6. booking with valid customer valid hotel valid date (duplicate booking)
        7. booking with different customer same hotel same date -> should fail
        8. booking with different customer same hotel different date -> should pass
        9. booking with same customer different hotel same date -> should pass
        10.booking with same customer different hotel different date -> should pass

        11. retrieve booking by id - existing id
        12. retrieve booking by id - non existing id
        13. retrieve bookings by customer id - existing customer with bookings
        14. retrieve bookings by customer id - existing customer without bookings
        15. retrieve bookings by customer id - non existing customer
        16. delete booking by id - existing id
        17. delete booking by id - non existing id
        18. retrieve bookings by customer id - after deletion
        19. rebooking a deleted booking
        





     */






}