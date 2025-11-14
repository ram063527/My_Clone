package uk.ac.newcastle.enterprisemiddleware.guestBooking;

import uk.ac.newcastle.enterprisemiddleware.booking.Booking;
import uk.ac.newcastle.enterprisemiddleware.booking.BookingService;
import uk.ac.newcastle.enterprisemiddleware.booking.dto.BookingRequestDto;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;
import uk.ac.newcastle.enterprisemiddleware.customer.CustomerService;
import uk.ac.newcastle.enterprisemiddleware.hotel.HotelService;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.inject.Named;
import javax.transaction.Status;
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
            customerData.setId(null);

            Customer persistedCustomer = customerService.create(customerData);
            log.info("GuestBookingService.performManualTransaction - Customer persisted with id: " + persistedCustomer.getId());
            // Booking
            GuestBookingRequestDto bookingReq = guestBooking.getBookingRequest();
            BookingRequestDto bookingRequestDto = new BookingRequestDto();
            bookingRequestDto.setCustomerId(persistedCustomer.getId());
            bookingRequestDto.setHotelId(bookingReq.getHotelId());
            bookingRequestDto.setBookingDate(bookingReq.getBookingDate());

            persistedBooking = bookingService.createFromRequest(bookingRequestDto);
            log.info("GuestBookingService.performManualTransaction - Booking persisted with id: " + persistedBooking.getId());
            utx.commit();
            log.info("GuestBookingService.performManualTransaction - Transaction committed");
            return persistedBooking;

        } catch (Exception e) {
            log.info("GuestBookingService.performManualTransaction - Transaction failed");
            try {
                if (utx.getStatus() == Status.STATUS_ACTIVE || utx.getStatus() == Status.STATUS_MARKED_ROLLBACK) {
                    utx.rollback();
                    log.info("GuestBookingService.performManualTransaction - Transaction rolled back");
                }
            } catch (Exception rollbackEx) {
                log.severe("GuestBookingService.performManualTransaction - CRITICAL: Rollback failed: " + rollbackEx.getMessage());
                e.addSuppressed(rollbackEx); // Add the rollback error to the original exception
            }
            throw e; // Re-throw the original exception
        }

    }
}
