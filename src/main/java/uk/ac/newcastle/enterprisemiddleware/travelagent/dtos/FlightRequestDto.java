package uk.ac.newcastle.enterprisemiddleware.travelagent.dtos;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.Objects;

public class FlightRequestDto implements Serializable {

    @NotNull
    private Long id;
    @NotEmpty
    private String number;
    @NotEmpty
    private String origin;
    @NotEmpty
    private String destination;

    public FlightRequestDto(Long id, String number, String origin, String destination) {
        this.id = id;
        this.number = number;
        this.origin = origin;
        this.destination = destination;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public String getOrigin() {
        return origin;
    }

    public void setOrigin(String origin) {
        this.origin = origin;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        FlightRequestDto that = (FlightRequestDto) o;
        return Objects.equals(id, that.id) && Objects.equals(number, that.number) && Objects.equals(origin, that.origin) && Objects.equals(destination, that.destination);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, number, origin, destination);
    }

    @Override
    public String toString() {
        return "FlightRequestDto{" +
                "id=" + id +
                ", number='" + number + '\'' +
                ", origin='" + origin + '\'' +
                ", destination='" + destination + '\'' +
                '}';
    }
}
