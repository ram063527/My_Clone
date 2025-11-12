package uk.ac.newcastle.enterprisemiddleware.travelagent.dtos;

import javax.validation.constraints.Future;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.Date;

/**
 * <p>Data Transfer Object (DTO) for creating a new aggregate booking.</p>
 *
 * <p>This DTO contains all the necessary information to book a complete trip,
 * including local hotel details, remote taxi details, and remote flight details.</p>
 *
 * */
public class TravelAgentBookingRequestDto implements Serializable {

    private static  final long serialVersionUID = 1L;

    @NotNull(message = "Local Customer ID must be provided")
    private Long localCustomerId;

    @NotNull(message = "Hotel ID must be provided")
    private Long hotelId;

    @NotNull(message = "Hotel Booking Date must be provided")
    @Future(message = "Hotel Booking Date must be in the future")
    private Date hotelDate;

    @NotNull(message = "Taxi ID must be provided")
    private Long taxiId;

    @NotNull(message = "Taxi Booking Date must be provided")
    @Future(message = "Taxi Booking Date must be in the future")
    private Date taxiDate;

    @NotNull(message = "Flight ID must be provided")
    private Long flightId;

    @NotNull(message = "Flight Booking Date must be provided")
    @Future(message = "Flight Booking Date must be in the future")
    private Date flightDate;

    @NotNull(message = "Flight Number must be provided")
    private String flightNumber;

    @NotNull(message = "Flight Origin must be provided")
    private String flightOrigin;

    @NotNull(message = "Flight Destination must be provided")
    private String flightDestination;

    public Long getLocalCustomerId() {
        return localCustomerId;
    }

    public void setLocalCustomerId(Long localCustomerId) {
        this.localCustomerId = localCustomerId;
    }

    public Long getHotelId() {
        return hotelId;
    }

    public void setHotelId(Long hotelId) {
        this.hotelId = hotelId;
    }

    public Date getHotelDate() {
        return hotelDate;
    }

    public void setHotelDate(Date hotelDate) {
        this.hotelDate = hotelDate;
    }

    public Long getTaxiId() {
        return taxiId;
    }

    public void setTaxiId(Long taxiId) {
        this.taxiId = taxiId;
    }

    public Date getTaxiDate() {
        return taxiDate;
    }

    public void setTaxiDate(Date taxiDate) {
        this.taxiDate = taxiDate;
    }

    public Long getFlightId() {
        return flightId;
    }

    public void setFlightId(Long flightId) {
        this.flightId = flightId;
    }

    public Date getFlightDate() {
        return flightDate;
    }

    public void setFlightDate(Date flightDate) {
        this.flightDate = flightDate;
    }

    public String getFlightNumber() {
        return flightNumber;
    }

    public void setFlightNumber(String flightNumber) {
        this.flightNumber = flightNumber;
    }

    public String getFlightOrigin() {
        return flightOrigin;
    }

    public void setFlightOrigin(String flightOrigin) {
        this.flightOrigin = flightOrigin;
    }

    public String getFlightDestination() {
        return flightDestination;
    }

    public void setFlightDestination(String flightDestination) {
        this.flightDestination = flightDestination;
    }
}

