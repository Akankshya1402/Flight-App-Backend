package com.flightapp.bookingservice.controller;

import com.flightapp.bookingservice.dto.BookingRequest;
import com.flightapp.bookingservice.dto.TicketResponse;
import com.flightapp.bookingservice.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/booking")
@CrossOrigin(origins = "*") // frontend-backend integration
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // ---------------------------------------------------------
    // BOOK TICKET
    // ---------------------------------------------------------
    @PostMapping("/{flightId}")
    public ResponseEntity<TicketResponse> bookTicket(
            @PathVariable Long flightId,
            @Valid @RequestBody BookingRequest request
    ) {
        TicketResponse response = bookingService.bookTicket(flightId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ---------------------------------------------------------
    // CALCULATE FARE (PRE-BOOKING)
    // ---------------------------------------------------------
    @GetMapping("/fare/{flightId}")
    public ResponseEntity<BigDecimal> calculateFare(
            @PathVariable Long flightId,
            @RequestParam int seats
    ) {
        return ResponseEntity.ok(
                bookingService.calculateFare(flightId, seats)
        );
    }

    // ---------------------------------------------------------
    // GET BOOKING STATUS
    // ---------------------------------------------------------
    @GetMapping("/status/{pnr}")
    public ResponseEntity<String> getStatus(@PathVariable String pnr) {
        return ResponseEntity.ok(
                bookingService.getStatus(pnr)
        );
    }

    // ---------------------------------------------------------
    // GET TICKET BY PNR
    // ---------------------------------------------------------
    @GetMapping("/ticket/{pnr}")
    public ResponseEntity<TicketResponse> getTicketByPnr(
            @PathVariable String pnr
    ) {
        return ResponseEntity.ok(
                bookingService.getTicketByPnr(pnr)
        );
    }

    // ---------------------------------------------------------
    // BOOKING HISTORY (USED BY FRONTEND)
    // ---------------------------------------------------------
    @GetMapping("/history")
    public ResponseEntity<List<TicketResponse>> bookingHistory(
            @RequestParam String email
    ) {
        return ResponseEntity.ok(
                bookingService.getBookingHistory(email)
        );
    }

    // ---------------------------------------------------------
    // CANCEL BOOKING (24H WINDOW ENFORCED IN SERVICE)
    // ---------------------------------------------------------
    @PutMapping("/cancel/{pnr}")
    public ResponseEntity<TicketResponse> cancelBooking(
            @PathVariable String pnr
    ) {
        TicketResponse response = bookingService.cancelBooking(pnr);
        return ResponseEntity.ok(response);
    }
}

