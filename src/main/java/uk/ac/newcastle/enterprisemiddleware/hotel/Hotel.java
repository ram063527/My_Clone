package uk.ac.newcastle.enterprisemiddleware.hotel;

import uk.ac.newcastle.enterprisemiddleware.customer.Customer;

import javax.persistence.*;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import javax.xml.bind.annotation.XmlRootElement;
import java.io.Serializable;
import java.util.Objects;

/**
 * <p>This is a the Domain object. The Hotel class represents how hotel resources are represented in the application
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
    @Pattern(regexp = "[A-Za-z '-]+" , message = "Hotel name must contain only letters, spaces, hyphens and apostrophes, and must not be blank")
    private String name;

    @NotBlank
    @Pattern(regexp = "^0\\d{10}$", message = "Phone number must start with 0 and be exactly 11 digits")
    @Column(name = "phone_number")
    private String phoneNumber;

    @NotBlank
    @Pattern(regexp = "^[A-Za-z0-9]{6}$", message = "Postcode must be exactly 6 alphanumeric characters")
    @Column(name = "postcode")
    private String postcode;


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
