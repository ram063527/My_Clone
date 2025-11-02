package uk.ac.newcastle.enterprisemiddleware.booking;

import uk.ac.newcastle.enterprisemiddleware.booking.dto.BookingRequestDto;
import uk.ac.newcastle.enterprisemiddleware.booking.exception.CustomerNotFoundException;
import uk.ac.newcastle.enterprisemiddleware.booking.exception.HotelNotFoundException;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;
import uk.ac.newcastle.enterprisemiddleware.customer.CustomerRepository;
import uk.ac.newcastle.enterprisemiddleware.customer.CustomerService;
import uk.ac.newcastle.enterprisemiddleware.hotel.Hotel;

import uk.ac.newcastle.enterprisemiddleware.hotel.HotelRepository;
import uk.ac.newcastle.enterprisemiddleware.hotel.HotelService;

import javax.enterprise.context.Dependent;
import javax.inject.Inject;
import javax.inject.Named;

import javax.validation.ConstraintViolationException;
import javax.validation.ValidationException;

import java.util.List;
import java.util.logging.Logger;

@Dependent // Initiated once per injection, behaves like the one who injects it
public class BookingService {

    @Inject
    @Named("logger")
    Logger log;

    @Inject
    BookingValidator validator;

    @Inject
    BookingRepository bookingRepository;

    @Inject
    CustomerRepository customerRepository;

    @Inject
    HotelRepository hotelRepository;

    @Inject
    CustomerService customerService;

    @Inject
    HotelService hotelService;


     Booking findBookingById(Long id) {
        return bookingRepository.findById(id);
    }

     List<Booking> findAllBookingsByCustomerId(Long customerId) {
        Customer customer = customerService.findById(customerId);
        if (customer == null) {
            throw new ValidationException("Customer with ID " + customerId + " does not exist.");
        }
        return bookingRepository.findAllByCustomerId(customerId);
    }



    /**
     * Create a new Booking from the BookingRequestDto
     *
     * @param bookingRequestDto The DTO containing the booking details
     * @return The created Booking entity
     * @throws ConstraintViolationException If Bean Validation errors exist
     * @throws ValidationException If related entities are not found or other validation errors occur
     * @throws Exception For any other exceptions that may occur during creation
     */
    public Booking createFromRequest(BookingRequestDto bookingRequestDto) throws ConstraintViolationException, ValidationException, Exception {
        // Validate the DTO
        validator.validateBookingRequest(bookingRequestDto);

        // Find the customer
        Customer customer = customerService.findById(bookingRequestDto.getCustomerId());
        if (customer == null) {
            throw new CustomerNotFoundException("Customer with ID " + bookingRequestDto.getCustomerId() + " does not exist.");
        }
        // Find the hotel
        Hotel hotel = hotelService.findById(bookingRequestDto.getHotelId());
        if (hotel == null) {
            throw new HotelNotFoundException("Hotel with ID " + bookingRequestDto.getHotelId() + " does not exist.");
        }
        // Create the booking entity
        Booking booking = new Booking();
        booking.setCustomer(customer);
        booking.setHotel(hotel);
        booking.setBookingDate(bookingRequestDto.getBookingDate());

        // Validate and create the booking
        validator.validateBooking(booking);
        Booking createdBooking = bookingRepository.create(booking);

        log.info("BookingService.createFromRequest() - Created booking with ID: " + createdBooking.getId());

        return createdBooking;
    }

    public Booking delete(Long id) throws Exception {
        Booking booking = bookingRepository.findById(id);

        if (booking == null) {
            throw new ValidationException("Booking with ID " + id + " does not exist");
        }
        Booking deletedBooking = bookingRepository.delete(booking);
        log.info("BookingService.delete() - Successfully deleted booking with ID: " + id);
        return deletedBooking;
    }

}
