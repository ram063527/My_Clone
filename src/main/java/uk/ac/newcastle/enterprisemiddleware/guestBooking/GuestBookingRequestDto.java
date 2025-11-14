package uk.ac.newcastle.enterprisemiddleware.guestBooking;

import javax.validation.constraints.Future;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.Date;

public class GuestBookingRequestDto  implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotNull(message = "Hotel ID must be provided")
    private Long hotelId;

    @NotNull(message = "Booking date must be specified")
    @Future(message = "Booking date must be in the future")
    private Date bookingDate;

    public Long getHotelId() {
        return hotelId;
    }

    public void setHotelId(Long hotelId) {
        this.hotelId = hotelId;
    }

    public Date getBookingDate() {
        return bookingDate;
    }

    public void setBookingDate(Date bookingDate) {
        this.bookingDate = bookingDate;
    }
}
