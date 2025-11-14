package uk.ac.newcastle.enterprisemiddleware.guestBooking;


import uk.ac.newcastle.enterprisemiddleware.booking.Booking;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

public class GuestBooking implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "Customer information must be provided")
    @Valid
    private  Customer customer;


    @NotNull(message = "Booking information must be provided")
    @Valid
    private GuestBookingRequestDto bookingRequest;

    public GuestBooking() {
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public GuestBookingRequestDto getBookingRequest() {
        return bookingRequest;
    }

    public void setBookingRequest(GuestBookingRequestDto bookingRequest) {
        this.bookingRequest = bookingRequest;
    }

    @Override
    public String toString() {
        return "GuestBooking{" +
                "customer=" + customer +
                ", bookingRequest=" + bookingRequest +
                '}';
    }
}
