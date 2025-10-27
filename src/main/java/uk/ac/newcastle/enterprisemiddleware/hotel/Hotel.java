package uk.ac.newcastle.enterprisemiddleware.hotel;

import com.fasterxml.jackson.annotation.JsonIgnore;
import uk.ac.newcastle.enterprisemiddleware.booking.Booking;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;

import javax.persistence.*;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import javax.xml.bind.annotation.XmlRootElement;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


/**
 * <p>This is the Domain object. The Hotel class represents how hotel resources are represented in the application
 * database.</p>
 *
 * <p>The class also specifies how a hotels are retrieved from the database (with @NamedQueries), and acceptable values
 * for Hotel fields (with @NotBlank, @Pattern etc...)<p/>
 *
 * @author Paritosh Pundlik Pal
 */
@Entity
@NamedQueries({
        @NamedQuery(name = Hotel.FIND_ALL, query = "SELECT h FROM Hotel h ORDER BY h.name ASC"),
        @NamedQuery(name = Hotel.FIND_BY_PHONE_NUMBER, query = "SELECT h FROM Hotel h WHERE h.phoneNumber = :phoneNumber")
})
@Table(name = "hotel", uniqueConstraints = @UniqueConstraint(columnNames = "phone_number"))
@XmlRootElement
public class Hotel implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String FIND_ALL = "Hotel.findAll";
    public static final String FIND_BY_PHONE_NUMBER = "Hotel.findByPhoneNumber";

    @Id
    @GeneratedValue(strategy = GenerationType.TABLE)
    private Long id;

    @NotBlank
    @Size(min = 1, max = 50,message = "Hotel name cannot exceed 50 characters")
    @Pattern(regexp = "[A-Za-z ]+" , message = "Hotel name must contain only letters and spaces and must not be blank")
    private String name;

    @NotBlank
    @Pattern(regexp = "^0\\d{10}$", message = "Phone number must start with 0 and be exactly 11 digits")
    @Column(name = "phone_number")
    private String phoneNumber;

    @NotBlank
    @Pattern(regexp = "^[A-Za-z0-9]{6}$", message = "Postcode must be exactly 6 alphanumeric characters")
    @Column(name = "postcode")
    private String postcode;

    // This is the non-owning side of the relationship or the inverse side
    // Also this is the parent in the parent-child relationship
    // And thus is the controlling side for the cascade operations

    @OneToMany(mappedBy = "hotel", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonIgnore // To prevent serialization issues
    @OrderBy("bookingDate ASC")
    private List<Booking> bookings = new ArrayList<>();

    /* CascadeType.ALL: Any operation (persist, merge, remove, refresh, detach) performed on the Hotel entity will be cascaded to its associated Booking entities.
       orphanRemoval = true: If a Booking entity is removed from the bookings set, it will also be removed from the database.
       fetch = FetchType.LAZY: The bookings associated with a Hotel will be loaded on-demand, not automatically when the Hotel is retrieved.
       jsonIgnore: This annotation prevents the bookings field from being included in JSON serialization, which helps avoid potential infinite recursion issues when serializing Hotel objects that reference Booking objects, which in turn reference Hotel objects.
    */

    // Helper Methods for managing bidirectional relationship
    public void addBooking(Booking booking) {
        bookings.add(booking);
        booking.setHotel(this);
    }

    public void removeBooking(Booking booking) {
        bookings.remove(booking);
        booking.setHotel(null);
    }

    public List<Booking> getBookings() {
        return bookings;
    }

    public void setBookings(List<Booking> bookings) {
        this.bookings = bookings;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getPostcode() {
        return postcode;
    }

    public void setPostcode(String postcode) {
        this.postcode = postcode;
    }

    @Override
    public boolean equals(Object o) {
        if(this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Hotel hotel = (Hotel) o;
        return Objects.equals(phoneNumber, hotel.phoneNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(phoneNumber);
    }
}
