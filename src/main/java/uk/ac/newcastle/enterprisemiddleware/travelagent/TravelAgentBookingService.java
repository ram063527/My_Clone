package uk.ac.newcastle.enterprisemiddleware.travelagent;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import uk.ac.newcastle.enterprisemiddleware.booking.Booking;
import uk.ac.newcastle.enterprisemiddleware.booking.BookingService;
import uk.ac.newcastle.enterprisemiddleware.booking.dto.BookingRequestDto;
import uk.ac.newcastle.enterprisemiddleware.booking.exception.HotelNotFoundException;
import uk.ac.newcastle.enterprisemiddleware.booking.exception.UniqueBookingException;
import uk.ac.newcastle.enterprisemiddleware.customer.Customer;
import uk.ac.newcastle.enterprisemiddleware.customer.CustomerService;
import uk.ac.newcastle.enterprisemiddleware.travelagent.client.FlightClient;
import uk.ac.newcastle.enterprisemiddleware.travelagent.client.TaxiClient;
import uk.ac.newcastle.enterprisemiddleware.travelagent.dtos.*;
import uk.ac.newcastle.enterprisemiddleware.util.RestServiceException;

import javax.enterprise.context.Dependent;
import javax.inject.Inject;
import javax.inject.Named;
import javax.transaction.Transactional;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.Response;
import java.time.LocalDate;
import java.util.List;
import java.util.logging.Logger;

@Dependent
public class TravelAgentBookingService {

    @Inject
    @Named("logger")
    Logger log;

    @Inject
    BookingService bookingService;

    @Inject
    CustomerService customerService;

    @Inject
    TravelAgentBookingRepository aggregateRepository;

    @Inject
    @RestClient
    TaxiClient taxiClient;

    @Inject
    @RestClient
    FlightClient flightClient;

    @Inject
    @ConfigProperty(name = "travel.agent.email")
    String agentEmail;


    public TravelAgentBooking findById(Long id) {
        return aggregateRepository.findById(id);
    }

    public List<TravelAgentBooking> findAllByCustomerId(Long customerId) {
        if (customerService.findById(customerId) == null) {
            throw new RestServiceException("Cannot find bookings: Local customer with ID " + customerId + " not found.", Response.Status.NOT_FOUND);
        }
        return aggregateRepository.findAllByCustomerId(customerId);
    }

