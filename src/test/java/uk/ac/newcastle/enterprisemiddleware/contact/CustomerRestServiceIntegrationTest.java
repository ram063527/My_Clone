package uk.ac.newcastle.enterprisemiddleware.contact;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.http.TestHTTPEndpoint;
import io.quarkus.test.h2.H2DatabaseTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;
import uk.ac.newcastle.enterprisemiddleware.customer.CustomerRestService;

import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.when;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
@TestHTTPEndpoint(CustomerRestService.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@QuarkusTestResource(H2DatabaseTestResource.class)
public class CustomerRestServiceIntegrationTest {

    private static Customer testCustomer;

    private static Long createdCustomerId;

    @BeforeAll
    static void setupTestData(){
        testCustomer = new Customer();
        testCustomer.setFirstName("Paritosh");
        testCustomer.setLastName("Pal");
        testCustomer.setEmail("paritoshpal@gmail.com");
        testCustomer.setPhoneNumber("01234567892");
    }


    @Test
    @Order(1)
    @DisplayName("Test POST /customers - Create Valid Customer")
    void testCreateValidCustomer(){
        Response response = given().
                contentType(ContentType.JSON).
                body(testCustomer).
        when()
                .post().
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
    @Order(2)
    @DisplayName("Test POST /customers - Duplicate Email")
    void testCreateInvalidCustomerDuplicateEmail(){
        given()
                .contentType(ContentType.JSON)
                .body(testCustomer)
                .when()
                .post()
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
                .post()
                .then()
                .statusCode(400)
                .body("error",notNullValue())
                .body("reasons.email",containsString("The email address must be in the format of name@domain.com"));
    }


    @Test
    @Order(3)
    @DisplayName("Test POST /customers - Invalid Data (Blank Name)")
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
                .post()
                .then()
                .statusCode(400)
                .body("error", notNullValue())
                .body("reasons.firstName", notNullValue());
    }

    @Test
    @Order(3)
    @DisplayName("Test POST /customers - Invalid Data (Invalid Phone Number)")
    void testCreateInvalidCustomerBadPhone(){
        Customer customer = new Customer();
        customer.setFirstName("Paritosh");
        customer.setLastName("Pal");
        customer.setEmail("paritosh@gmail.com");
        customer.setPhoneNumber("94031913956");
        given()
        .contentType(ContentType.JSON)
                .body(customer)
                .when()
                .post()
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
                .get()
                .then()
                .statusCode(200)
                .extract().response();

        Customer [] retrievedCustomers = response.body().as(Customer[].class);

        assertTrue(retrievedCustomers.length > 0,"Should retrieve at least one customer");

        boolean found  = false;
        for (Customer customer : retrievedCustomers) {
            assertEquals(testCustomer.getFirstName(),customer.getFirstName());
            assertEquals(testCustomer.getLastName(),customer.getLastName());
            assertEquals(testCustomer.getEmail(),customer.getEmail());
            assertEquals(testCustomer.getPhoneNumber(),customer.getPhoneNumber());
            found = true;
            break;
        }
        assertTrue(found,"The created customer was not found in the database" );

    }


    @Test
    @Order(5)
    @DisplayName("Test GET /customer/{id} - Existing")
    void testRetrieveCustomerByIdExisting(){
        assertNotNull(createdCustomerId,"Created customer id must not be null");

        when()
                .get("/{id}",createdCustomerId)
                .then()
                .statusCode(200)
                .body("id", equalTo(createdCustomerId.intValue()))
                .body("firstName", equalTo(testCustomer.getFirstName()))
                .body("lastName", equalTo(testCustomer.getLastName()))
                .body("email", equalTo(testCustomer.getEmail()))
                .body("phoneNumber", equalTo(testCustomer.getPhoneNumber()));

    }

    @Test
    @Order(5)
    @DisplayName("Test GET /customer/{id} - Non existing")
    void testRetrieveCustomerByIdNotFound(){
        long randomNonExistingId = 9833L;
        when()
        .get("/{id}",randomNonExistingId)
                .then()
                .statusCode(404);

    }

    @Test
    @Order(6)
    @DisplayName("TEST GET /customer/email/{email} - Existing")
    void testRetrieveCustomerByEmailExisting(){
        when()
                .get("/email/{email}",testCustomer.getEmail())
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
                .get("/email/{email}",nonExistingEmail)
                .then()
                .statusCode(404);
    }








}
