package uk.ac.newcastle.enterprisemiddleware.guestBooking;


import uk.ac.newcastle.enterprisemiddleware.booking.Booking;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;

import javax.enterprise.context.ApplicationScoped;
import java.io.Serializable;

public class GuestBooking implements Serializable {

    private static final long serialVersionUID = 1L;

    private  Customer customer;
    private  Booking booking;

    public GuestBooking() {
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
    }
}
