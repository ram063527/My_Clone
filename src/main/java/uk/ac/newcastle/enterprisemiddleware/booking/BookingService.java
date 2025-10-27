package uk.ac.newcastle.enterprisemiddleware.booking;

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

    Booking create(Booking booking) throws ConstraintViolationException, ValidationException,Exception {
        // Check if the customer exists
        if(booking.getCustomer() != null){
            Customer customer = customerService.findById(booking.getCustomer().getId());
            if (customer == null) {
                throw new CustomerNotFoundException("Customer with ID " + booking.getCustomer().getId() + " does not exist.");
            }
        }
        // Check if the hotel exists
        if(booking.getHotel() != null){
            Hotel hotel = hotelService.findById(booking.getHotel().getId());
            if (hotel == null) {
                throw new HotelNotFoundException("Hotel with ID " + booking.getHotel().getId() + " does not exist.");
            }
        }
        // Check if the hotel and date combination is unique
        validator.validateBooking(booking);

        // Create the booking
        Booking createdBooking = bookingRepository.create(booking);

        log.info("BookingService.create() - Created booking with ID: " + createdBooking.getId());
        return createdBooking;

    }

    Booking delete(Long id) throws Exception {
        Booking booking = bookingRepository.findById(id);

        if (booking == null) {
            throw new ValidationException("Booking with ID " + id + " does not exist");
        }
        Booking deletedBooking = bookingRepository.delete(booking);
        log.info("BookingService.delete() - Successfully deleted booking with ID: " + id);
        return deletedBooking;
    }


}
