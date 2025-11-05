package uk.ac.newcastle.enterprisemiddleware.travelagent;

import uk.ac.newcastle.enterprisemiddleware.booking.Booking;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;
import uk.ac.newcastle.enterprisemiddleware.hotel.Hotel;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import javax.xml.bind.annotation.XmlRootElement;
import java.io.Serializable;
import java.util.Objects;


/**
 * <p>Entity representing an aggregate Travel Agent Booking.</p>
 *
 * It links a local {@link Customer} to their local Hotel {@link Booking} and
 * stores the foreign keys (IDs) for the remote flight and taxi bookings.</p>
 *
 * <p>The local hotel booking is linked via a {@link OneToOne} relationship
 * with full cascade, ensuring that if this aggregate booking is deleted,
 * the underlying hotel booking is also deleted.</p>
 *
 */
@Entity
@Table(name = "travel_agent_booking")
@NamedQuery(name = TravelAgentBooking.FIND_BY_CUSTOMER_ID, query = "SELECT b FROM TravelAgentBooking b WHERE b.customer.id = :customerId ORDER BY b.id ASC")
@XmlRootElement
public class TravelAgentBooking implements Serializable {

    private static final long serialVersionUID = 1L;
    public static final String FIND_BY_CUSTOMER_ID = "TravelAgentBooking.findByCustomerId";
    @Id
    @GeneratedValue(strategy = GenerationType.TABLE)
    private Long id;

    @NotNull(message = "Customer must be specified")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @OneToOne(cascade = CascadeType.ALL,orphanRemoval = true,fetch = FetchType.LAZY)
    @JoinColumn(name = "hotel_booking_id", unique = true)
    private Booking hotelBooking;

    @NotNull
    @Column(name = "flight_booking_id")
    private Long flightBookingId;

    @NotNull
    @Column(name = "taxi_booking_id")
    private Long taxiBookingId;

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

    public Booking getHotelBooking() {
        return hotelBooking;
    }

    public void setHotelBooking(Booking hotelBooking) {
        this.hotelBooking = hotelBooking;
    }

    public Long getFlightBookingId() {
        return flightBookingId;
    }

    public void setFlightBookingId(Long flightBookingId) {
        this.flightBookingId = flightBookingId;
    }

    public Long getTaxiBookingId() {
        return taxiBookingId;
    }

    public void setTaxiBookingId(Long taxiBookingId) {
        this.taxiBookingId = taxiBookingId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TravelAgentBooking that = (TravelAgentBooking) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
