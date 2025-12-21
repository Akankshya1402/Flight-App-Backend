package com.flightapp.bookingservice.service;

import com.flightapp.bookingservice.dto.BookingRequest;
import com.flightapp.bookingservice.dto.TicketResponse;

import java.math.BigDecimal;
import java.util.List;

public interface BookingService {

    // -----------------------------
    // BOOKING
    // -----------------------------
    TicketResponse bookTicket(Long flightId, BookingRequest request);

    // -----------------------------
    // QUERY
    // -----------------------------
    TicketResponse getTicketByPnr(String pnr);

    List<TicketResponse> getBookingHistory(String email);

    String getStatus(String pnr);

    // -----------------------------
    // CANCELLATION
    // -----------------------------
    TicketResponse cancelBooking(String pnr);

    /**
     * Used by frontend to enable/disable Cancel button
     * based on cancellation window (ex: 24 hours)
     */
    boolean isCancellationAllowed(String pnr);

    // -----------------------------
    // FARE
    // -----------------------------
    BigDecimal calculateFare(Long flightId, int seats);
}
