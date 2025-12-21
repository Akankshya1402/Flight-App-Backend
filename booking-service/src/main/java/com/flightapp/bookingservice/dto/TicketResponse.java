package com.flightapp.bookingservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO sent to frontend
 * Represents booking details + cancellation eligibility
 */
public record TicketResponse(

        String pnr,
        Long flightId,
        String airlineName,
        String fromCity,
        String toCity,
        String customerName,
        String email,
        boolean mealRequired,
        LocalDateTime journeyDate,
        LocalDateTime bookingTime,

        // ✅ single source of truth
        boolean cancelled,

        LocalDateTime cancellationTime,

        BigDecimal totalAmount,

        /**
         * Used by frontend to enable/disable Cancel button
         */
        boolean canCancel,

        List<PassengerDto> passengers
) {
    // ✅ helper derived value (does NOT break record)
    public String status() {
        return cancelled ? "CANCELLED" : "BOOKED";
    }
}
