package uk.ac.newcastle.enterprisemiddleware.travelagent.dtos;

import java.util.Date;

public class RemoteBookingResponseDto {

    private Long bookingId;
    private Date bookingDate;

    public RemoteBookingResponseDto() {
    }

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }

    public Date getBookingDate() {
        return bookingDate;
    }

    public void setBookingDate(Date bookingDate) {
        this.bookingDate = bookingDate;
    }
}
