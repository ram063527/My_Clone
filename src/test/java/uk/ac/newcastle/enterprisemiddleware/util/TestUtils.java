package uk.ac.newcastle.enterprisemiddleware.util;

import io.restassured.http.ContentType;
import uk.ac.newcastle.enterprisemiddleware.booking.Booking;
import uk.ac.newcastle.enterprisemiddleware.booking.dto.BookingRequestDto;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;
import uk.ac.newcastle.enterprisemiddleware.hotel.Hotel;


import java.util.Date;

import static io.restassured.RestAssured.given;

/**
 * Utility class for test cases.
 * Provides static helper methods to create valid entities (Customer, Hotel, Booking)
 * by calling their respective endpoints.
 */
public class TestUtils {

    public static Customer createCustomer(String email, String phoneNumber) {
        Customer customer = new Customer();
        customer.setEmail(email);
        customer.setPhoneNumber(phoneNumber);
        customer.setFirstName("Test");
        customer.setLastName("User");

        return
                given()
                .contentType(ContentType.JSON)
                .body(customer)
                .when()
                .post("/customers")
                .then()
                .statusCode(201)
                .extract()
                .as(Customer.class);


    }


    public static Hotel createHotel(String name, String phoneNumber,String postcode ){
        Hotel hotel = new Hotel();
        hotel.setName(name);
        hotel.setPhoneNumber(phoneNumber);
        hotel.setPostcode(postcode);

        return
                given()
                        .contentType(ContentType.JSON)
                        .body(hotel)
                        .when()
                        .post("/hotels")
                        .then()
                        .statusCode(201)
                        .extract()
                        .as(Hotel.class);
    }

    public static Booking createBooking(Long customerId, Long hotelId, Date date){
        BookingRequestDto bookingRequestDto = new BookingRequestDto();
        bookingRequestDto.setCustomerId(customerId);
        bookingRequestDto.setHotelId(hotelId);
        bookingRequestDto.setBookingDate(date);

        return
                given()
                        .contentType(ContentType.JSON)
                        .body(bookingRequestDto)
                        .when()
                        .post("/bookings")
                        .then()
                        .statusCode(201)
                        .extract()
                        .as(Booking.class);
    }
}
