package uk.ac.newcastle.enterprisemiddleware.booking.dto;

import javax.validation.constraints.Future;
import javax.validation.constraints.NotNull;
import javax.xml.bind.annotation.XmlRootElement;
import java.io.Serializable;
import java.util.Date;

/**
 * <p>Data Transfer Object for creating new bookings.</p>
 *
 * <p>This DTO accepts customer ID and hotel ID from the client,
 * which will be converted to full entity objects in the service layer.</p>
 *
 * @author Paritosh Pundlik Pal
 */
@XmlRootElement
public class BookingRequestDto implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "Customer ID must be provided")
    private Long customerId;

    @NotNull(message = "Hotel ID must be provided")
    private Long hotelId;

    @NotNull(message = "Booking date must be specified")
    @Future(message = "Booking date must be in the future")
    private Date bookingDate;

    public BookingRequestDto() {
    }

    public BookingRequestDto(Long customerId, Long hotelId, Date bookingDate) {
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
