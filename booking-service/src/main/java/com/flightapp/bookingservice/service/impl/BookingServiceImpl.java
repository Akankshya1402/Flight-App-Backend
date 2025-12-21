package com.flightapp.bookingservice.service.impl;

import com.flightapp.bookingservice.client.FlightServiceClient;
import com.flightapp.bookingservice.client.dto.FlightSummary;
import com.flightapp.bookingservice.dto.BookingRequest;
import com.flightapp.bookingservice.dto.PassengerDto;
import com.flightapp.bookingservice.dto.TicketResponse;
import com.flightapp.bookingservice.entity.Booking;
import com.flightapp.bookingservice.entity.Passenger;
import com.flightapp.bookingservice.exception.BookingNotAllowedException;
import com.flightapp.bookingservice.exception.BookingNotFoundException;
import com.flightapp.bookingservice.messaging.EmailMessage;
import com.flightapp.bookingservice.messaging.EmailProducer;
import com.flightapp.bookingservice.repository.BookingRepository;
import com.flightapp.bookingservice.service.BookingService;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class BookingServiceImpl implements BookingService {

    private static final String FLIGHT_CLIENT_CB = "flightServiceCb";

    private final BookingRepository bookingRepository;
    private final FlightServiceClient flightServiceClient;
    private final EmailProducer emailProducer;

    @Value("${booking.cancellation.window-hours}")
    private long cancellationWindowHours;

    public BookingServiceImpl(
            BookingRepository bookingRepository,
            FlightServiceClient flightServiceClient,
            EmailProducer emailProducer
    ) {
        this.bookingRepository = bookingRepository;
        this.flightServiceClient = flightServiceClient;
        this.emailProducer = emailProducer;
    }

    // ================= BOOK TICKET =================
    @Override
    public TicketResponse bookTicket(Long flightId, BookingRequest request) {

        if (!request.numberOfSeats().equals(request.passengers().size())) {
            throw new IllegalArgumentException("Seat count mismatch");
        }

        FlightSummary flight = getFlightWithCircuitBreaker(flightId);

        if (flight.availableSeats() < request.numberOfSeats()) {
            throw new BookingNotAllowedException("Not enough seats available");
        }

        BigDecimal totalAmount =
                flight.priceOneWay().multiply(BigDecimal.valueOf(request.numberOfSeats()));

        Booking booking = new Booking.Builder()
                .pnr(generatePnr())
                .flightId(flightId)
                .airlineName(flight.airlineName())
                .fromCity(flight.fromCity())
                .toCity(flight.toCity())
                .customerName(request.customerName())
                .email(request.email())
                .numberOfSeats(request.numberOfSeats())
                .mealRequired(request.mealRequired())
                .journeyDate(request.journeyDate())
                .bookingTime(LocalDateTime.now())
                .status("BOOKED")
                .totalAmount(totalAmount)
                .build();

        List<Passenger> passengers = request.passengers().stream()
                .map(p -> new Passenger(
                        booking,
                        p.name(),
                        p.gender(),
                        p.age(),
                        p.seatNumber()
                ))
                .collect(Collectors.toList());

        booking.setPassengers(passengers);
        bookingRepository.save(booking);

        sendBookingEmail(booking);
        return toTicketResponse(booking);
    }

    // ================= CANCEL BOOKING =================
    @Override
    public TicketResponse cancelBooking(String pnr) {

        Booking booking = bookingRepository.findByPnr(pnr)
                .orElseThrow(() ->
                        new BookingNotFoundException("Booking not found for PNR: " + pnr));

        if ("CANCELLED".equals(booking.getStatus())) {
            throw new BookingNotAllowedException("Booking already cancelled");
        }

        LocalDateTime deadline =
                booking.getBookingTime().plusHours(cancellationWindowHours);

        if (LocalDateTime.now().isAfter(deadline)) {
            throw new BookingNotAllowedException("Cancellation window expired");
        }

        booking.setStatus("CANCELLED");
        booking.setCancellationTime(LocalDateTime.now());

        bookingRepository.save(booking);
        sendCancellationEmail(booking);

        return toTicketResponse(booking);
    }

    // ================= HISTORY =================
    @Override
    @Transactional(readOnly = true)
    public List<TicketResponse> getBookingHistory(String email) {
        return bookingRepository
                .findByEmailIgnoreCaseOrderByBookingTimeDesc(email)
                .stream()
                .map(this::toTicketResponse)
                .collect(Collectors.toList());
    }

    // ================= GET TICKET =================
    @Override
    @Transactional(readOnly = true)
    public TicketResponse getTicketByPnr(String pnr) {
        Booking booking = bookingRepository.findByPnr(pnr)
                .orElseThrow(() ->
                        new BookingNotFoundException("Booking not found for PNR: " + pnr));

        return toTicketResponse(booking);
    }

    // ================= CALCULATE FARE =================
    @Override
    public BigDecimal calculateFare(Long flightId, int seats) {

        if (seats <= 0) {
            throw new IllegalArgumentException("Seats must be greater than zero");
        }

        FlightSummary flight = getFlightWithCircuitBreaker(flightId);

        return flight.priceOneWay()
                .multiply(BigDecimal.valueOf(seats));
    }

    // ================= CIRCUIT BREAKER =================
    @CircuitBreaker(name = FLIGHT_CLIENT_CB, fallbackMethod = "flightFallback")
    protected FlightSummary getFlightWithCircuitBreaker(Long flightId) {
        return flightServiceClient.getFlight(flightId);
    }

    protected FlightSummary flightFallback(Long id, Throwable ex) {
        throw new BookingNotAllowedException("Flight service unavailable");
    }
    @Override
    @Transactional(readOnly = true)
    public boolean isCancellationAllowed(String pnr) {

        Booking booking = bookingRepository.findByPnr(pnr)
                .orElseThrow(() ->
                        new BookingNotFoundException("Booking not found for PNR: " + pnr));

        if (!"BOOKED".equals(booking.getStatus())) {
            return false;
        }

        LocalDateTime deadline =
                booking.getBookingTime().plusHours(cancellationWindowHours);

        return LocalDateTime.now().isBefore(deadline);
    }
    @Override
    @Transactional(readOnly = true)
    public String getStatus(String pnr) {

        Booking booking = bookingRepository.findByPnr(pnr)
                .orElseThrow(() ->
                        new BookingNotFoundException("Booking not found for PNR: " + pnr));

        return booking.getStatus();
    }



    // ================= MAPPER =================
    private TicketResponse toTicketResponse(Booking booking) {

        boolean cancelled = "CANCELLED".equals(booking.getStatus());

        boolean canCancel =
                "BOOKED".equals(booking.getStatus()) &&
                LocalDateTime.now().isBefore(
                        booking.getBookingTime().plusHours(cancellationWindowHours)
                );

        List<PassengerDto> passengers = booking.getPassengers().stream()
                .map(p -> new PassengerDto(
                        p.getName(),
                        p.getGender(),
                        p.getAge(),
                        p.getSeatNumber()
                ))
                .toList();

        return new TicketResponse(
                booking.getPnr(),
                booking.getFlightId(),
                booking.getAirlineName(),
                booking.getFromCity(),
                booking.getToCity(),
                booking.getCustomerName(),
                booking.getEmail(),
                booking.isMealRequired(),
                booking.getJourneyDate(),
                booking.getBookingTime(),

                cancelled,                     // ✅ BOOLEAN (FIXED)

                booking.getCancellationTime(),
                booking.getTotalAmount(),
                canCancel,
                passengers
        );
    }





    private void sendBookingEmail(Booking booking) {
        emailProducer.sendBookingEmail(
                new EmailMessage(
                        booking.getEmail(),
                        "Booking Confirmed - " + booking.getPnr(),
                        "Your flight booking is confirmed"
                )
        );
    }

    private void sendCancellationEmail(Booking booking) {
        emailProducer.sendBookingEmail(
                new EmailMessage(
                        booking.getEmail(),
                        "Booking Cancelled - " + booking.getPnr(),
                        "Your booking has been cancelled"
                )
        );
    }

    private String generatePnr() {
        return "PNR-" + UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();
    }
}
