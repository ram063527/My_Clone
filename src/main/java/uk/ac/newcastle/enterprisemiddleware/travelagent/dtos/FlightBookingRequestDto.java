package uk.ac.newcastle.enterprisemiddleware.travelagent.dtos;


import javax.validation.Valid;
import javax.validation.constraints.Future;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.Date;
import java.util.Objects;

/**
 * DTO for flight booking requests.
 * Used to transfer data from client to server.
 */
public class FlightBookingRequestDto implements Serializable {

    @Valid
    private CustomerRequestDto customer;
    @Valid
    private FlightRequestDto flight;
    @NotNull
    @Future
    private Date date;

    public FlightBookingRequestDto(CustomerRequestDto customer, FlightRequestDto flight, Date date) {
        this.customer = customer;
        this.flight = flight;
        this.date = date;
    }

    public CustomerRequestDto getCustomer() {
        return customer;
    }

    public void setCustomer(CustomerRequestDto customer) {
        this.customer = customer;
    }

    public FlightRequestDto getFlight() {
        return flight;
    }

    public void setFlight(FlightRequestDto flight) {
        this.flight = flight;
    }

    public Date getDate() {
        return date;
    }

    public void setDate(Date date) {
        this.date = date;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        FlightBookingRequestDto that = (FlightBookingRequestDto) o;
        return Objects.equals(customer, that.customer) && Objects.equals(flight, that.flight) && Objects.equals(date, that.date);
    }

    @Override
    public int hashCode() {
        return Objects.hash(customer, flight, date);
    }

    @Override
    public String toString() {
        return "FlightBookingRequestDto{" +
                "customer=" + customer +
                ", flight=" + flight +
                ", date=" + date +
                '}';
    }
}
