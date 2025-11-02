package uk.ac.newcastle.enterprisemiddleware.travelagent.dtos;

import javax.validation.constraints.Future;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.Date;

public class FlightBookingRequestDto implements Serializable {
    @NotNull(message = "Customer ID must be provided")
    private Long customerId;

    @NotNull(message = "Taxi ID must be provided")
//    private Long flightId;
    private Long hotelId; // FOR LOCAL TESTING PURPOSES ONLY

    @NotNull(message = "Booking date must be provided")
    @Future(message = "Booking date must be in the future")
    private Date bookingDate;

    /* CORRECT CONSTRUCTOR
    public FlightBookingRequestDto(Long customerId, Long flightId, Date bookingDate) {

        this.customerId = customerId;
        this.flightId = flightId;
        this.bookingDate = bookingDate;
    }


     */

    /* FOR LOCAL TESTING PURPOSES ONLY */

    public FlightBookingRequestDto(Long customerId, Long hotelId, Date bookingDate) {
        this.customerId = customerId;
        this.hotelId = hotelId;
        this.bookingDate = bookingDate;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    /* FOR THE CORRECT IMPLEMENTATION */
    /*
    public Long getFlightId() {
        return flightId;
    }

    public void setFlightId(Long flightId) {
        this.flightId = flightId;
    }

     */
    /* UNCOMMENT FOR THE CORRECT IMPLEMENTATION ABOVE AND REMOVE BELOW  */

    /* FOR LOCAL TESTING PURPOSES ONLY */

    public Long getHotelId() {
        return hotelId;
    }
    public void setHotelId(Long hotelId) {
        this.hotelId = hotelId;
    }
    /* END LOCAL TESTING PURPOSES ONLY */

    public Date getBookingDate() {
        return bookingDate;
    }

    public void setBookingDate(Date bookingDate) {
        this.bookingDate = bookingDate;
    }

    @Override
    public String toString() {
        return "FlightBookingRequestDto{" +
                "customerId=" + customerId +
                ", hotelId=" + hotelId +
                ", bookingDate=" + bookingDate +
                '}';
    }
}
