package uk.ac.newcastle.enterprisemiddleware.customer;


import com.fasterxml.jackson.annotation.JsonIgnore;
import uk.ac.newcastle.enterprisemiddleware.booking.Booking;

import javax.persistence.*;
import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import javax.xml.bind.annotation.XmlRootElement;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
/**
 * <p>Entity representing a Customer.</p>
 *
 * <p>This entity holds information about a user of the booking system.
 * It has a one-to-many relationship with the {@link Booking} entity.</p>
 ** @see Booking
 */
@Entity
@NamedQueries({
        @NamedQuery(name = Customer.FIND_ALL, query = "SELECT c FROM Customer c ORDER BY c.lastName ASC, c.firstName ASC"),
        @NamedQuery(name = Customer.FIND_BY_EMAIL, query = "SELECT c FROM Customer c WHERE c.email = :email")
})
@XmlRootElement
@Table(name = "customer", uniqueConstraints = @UniqueConstraint(columnNames = "email"))
public class Customer implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String FIND_ALL = "Customer.findAll";
    public static final String FIND_BY_EMAIL = "Customer.findByEmail";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(min = 1, max = 25)
    @Pattern(regexp = "[A-Za-z]+", message = "First name must contain only letters and must not be blank")
    @Column(name = "first_name")
    private String firstName;

    @NotBlank
    @Size(min = 1, max = 25)
    @Pattern(regexp = "[A-Za-z]+", message = "Last name must contain only letters and must not be blank")
    @Column(name = "last_name")
    private String lastName;

    @NotBlank
    @Email(message = "The email address must be in the format of name@domain.com")
    private String email;

    @NotBlank
    @Pattern(regexp = "^0\\d{10}$", message = "Phone number must start with 0 and be exactly 11 digits")
    @Column(name = "phone_number")
    private String phoneNumber;


    // This is the non-owning side of the relationship or the inverse side
    // Also this is the parent in the parent-child relationship
    // And thus is the controlling side for the cascade operations


    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("bookingDate ASC")
    @JsonIgnore // To prevent serialization issues
    private List<Booking> bookings = new ArrayList<>();
    /*
       CascascadeType.ALL: Any operation (persist, merge, remove, refresh, detach) performed on the Customer entity will be cascaded to its associated Booking entities.
       OrphanRemoval = true: If a Booking entity is removed from the bookings set of a Customer entity, it will be automatically deleted from the database.
       fetch = FetchType.LAZY: The associated Booking entities will be loaded on-demand when accessed, rather than being loaded immediately with the Customer entity.
       JsonIgnore: This annotation is used to prevent serialization issues, especially in scenarios where Customer entities are converted to JSON format (e.g., in RESTful APIs). It helps avoid infinite recursion problems that can occur due to bidirectional relationships between Customer and Booking entities.
     */

    // Helper methods to manage bidirectional relationship

    public void addBooking(Booking booking) {
        bookings.add(booking);
        booking.setCustomer(this);
    }

    public void removeBooking(Booking booking) {
        bookings.remove(booking);
        booking.setCustomer(null);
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

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Customer customer = (Customer) o;
        return Objects.equals(email, customer.email);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(email);
    }
}
