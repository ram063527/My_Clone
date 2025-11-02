package uk.ac.newcastle.enterprisemiddleware.travelagent.dtos;

import javax.validation.constraints.Future;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.Date;

public class TaxiBookingRequestDto  implements Serializable {

    @NotNull(message = "Customer ID must be provided")
    private Long customerId;

    @NotNull(message = "Taxi ID must be provided")
    private Long hotelId; // FOR LOCAL TESTING PURPOSES ONLY
//    private Long taxiId; // <-- The correct field name

    @NotNull(message = "Booking date must be provided")
    @Future(message = "Booking date must be in the future")
    private Date bookingDate;

    /*
    public TaxiBookingRequestDto(Long customerId, Long taxiId, Date bookingDate) {
        this.customerId = customerId;
        this.taxiId = taxiId;
        this.bookingDate = bookingDate;
    }

     */


    /* FOR LOCAL TESTING PURPOSES ONLY */
    public TaxiBookingRequestDto(Long customerId, Long hotelId, Date bookingDate) {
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
//    public Long getTaxiId() {
//        return taxiId;
//    }
//
//    public void setTaxiId(Long taxiId) {
//        this.taxiId = taxiId;
//    }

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
        return "TaxiBookingRequestDto{" +
                "customerId=" + customerId +
                ", hotelId=" + hotelId +
                ", bookingDate=" + bookingDate +
                '}';
    }
}
