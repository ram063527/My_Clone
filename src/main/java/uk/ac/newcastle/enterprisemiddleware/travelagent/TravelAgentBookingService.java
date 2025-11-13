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

/**
 * <p>Service class for managing {@link TravelAgentBooking} aggregate entities.</p>
 *
 * <p>This service is responsible for orchestrating the creation and deletion
 * of a composite booking, which includes a local hotel booking and remote
 * taxi and flight bookings. It ensures
 * "all or nothing" semantics for the aggregate booking.</p>
 *
 * @see TravelAgentBooking
 * @see FlightClient
 * @see TaxiClient
 */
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


    /**
     * Finds a TravelAgentBooking by its ID.
     * @param id the ID of the {@link  TravelAgentBooking} to find.
     * @return The fount {@link  TravelAgentBooking} or null if not found.
     */
    public TravelAgentBooking findById(Long id) {
        return aggregateRepository.findById(id);
    }

    /**
     * Finds all TravelAgentBookings for a given local customer ID.
     * @param customerId the local customer ID.
     * @return A list of {@link TravelAgentBooking} associated with the customer.
     * @throws RestServiceException if the local customer does not exist.
     */
    public List<TravelAgentBooking> findAllByCustomerId(Long customerId) {
        if (customerService.findById(customerId) == null) {
            throw new RestServiceException("Cannot find bookings: Local customer with ID " + customerId + " not found.", Response.Status.NOT_FOUND);
        }
        return aggregateRepository.findAllByCustomerId(customerId);
    }

    /**
     * <p>Creates a new aggregate {@link TravelAgentBooking} by orchestrating local and remote service calls.
     *
     * <p><b>Rollback Logic:</b>
     * If any step in the process fails (e.g., a remote service returns an error), this method
     * will catch the exception and attempt to roll back any bookings that were already successfully
     * created. For example, if the Flight booking fails, it will issue a DELETE request to the
     * Taxi service to cancel the taxi booking. The local hotel booking is rolled back automatically
     * by the @Transactional annotation causing a rollback.</p>
     *
     * @param dto The {@link TravelAgentBookingRequestDto} containing all necessary IDs and dates.
     * @return The persisted {@link TravelAgentBooking} aggregate entity.
     * @throws RestServiceException if local validation fails (e.g., customer not found, local booking conflict)
     * or if a remote service fails (wrapped as 502 Bad Gateway).
     * @throws WebApplicationException if a remote client call fails.
     * @throws Exception for any other unexpected errors during transaction.
     */
    @Transactional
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
            log.info("Calling Taxi Service to validate Customer: " + agentEmail);
            taxiAgent = taxiClient.getCustomerByEmail(agentEmail);
            log.info("Taxi Agent Customer ID: " + taxiAgent.getCustomerId());
        } catch (Exception e) {
            log.severe("Failed to find agent customer " + agentEmail + " on Taxi service: " + e.getMessage());
            throw new RestServiceException("Travel Agent configuration error: Taxi service agent not found.", Response.Status.INTERNAL_SERVER_ERROR, e);
        }
        // 3. Validate Customer exists (flight)
        try {
            log.info("Calling Flight Service to validate Customer: " + agentEmail);
            flightAgent = flightClient.getCustomerByEmail(agentEmail);
            log.info("Flight Agent Customer ID : "+ flightAgent.getCustomerId());
        } catch (Exception e) {
            log.severe("Failed to find agent customer " + agentEmail + " on Flight service: " + e.getMessage());
            throw new RestServiceException("Travel Agent configuration error: Flight service agent not found.", Response.Status.INTERNAL_SERVER_ERROR, e);
        }

        // Preparing all booking dtos;
        // 1. Local Hotel Booking DTO
        BookingRequestDto localHotelBookingDto = new BookingRequestDto(localCustomer.getId(), dto.getHotelId(), dto.getHotelDate());

        // 2. Remote Taxi Booking DTO
        LocalDate taxiBookingDate = LocalDate.ofInstant(dto.getTaxiDate().toInstant(), java.time.ZoneId.systemDefault());
        TaxiBookingRequestDto taxiBookingDto = new TaxiBookingRequestDto(taxiBookingDate, taxiAgent.getCustomerId(), dto.getTaxiId());

        // 3. Remote Flight Booking DTO
        // Create CustomerRequestDto and FlightRequestDto for FlightBookingRequestDto
        // Get Travel Agent Customer
        CustomerRequestDto customerRequestDto  = new CustomerRequestDto(
                flightAgent.getCustomerId(),
                flightAgent.getName(),
                flightAgent.getEmail(),
                flightAgent.getPhoneNumber()
        );


        // Get Flight Information
        RemoteFlightDto flightDto = flightClient.getFlightInformation(dto.getFlightId());
        FlightRequestDto flightRequestDto = new FlightRequestDto(
                dto.getFlightId(),
                flightDto.getNumber(),
                flightDto.getOrigin(),
                flightDto.getDestination()
        );


        // c. Aggregate Flight Booking DTO
        FlightBookingRequestDto flightBookingDto = new FlightBookingRequestDto(customerRequestDto, flightRequestDto, dto.getFlightDate());

        log.info("Created all individual booking DTOs:");
        log.info("Hotel Booking Dto : " + localHotelBookingDto);
        log.info("Taxi Booking Dto : " + taxiBookingDto);
        log.info("Flight Booking Dto : " + flightBookingDto);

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


    /**
     * <p>Cancels an aggregate {@link TravelAgentBooking}.</p>
     * <p>This method deletes the local hotel booking and makes REST calls to delete
     * the remote taxi and flight bookings.</p>
     *
     * @param id The ID of the {@link TravelAgentBooking} to delete.
     * @throws RestServiceException if the {@link TravelAgentBooking} with the given ID is not found.
     */
    @Transactional
    public void delete(Long id){
        // find the local aggregate booking
        TravelAgentBooking aggregate = aggregateRepository.findById(id);
        if(aggregate == null){
            throw new RestServiceException("Cannot delete booking: Travel Agent Booking with ID " + id + " not found.", Response.Status.NOT_FOUND);
        }
        boolean taxiCancelled = false;
        boolean flightCancelled = false;

        log.info("Starting aggregate cancellation for ID: " + id);


        // delete taxi booking
        try {
            log.info("Cancelling Taxi booking ID : " + aggregate.getTaxiBookingId());
            taxiClient.deleteTaxiBooking(aggregate.getTaxiBookingId());
            taxiCancelled = true;

        }catch (Exception e){
            log.severe("Failed to cancel Taxi booking ID : " + aggregate.getTaxiBookingId() + " Error: " + e.getMessage());
    }
        // delete flight booking
        try {
            log.info("Cancelling Flight booking ID : " + aggregate.getFlightBookingId());
            flightClient.deleteFlightBooking(aggregate.getFlightBookingId());
            flightCancelled = true;

        }catch (Exception e){
            log.severe("Failed to cancel Flight booking ID : " + aggregate.getFlightBookingId() + " Error: " + e.getMessage());
        }
        // Check outcome
        if (!taxiCancelled || !flightCancelled) {
            // One or both remote deletions failed — don’t delete local record
            String msg = "Cancellation incomplete: ";
            if (!taxiCancelled) msg += "Taxi booking not cancelled. ";
            if (!flightCancelled) msg += "Flight booking not cancelled. ";
            log.warning(msg);
            throw new RestServiceException(msg.trim(), Response.Status.BAD_GATEWAY);
        }
        // Delete local aggregate (cascade removes local hotel)
        log.info("All remote bookings cancelled successfully. Deleting local aggregate booking ID: " + aggregate.getId());
        aggregateRepository.delete(aggregate);
    }
}
