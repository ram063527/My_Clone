package uk.ac.newcastle.enterprisemiddleware.customer;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.http.TestHTTPEndpoint;
import io.quarkus.test.h2.H2DatabaseTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;
import uk.ac.newcastle.enterprisemiddleware.booking.BookingService;
import uk.ac.newcastle.enterprisemiddleware.booking.dto.BookingRequestDto;
import uk.ac.newcastle.enterprisemiddleware.hotel.Hotel;
import uk.ac.newcastle.enterprisemiddleware.hotel.HotelService;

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
//@TestHTTPEndpoint(CustomerRestService.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@QuarkusTestResource(H2DatabaseTestResource.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class CustomerRestServiceIntegrationTest {


    @Inject
    EntityManager em;

    @Inject
    HotelService hotelService;

    @Inject
    BookingService bookingService;

    @BeforeAll
    @Transactional
    void cleanDatabase() {
        em.createNativeQuery("DELETE FROM booking").executeUpdate();
        em.createNativeQuery("DELETE FROM customer").executeUpdate();
        em.createNativeQuery("DELETE FROM hotel").executeUpdate();
        em.flush();
    }

    private static Customer testCustomer;
    private static Customer testCustomer2;
    private static Long createdCustomerId;

    private static Hotel cascadeTestHotel;
    private static Long cascadeTestHotelId;
    private static BookingRequestDto cascadeBookingPayload1;
    private static BookingRequestDto cascadeBookingPayload2;
    private static Long cascadeBookingId1;
    private static Long cascadeBookingId2;
    private static Date cascadeFutureDate;
    private static Date cascadeFutureDate2;


    @BeforeAll
    static void setupTestData(){

        testCustomer = new Customer();
        testCustomer.setFirstName("Paritosh");
        testCustomer.setLastName("Pal");
        testCustomer.setEmail("paritoshpal@gmail.com");
        testCustomer.setPhoneNumber("01234567892");

        // Expected to occur first in the sorted list
        testCustomer2 = new Customer();
        testCustomer2.setFirstName("Aditya");
        testCustomer2.setLastName("Bakshi");
        testCustomer2.setEmail("adityaBakshi@gmail.com");
        testCustomer2.setPhoneNumber("07557445683");


    }

    @Test
    @Order(0)
    @DisplayName("Test GET /customers - Empty Database")
    void testRetrieveCustomersEmptyDatabase(){
        Response response  = when()
                .get("/customers")
                .then()
                .statusCode(200)
                .extract().response();

        Customer [] retrievedCustomers = response.body().as(Customer[].class);

        assertEquals(0, retrievedCustomers.length, "Should retrieve an empty list.");
    }


    @Test
    @Order(1)
    @DisplayName("Test POST /customers - Create Valid Customer")
    void testCreateValidCustomer(){
        Response response = given().
                contentType(ContentType.JSON).
                body(testCustomer).
                when()
                .post("/customers").
                then()
                .statusCode(201)
                .body("id",notNullValue())
                .body("firstName",equalTo(testCustomer.getFirstName()))
                .body("lastName",equalTo(testCustomer.getLastName()))
                .body("email",equalTo(testCustomer.getEmail()))
                .body("phoneNumber",equalTo(testCustomer.getPhoneNumber()))
                .extract().response();

        createdCustomerId = response.jsonPath().getLong("id");

    }

    @Test
    @Order(2) // Run after creating testCustomer, before duplicate email check
    @DisplayName("Test POST /customers - Create Second Valid Customer for Sorting Test")
    void testCreateSecondValidCustomer(){
       given().
                contentType(ContentType.JSON).
                body(testCustomer2).
                when()
                .post("/customers").
                then()
                .statusCode(201)
                .body("id",notNullValue())
                .body("firstName",equalTo(testCustomer2.getFirstName()))
                .body("lastName",equalTo(testCustomer2.getLastName()))
                .body("email",equalTo(testCustomer2.getEmail()))
                .body("phoneNumber",equalTo(testCustomer2.getPhoneNumber()));
    }


    @Test
    @Order(3)
    @DisplayName("Test POST /customers - Duplicate Email")
    void testCreateInvalidCustomerDuplicateEmail(){
        given()
                .contentType(ContentType.JSON)
                .body(testCustomer)
                .when()
                .post("/customers")
                .then()
                .statusCode(409);
    }

    @Test
    @Order(3)
    @DisplayName("Test POST /customers - Invalid Email")
    void testCreateInvalidCustomerBadEmail(){
        Customer customer = new Customer();
        customer.setFirstName("Paritosh");
        customer.setLastName("Pal");
        customer.setEmail("paritoshgmail.com");
        customer.setPhoneNumber("01234567892");
        given()
                .contentType(ContentType.JSON)
                .body(customer)
                .when()
                .post("/customers")
                .then()
                .statusCode(400)
                .body("error",notNullValue())
                .body("reasons.email",containsString("The email address must be in the format of name@domain.com"));
    }


    @Test
    @Order(3)
    @DisplayName("Test POST /customers - Blank Name")
    void testCreateInvalidCustomerBlankName(){
        Customer customer = new Customer();
        customer.setFirstName("");
        customer.setLastName("Pal");
        customer.setEmail("paritosh@gmail.com");
        customer.setPhoneNumber("01234567892");
        given()
                .contentType(ContentType.JSON)
                .body(customer)
                .when()
                .post("/customers")
                .then()
                .statusCode(400)
                .body("error", notNullValue())
                .body("reasons.firstName", notNullValue());
    }

    @Test
    @Order(3)
    @DisplayName("Test POST /customers - Invalid Name)")
    void testCreateInvalidCustomerInvalidName(){
        Customer customer = new Customer();
        customer.setFirstName("Paritosh123");
        customer.setLastName("Pal");
        customer.setEmail("paritosh@gmail.com");
        customer.setPhoneNumber("01234567892");
        given()
                .contentType(ContentType.JSON)
                .body(customer)
                .when()
                .post("/customers")
                .then()
                .statusCode(400)
                .body("error", notNullValue())
                .body("reasons.firstName", notNullValue());
    }

    @Test
    @Order(3)
    @DisplayName("Test POST /customers - Name too long)")
    void testCreateInvalidCustomerNameTooLong(){
        Customer customer = new Customer();
        customer.setFirstName("A".repeat(26));
        customer.setLastName("Pal");
        customer.setEmail("paritosh@gmail.com");
        customer.setPhoneNumber("01234567892");
        given()
                .contentType(ContentType.JSON)
                .body(customer)
                .when()
                .post("/customers")
                .then()
                .statusCode(400)
                .body("error", notNullValue())
                .body("reasons.firstName", notNullValue());
    }


    @Test
    @Order(3)
    @DisplayName("Test POST /customers - Long Phone Number")
    void testCreateInvalidCustomerLongPhone(){
        Customer customer = new Customer();
        customer.setFirstName("Paritosh");
        customer.setLastName("Pal");
        customer.setEmail("paritosh@gmail.com");
        customer.setPhoneNumber("94031913956");
        given()
                .contentType(ContentType.JSON)
                .body(customer)
                .when()
                .post("/customers")
                .then()
                .statusCode(400)
                .body("error",notNullValue())
                .body("reasons.phoneNumber",containsString("Phone number must start with 0 and be exactly 11 digits"));
    }

    @Test
    @Order(3)
    @DisplayName("Test POST /customers -  Short Phone Number)")
    void testCreateInvalidCustomerShortPhone(){
        Customer customer = new Customer();
        customer.setFirstName("Paritosh");
        customer.setLastName("Pal");
        customer.setEmail("paritosh@gmail.com");
        customer.setPhoneNumber("1234");
        given()
                .contentType(ContentType.JSON)
                .body(customer)
                .when()
                .post("/customers")
                .then()
                .statusCode(400)
                .body("error",notNullValue())
                .body("reasons.phoneNumber",containsString("Phone number must start with 0 and be exactly 11 digits"));
    }



    @Test
    @Order(4)
    @DisplayName("Test GET /customers - All")
    void testRetrieveAllCustomers(){
        Response response  = when()
                .get("/customers")
                .then()
                .statusCode(200)
                .extract().response();

        Customer [] retrievedCustomers = response.body().as(Customer[].class);

        assertTrue(retrievedCustomers.length >=2,"Should retrieve at least two customer");

        boolean found  = false;
        for (Customer customer : retrievedCustomers) {
            if (customer.getId().equals(createdCustomerId)) { // Use the ID saved earlier
                assertEquals(testCustomer.getFirstName(),customer.getFirstName());
                assertEquals(testCustomer.getLastName(),customer.getLastName());
                assertEquals(testCustomer.getEmail(),customer.getEmail());
                assertEquals(testCustomer.getPhoneNumber(),customer.getPhoneNumber());
                assertEquals(0,customer.getBookings().size()); // Initially no bookings
                // Now why the above test works -> Since we are using @JsonIgnore,the booking fields must be null (NOT SERIALIZED)
                // Still it passed
                // Becaues we are searizing to Customer[] array, so the bookings field is initialized to empty list by default.
                found = true;
                break;
            }
        }
        assertTrue(found,"The first created customer was not found in the database" );

    }

    @Test
    @Order(4)
    @DisplayName("Test GET /customers - Verify sorting by lastName then firstName (ascending) ")
    void testRetrieveCustomersSortedOrder(){
        Response response = when()
                .get("/customers")
                .then()
                .statusCode(200)
                .extract().response();

        Customer [] retrievedCustomers = response.body().as(Customer[].class);

        assertEquals(2, retrievedCustomers.length, "Should retrieve exactly two customers for sorting check.");

        // Check first customer (Bakshi)
        assertEquals(testCustomer2.getLastName(), retrievedCustomers[0].getLastName(), "First customer's last name mismatch");
        assertEquals(testCustomer2.getFirstName(), retrievedCustomers[0].getFirstName(), "First customer's first name mismatch");
        assertEquals(testCustomer2.getEmail(), retrievedCustomers[0].getEmail(), "First customer's email mismatch");

        // Check second customer (Pal)
        assertEquals(testCustomer.getLastName(), retrievedCustomers[1].getLastName(), "Second customer's last name mismatch");
        assertEquals(testCustomer.getFirstName(), retrievedCustomers[1].getFirstName(), "Second customer's first name mismatch");
        assertEquals(testCustomer.getEmail(), retrievedCustomers[1].getEmail(), "Second customer's email mismatch");
    }


    @Test
    @Order(5)
    @DisplayName("Test GET /customer/{id} - Existing")
    void testRetrieveCustomerByIdExisting(){
        assertNotNull(createdCustomerId,"Created customer id must not be null");

        when()
                .get("/customers/{id}",createdCustomerId)
                .then()
                .statusCode(200)
                .body("id", equalTo(createdCustomerId.intValue()))
                .body("firstName", equalTo(testCustomer.getFirstName()))
                .body("lastName", equalTo(testCustomer.getLastName()))
                .body("email", equalTo(testCustomer.getEmail()))
                .body("phoneNumber", equalTo(testCustomer.getPhoneNumber()))
                .body("bookings",nullValue()); // Booking should not be serialized @JsonbIgnore

    }

    @Test
    @Order(5)
    @DisplayName("Test GET /customer/{id} - Non existing")
    void testRetrieveCustomerByIdNotFound(){
        long randomNonExistingId = 9833L;
        when()
                .get("/customers/{id}",randomNonExistingId)
                .then()
                .statusCode(404);

    }

    @Test
    @Order(6)
    @DisplayName("TEST GET /customer/email/{email} - Existing")
    void testRetrieveCustomerByEmailExisting(){
        when()
                .get("/customers/email/{email}",testCustomer.getEmail())
                .then()
                .statusCode(200)
                .body("firstName", equalTo(testCustomer.getFirstName()))
                .body("lastName", equalTo(testCustomer.getLastName()))
                .body("email", equalTo(testCustomer.getEmail()))
                .body("phoneNumber", equalTo(testCustomer.getPhoneNumber()));

    }

    @Test
    @Order(6)
    @DisplayName("TEST GET /customer/email/{email} - Non Existing")
    void testRetrieveCustomerByEmailNonExisting(){
        String nonExistingEmail = "abcd@gmail.com";
        when()
                .get("/customers/email/{email}",nonExistingEmail)
                .then()
                .statusCode(404);
    }

    // Setup for cascade delete tests

    // 1. Setup Hotel

    @Test
    @Order(7)
    @DisplayName("Setup Hotel for Cascade Delete Tests")
    @Transactional
    void setupHotelForCascadeTests() throws Exception {
        cascadeTestHotel = new Hotel();
        cascadeTestHotel.setName("Cascade Test Hotel");
        cascadeTestHotel.setPhoneNumber("01999999999");
        cascadeTestHotel.setPostcode("NE17RU");

        // Persist the hotel
        Hotel createdHotel = hotelService.create(cascadeTestHotel);
        cascadeTestHotelId = createdHotel.getId();
        assertNotNull(cascadeTestHotelId, "Cascade test hotel ID should not be null after creation.");

        // Setup future dates for bookings
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 10);
        cascadeFutureDate = cal.getTime();
        cal.add(Calendar.YEAR, 5);
        cascadeFutureDate2 = cal.getTime();
    }

    // 2. Setup Bookings
    @Test
    @Order(8)
    @DisplayName("Setup Bookings for Cascade Delete Tests")
    @Transactional
    void setupBookingsForCascadeTests() throws Exception {
        cascadeBookingPayload1 = new BookingRequestDto();
        cascadeBookingPayload1.setCustomerId(createdCustomerId);
        cascadeBookingPayload1.setHotelId(cascadeTestHotelId);
        cascadeBookingPayload1.setBookingDate(cascadeFutureDate);

        cascadeBookingPayload2 = new BookingRequestDto();
        cascadeBookingPayload2.setCustomerId(createdCustomerId);
        cascadeBookingPayload2.setHotelId(cascadeTestHotelId);
        cascadeBookingPayload2.setBookingDate(cascadeFutureDate2);

        // Persists the bookings
        cascadeBookingId1 = bookingService.createFromRequest(cascadeBookingPayload1).getId();
        cascadeBookingId2 = bookingService.createFromRequest(cascadeBookingPayload2).getId();

        assertNotNull(cascadeBookingId1, "Cascade booking ID 1 should not be null after creation.");
        assertNotNull(cascadeBookingId2, "Cascade booking ID 2 should not be null after creation.");

    }

    @Test
    @Order(9)
    @DisplayName("Test DELETE /customer/{id} - Cascade Delete Customer with Bookings")
    void testDeleteCustomerByIdWithCascade(){
        assertNotNull(createdCustomerId,"Created customer id must not be null");

        // Verify bookings exist before deletion
        when()
                .get("/bookings/{id}",cascadeBookingId1)
                .then()
                .statusCode(200)
                .body("id", equalTo(cascadeBookingId1.intValue()))
                .body("customer.id", equalTo(createdCustomerId.intValue()))
                .body("hotel.id", equalTo(cascadeTestHotelId.intValue()));
        when()
                .get("/bookings/{id}",cascadeBookingId2)
                .then()
                .statusCode(200)
                .body("id", equalTo(cascadeBookingId2.intValue()))
                .body("customer.id", equalTo(createdCustomerId.intValue()))
                .body("hotel.id", equalTo(cascadeTestHotelId.intValue()));

        // Delete the customer
        when()
                .delete("/customers/{id}",createdCustomerId)
                .then()
                .statusCode(204);

        // Verify customer is deleted
        when()
                .get("/customers/{id}",createdCustomerId)
                .then()
                .statusCode(404);

        // Verify bookings are also deleted
        when()
                .get("/bookings/{id}",cascadeBookingId1)
                .then()
                .statusCode(404);
        when()
                .get("/bookings/{id}",cascadeBookingId2)
                .then()
                .statusCode(404);
    }


    @Test
    @Order(10)
    @DisplayName("DELETE /customer/{id} - Customer without bookings")
    void testDeleteCustomerWithoutBookings(){
        // Create a new customer without bookings
        Customer customer = new Customer();
        customer.setFirstName("Delete");
        customer.setLastName("Me");
        customer.setEmail("deleteme@gmail.com");
        customer.setPhoneNumber("01111111111");

        Response response = given().
                contentType(ContentType.JSON).
                body(customer).
                when()
                .post("/customers").
                then()
                .statusCode(201)
                .extract().response();
        Long customerIdToDelete = response.jsonPath().getLong("id");
        // Delete the customer
        when()
                .delete("/customers/{id}",customerIdToDelete)
                .then()
                .statusCode(204);

        // Verify customer is deleted
        when()
                .get("/customers/{id}",customerIdToDelete)
                .then()
                .statusCode(404);
    }

    @Test
    @Order(11)
    @DisplayName("DELETE /customer/{id} - Non existing customer")
    void testDeleteCustomerNonExisting(){
        Long nonExistingCustomerId = 99999L;
        when()
                .delete("/customers/{id}",nonExistingCustomerId)
                .then()
                .statusCode(404);

    }






}
