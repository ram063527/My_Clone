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
import uk.ac.newcastle.enterprisemiddleware.customer.CustomerRestService;

import javax.inject.Inject;
import javax.persistence.EntityManager;
import javax.transaction.Transactional;

import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.when;
import static org.hamcrest.Matchers.*;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
@TestHTTPEndpoint(HotelRestService.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@QuarkusTestResource(H2DatabaseTestResource.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class HotelRestServiceIntegrationTest {

    private static final Logger log = LoggerFactory.getLogger(HotelRestServiceIntegrationTest.class);
    private static Hotel hotel;
    private static Hotel hotel2;
    private static Long createdHotelId;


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
                .get()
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
                .post()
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
        given()
                .contentType(ContentType.JSON)
                .body(hotel2)
                .when()
                .post()
                .then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("name", equalTo(hotel2.getName()))
                .body("phoneNumber", equalTo(hotel2.getPhoneNumber()))
                .body("postcode", equalTo(hotel2.getPostcode()));

    }


    @Test
    @Order(3)
    @DisplayName("Test POST /hotels - Duplicate Phone Number")
    void testCreateInvalidHotelDuplicatePhoneNumber(){
        given()
                .contentType(ContentType.JSON)
                .body(hotel)
                .when()
                .post()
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
                .post()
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
                .post()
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
                .post()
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
                .post()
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
                .post()
                .then()
                .statusCode(400); // Expect Bad Request
    }


    @Test
    @Order(5)
    @DisplayName("Test GET /hotels - Retrieve All the Created Hotel")
    void testRetrieveAllHotel(){
        Response response = when()
                .get()
                .then()
                .statusCode(200)
                .extract()
                .response();
        Hotel[] retrievedHotels = response.body().as(Hotel[].class);
        assertEquals(2, retrievedHotels.length,"Should retrieve two hotels in the list");
        assertEquals(hotel2.getName(), retrievedHotels[0].getName(), "First hotel in sorted list should be Alpha Stay");
        assertEquals(hotel.getName(), retrievedHotels[1].getName(), "Second hotel in sorted list should be Urban Eats");

        boolean found = false;
        for (Hotel h : retrievedHotels) {
            if(h.getId().equals(createdHotelId)) {
                assertEquals(hotel.getName(), h.getName());
                assertEquals(hotel.getPhoneNumber(), h.getPhoneNumber());
                assertEquals(hotel.getPostcode(), h.getPostcode());
                found = true;
                break;
            }
        }
        assertTrue(found, "The first created hotel was not found in the database");
    }

    @Test
    @Order(6)
    @DisplayName("Test GET /hotels/{id} - Retrieve Hotel by ID")
    void testRetrieveHotelById(){
        assertNotNull(createdHotelId, "Created hotel ID should not be null");
        when()
                .get("/{id}", createdHotelId)
                .then()
                .statusCode(200)
                .body("id", equalTo(createdHotelId.intValue()))
                .body("name", equalTo(hotel.getName()))
                .body("phoneNumber", equalTo(hotel.getPhoneNumber()))
                .body("postcode", equalTo(hotel.getPostcode()));

    }

    @Test
    @Order(6)
    @DisplayName("Test GET /hotels/{id} - Non Existent Hotel ID")
    void testRetrieveHotelByNonExistentId(){
        Long nonExistentId = 444L;
        when()
                .get("/{id}", nonExistentId)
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
                .get("/phonenumber/{phoneNumber}", hotel.getPhoneNumber())
                .then()
                .statusCode(200)
                .body("id", equalTo(createdHotelId.intValue()))
                .body("name", equalTo(hotel.getName()))
                .body("phoneNumber", equalTo(hotel.getPhoneNumber()))
                .body("postcode", equalTo(hotel.getPostcode()));
    }

    @Test
    @Order(7)
    @DisplayName("Test GET /hotels/phonenumber/{phoneNumber} - Non Existent")
    void testRetrieveHotelByNonExistentPhoneNumber() {
        String nonExistentPhoneNumber = "01111111111";
        when()
                .get("/phonenumber/{phoneNumber}", nonExistentPhoneNumber)
                .then()
                .statusCode(404);
    }

    @Test
    @Order(7)
    @DisplayName("Test GET /hotels/phonenumber/{phoneNumber} - Invalid Format")
    void testRetrieveHotelByInvalidPhoneNumberFormat() {
        String invalidPhoneNumber = "01234234233"; // Invalid format
        when()
                .get("/phonenumber/{phoneNumber}", invalidPhoneNumber)
                .then()
                .statusCode(404);

    }



}