    @Transactional(Transactional.TxType.REQUIRED)
    public TravelAgentBooking create(TravelAgentBookingRequestDto dto) throws Exception {
        // Steps
        // 1. Validate Customer exists (local)
        Customer localCustomer = customerService.findById(dto.getLocalCustomerId());
        if (localCustomer == null) {
            throw new RestServiceException("LOCAL Customer with id " + dto.getLocalCustomerId() + " does not exist.", Response.Status.NOT_FOUND);
        }
        // 2. Validate Customer exists (taxi)
        RemoteCustomerResponseDto taxiAgent;
        RemoteCustomerResponseDto flightAgent;
        try {
            log.info("Calling Taxi Service to validate Customer");
            taxiAgent = taxiClient.getCustomerByEmail(agentEmail);
            System.out.println("Taxi Agent: " + taxiAgent.getEmail());
        } catch (Exception e) {
            log.severe("Failed to find agent customer " + agentEmail + " on Taxi service: " + e.getMessage());
            throw new RestServiceException("Travel Agent configuration error: Taxi service agent not found.", Response.Status.INTERNAL_SERVER_ERROR, e);
        }
        // 3. Validate Customer exists (flight)
        try {
            log.info("Calling Flight Service to validate Customer");
            flightAgent = flightClient.getCustomerByEmail(agentEmail);
            System.out.println("Flight Agent: " + flightAgent.getEmail() + " ID : "+ flightAgent.getCustomerId());
        } catch (Exception e) {
            log.severe("Failed to find agent customer " + agentEmail + " on Flight service: " + e.getMessage());
            throw new RestServiceException("Travel Agent configuration error: Flight service agent not found.", Response.Status.INTERNAL_SERVER_ERROR, e);
        }

        // Preparing all booking dtos;
        BookingRequestDto localHotelBookingDto = new BookingRequestDto(localCustomer.getId(), dto.getHotelId(), dto.getHotelDate());
        LocalDate taxiBookingDate = LocalDate.ofInstant(dto.getTaxiDate().toInstant(), java.time.ZoneId.systemDefault());
        TaxiBookingRequestDto taxiBookingDto = new TaxiBookingRequestDto(taxiBookingDate, taxiAgent.getCustomerId(), dto.getTaxiId());
        LocalDate flightBookingDate = LocalDate.ofInstant(dto.getFlightDate().toInstant(), java.time.ZoneId.systemDefault());
        FlightBookingRequestDto flightBookingDto = new FlightBookingRequestDto(flightBookingDate, flightAgent.getCustomerId(), dto.getFlightId());

        System.out.println("Prepared Booking DTOs");
        System.out.println("TAXI DTO :");
        System.out.println(taxiBookingDto);
        System.out.println("FLIGHT DTO :");
        System.out.println(flightBookingDto);

        // Now create all bookings, rolling back if any fail
        Booking localHotelBooking = null;
        RemoteBookingResponseDto createdTaxiBooking = null;
        RemoteBookingResponseDto createdFlightBooking = null;
        try {
            // Create Local Hotel Booking
            log.info("Attempting to create Hotel (local) booking");
            try {
                localHotelBooking = bookingService.createFromRequest(localHotelBookingDto);
            } catch (UniqueBookingException e){
                throw new RestServiceException("Conflict: Local hotel booking already exists for this date.", Response.Status.CONFLICT, e);
            }
            catch (HotelNotFoundException e){
                throw new RestServiceException("Not Found: " + e.getMessage(), Response.Status.NOT_FOUND, e);
            }
            log.info("Hotel booking Succesfull : " + localHotelBooking.getId());

            // Create Taxi Booking
            log.info("Attempting to create Taxi (remote) booking");
            try {
                createdTaxiBooking = taxiClient.createTaxiBooking(taxiBookingDto);
            } catch (WebApplicationException e){
                log.warning("Failed to create Taxi booking: " + e.getMessage());
                throw new RestServiceException("Remote Service Error: Taxi booking failed.", Response.Status.BAD_GATEWAY, e);
            }
            log.info("Taxi booking Succesfull : " + createdTaxiBooking.getBookingId());

            // Create Flight Booking
            log.info("Attempting to create Flight (remote) booking");
            try {
                createdFlightBooking = flightClient.createFlightBooking(flightBookingDto);

            } catch (WebApplicationException e){
                log.warning("Failed to create Flight booking: " + e.getMessage());
                throw new RestServiceException("Remote Service Error: Flight booking failed.", Response.Status.BAD_GATEWAY, e);
            }
            log.info("Flight booking Succesfull : " + createdFlightBooking.getBookingId());

            // All bookings created successfully, create aggregate record
            TravelAgentBooking aggregate = new TravelAgentBooking();
            aggregate.setHotelBooking(localHotelBooking);
            aggregate.setTaxiBookingId(createdTaxiBooking.getBookingId());
            aggregate.setFlightBookingId(createdFlightBooking.getBookingId());
            aggregate.setCustomer(localCustomer);

            // Persist aggregate
            log.info("Aggregate booking created successfully ID : " + aggregate.getId());
            return aggregateRepository.create(aggregate);

        } catch (Exception e) {
            log.severe("Aggregate booking creation failed, rolling back. Error: " + e.getMessage());

            if (createdTaxiBooking != null) {
                try {
                    log.warning("Rolling back Taxi booking ID : " + createdTaxiBooking.getBookingId());
                    taxiClient.deleteTaxiBooking(createdTaxiBooking.getBookingId());
                } catch (Exception e1) {
                    log.severe("Failed to roll back Taxi booking ID : " + createdTaxiBooking.getBookingId() + " Error: " + e1.getMessage());
                }
            }
            if (createdFlightBooking != null) {
                try {
                    log.warning("Rolling back Flight booking ID : " + createdFlightBooking.getBookingId());
                    flightClient.deleteFlightBooking(createdFlightBooking.getBookingId());
                } catch (Exception e1) {
                    log.severe("Failed to roll back Flight booking ID : " + createdFlightBooking.getBookingId() + " Error: " + e1.getMessage());
                }

            }
            throw e;
        }

    }
    @Transactional
    public void delete(Long id){
        // find the local aggregate booking
        TravelAgentBooking aggregate = aggregateRepository.findById(id);
        if(aggregate == null){
            throw new RestServiceException("Cannot delete booking: Travel Agent Booking with ID " + id + " not found.", Response.Status.NOT_FOUND);
        }
        // delete local hotel booking
            log.info("Cancelling Hotel booking ID : " + aggregate.getHotelBooking().getId());
        // Will be handleed by cascade delete

        // delete taxi booking
        try {
            log.info("Cancelling Taxi booking ID : " + aggregate.getTaxiBookingId());
            taxiClient.deleteTaxiBooking(aggregate.getTaxiBookingId());
        }catch (Exception e){
            log.warning("Failed to cancel Taxi booking ID : " + aggregate.getTaxiBookingId() + " Error: " + e.getMessage());
    }
        // delete flight booking
        try {
            log.info("Cancelling Flight booking ID : " + aggregate.getFlightBookingId());
            flightClient.deleteFlightBooking(aggregate.getFlightBookingId());
        }catch (Exception e){
            log.warning("Failed to cancel Flight booking ID : " + aggregate.getFlightBookingId() + " Error: " + e.getMessage());
        }
        // delete aggregate record
        log.info("Deletting local aggregate booking ID : " + aggregate.getId());
        aggregateRepository.delete(aggregate);
    }
}
