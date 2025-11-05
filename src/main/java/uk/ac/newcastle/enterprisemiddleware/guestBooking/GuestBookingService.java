package uk.ac.newcastle.enterprisemiddleware.guestBooking;

import uk.ac.newcastle.enterprisemiddleware.booking.Booking;
import uk.ac.newcastle.enterprisemiddleware.booking.BookingService;
import uk.ac.newcastle.enterprisemiddleware.booking.dto.BookingRequestDto;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;
import uk.ac.newcastle.enterprisemiddleware.customer.CustomerService;
import uk.ac.newcastle.enterprisemiddleware.hotel.Hotel;
import uk.ac.newcastle.enterprisemiddleware.hotel.HotelService;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.inject.Named;
import javax.persistence.EntityManager;
import javax.transaction.SystemException;
import javax.transaction.UserTransaction;
import javax.validation.ValidationException;
import java.util.logging.Logger;


/**
 * <p>Service class for handling {@link GuestBooking} requests.</p>
 *
 * <p>This service provides the core business logic for the GuestBooking feature,
 * which requires creating a new {@link Customer} and a new {@link Booking}
 * together within a single, manually-demarcated transaction.</p>
 *
 * @author Paritosh Pundlik Pal
 * @see GuestBooking
 * @see UserTransaction
 */

@ApplicationScoped
public class GuestBookingService {

    @Inject
            @Named("logger")
    Logger log;

    @Inject
    CustomerService customerService;

    @Inject
    BookingService bookingService;

    @Inject
    HotelService hotelService;

    @Inject
    UserTransaction utx;

    /**
     * <p>Performs the creation of a new Customer and a new Booking within a single,
     * manually-controlled JTA transaction.</p>
     *
     * @param guestBooking The {@link GuestBooking} object containing the Customer and Booking data.
     * @return The persisted {@link Booking} entity if the transaction is successful.
     * @throws Exception If any part of the process fails (e.g., ConstraintViolationException,
     * UniqueEmailException, UniqueBookingException). The exception is re-thrown after
     * the transaction is rolled back.
     */
    public Booking performManualTransaction(GuestBooking guestBooking) throws Exception{
        Booking persistedBooking = null;
        try {
            utx.begin();
            log.info("GuestBookingService.performManualTransaction - Transaction begun");
            Customer customerData = guestBooking.getCustomer();

            Customer persistedCustomer = customerService.create(customerData);
            log.info("GuestBookingService.performManualTransaction - Customer persisted with id: " + persistedCustomer.getId());
            // Booking
            Booking bookingData = guestBooking.getBooking();
            if(bookingData.getHotel() == null || bookingData.getHotel().getId() == null){
                throw new ValidationException("Hotel information must be provided");
            }
            BookingRequestDto bookingRequestDto = new BookingRequestDto();
            bookingRequestDto.setCustomerId(persistedCustomer.getId());
            // Assuming the hotel already exists, we use the provided hotel ID
            bookingRequestDto.setHotelId(bookingData.getHotel().getId());
            bookingRequestDto.setBookingDate(bookingData.getBookingDate());

            persistedBooking = bookingService.createFromRequest(bookingRequestDto);
            log.info("GuestBookingService.performManualTransaction - Booking persisted with id: " + persistedBooking.getId());
            utx.commit();
            log.info("GuestBookingService.performManualTransaction - Transaction committed");
            return persistedBooking;

        } catch (Exception e) {
            log.info("GuestBookingService.performManualTransaction - Transaction failed");
            utx.rollback();
            log.info("GuestBookingService.performManualTransaction - Transaction rolled back");
            throw e;
        }

    }
}
