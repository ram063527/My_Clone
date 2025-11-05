package uk.ac.newcastle.enterprisemiddleware.travelagent.dtos;

import javax.validation.constraints.Future;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * DTO for taxi booking requests.
 * Used to transfer data from client to server.
 */
public class TaxiBookingRequestDto  implements Serializable {

    @NotNull(message = "Booking date must be provided")
    @Future(message = "Booking date must be in the future")
    private LocalDate bookingDate;

    @NotNull(message = "Customer ID must be provided")
    private Long customerId;

    @NotNull(message = "Taxi ID must be provided")
//    private Long hotelId; // FOR LOCAL TESTING PURPOSES ONLY
    private Long taxiId; // <-- The correct field name


    public TaxiBookingRequestDto(LocalDate bookingDate, Long customerId, Long taxiId) {
        this.bookingDate = bookingDate;
        this.customerId = customerId;
        this.taxiId = taxiId;
    }

    public LocalDate getBookingDate() {
        return bookingDate;
    }

    public void setBookingDate(LocalDate bookingDate) {
        this.bookingDate = bookingDate;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public Long getTaxiId() {
        return taxiId;
    }

    public void setTaxiId(Long taxiId) {
        this.taxiId = taxiId;
    }

    @Override
    public String toString() {
        return "TaxiBookingRequestDto{" +
                "bookingDate=" + bookingDate +
                ", customerId=" + customerId +
                ", taxiId=" + taxiId +
                '}';
    }
}
