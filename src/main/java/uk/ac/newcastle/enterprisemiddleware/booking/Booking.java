package uk.ac.newcastle.enterprisemiddleware.booking;

import uk.ac.newcastle.enterprisemiddleware.customer.Customer;
import uk.ac.newcastle.enterprisemiddleware.hotel.Hotel;

import javax.persistence.*;
import javax.validation.constraints.Future;
import javax.validation.constraints.NotNull;
import javax.xml.bind.annotation.XmlRootElement;
import java.io.Serializable;
import java.util.Date;
import java.util.Objects;

/**
 * <p>Entity class representing a Booking.<p/>
 *
 * <p>Bookings are created by Customers for Hotels on a specific date.<p/>
 *
 * <p>Bookings are uniquely identified by the combination of hotel and booking date.<p/>
 *
 */
@Entity
@NamedQuery(name = Booking.FIND_BY_CUSTOMER_ID, query = "SELECT b FROM Booking b WHERE b.customer.id = :customerId ORDER BY b.bookingDate ASC")
@Table(name = "booking", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"hotel_id", "booking_date"})
})
@XmlRootElement
public class Booking implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String FIND_BY_CUSTOMER_ID = "Booking.findByCustomerId";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
/*
   PART 1 :
    @NotNull(message = "Customer ID must be provided")
    @Column(name = "customer_id")
    private Long customerId;

    @NotNull(message = "Hotel ID must be provided")
    @Column(name = "hotel_id")
    private Long hotelId;

*/
    // Booking is the owning side of the relationship
    // As it contains the foreign keys for both Customer and Hotel
    @NotNull(message = "Customer must be provided")
    @ManyToOne(fetch = FetchType.LAZY) // Many bookings can be associated with one customer
    @JoinColumn(name = "customer_id") // specifes the foreign key column
    private Customer customer;


    @NotNull(message = "Hotel must be provided")
    @ManyToOne(fetch = FetchType.LAZY) // Many bookings can be associated with one hotel
    @JoinColumn(name = "hotel_id") // specifies the foreign key column
    private Hotel hotel;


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

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Hotel getHotel() {
        return hotel;
    }

    public void setHotel(Hotel hotel) {
        this.hotel = hotel;
    }

    /*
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

    */
    public Date getBookingDate() {
        return bookingDate;
    }

    public void setBookingDate(Date bookingDate) {
        this.bookingDate = bookingDate;
    }
/*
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
*/
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Booking booking = (Booking) o;
        // Compare based on hotel and date, potentially customer too if needed
        return Objects.equals(hotel, booking.hotel) &&
                Objects.equals(bookingDate, booking.bookingDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(hotel, bookingDate);
    }
    @Override
    public String toString() {
        // Avoid printing full related objects to prevent potential recursion if they print bookings
        return "Booking{" +
                "id=" + id +
                ", customerId=" + (customer != null ? customer.getId() : "null") +
                ", hotelId=" + (hotel != null ? hotel.getId() : "null") +
                ", bookingDate=" + bookingDate +
                '}';
    }

}
