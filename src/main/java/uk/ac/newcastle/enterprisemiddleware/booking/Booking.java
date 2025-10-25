package uk.ac.newcastle.enterprisemiddleware.booking;

import javax.persistence.*;
import javax.validation.constraints.Future;
import javax.validation.constraints.NotNull;
import javax.xml.bind.annotation.XmlRootElement;
import java.io.Serializable;
import java.util.Date;
import java.util.Objects;

@Entity
@NamedQuery(name = Booking.FIND_BY_CUSTOMER_ID, query = "SELECT b FROM Booking b WHERE b.customerId = :customerId ORDER BY b.bookingDate ASC")
@Table(name = "booking", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"hotel_id", "booking_date"})
})
@XmlRootElement
public class Booking implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String FIND_BY_CUSTOMER_ID = "Booking.findByCustomerId";

    @Id
    @GeneratedValue(strategy = GenerationType.TABLE)
    private Long id;

    @NotNull(message = "Customer ID must be provided")
    @Column(name = "customer_id")
    private Long customerId;

    @NotNull(message = "Hotel ID must be provided")
    @Column(name = "hotel_id")
    private Long hotelId;


    @NotNull(message = "Booking date must be specified")
    @Future(message = "Booking date must be in the future")
    @Column(name = "booking_date")
    private Date bookingDate;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Booking booking = (Booking) o;
        return Objects.equals(hotelId, booking.hotelId) && Objects.equals(bookingDate, booking.bookingDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(hotelId, bookingDate);
    }

    @Override
    public String toString() {
        return "Booking{" +
                "id=" + id +
                ", customerId=" + customerId +
                ", hotelId=" + hotelId +
                ", bookingDate=" + bookingDate +
                '}';
    }
}
