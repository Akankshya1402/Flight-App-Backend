package com.flightapp.bookingservice.repository;

import com.flightapp.bookingservice.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    // Find booking by PNR (any status)
    Optional<Booking> findByPnr(String pnr);

    // Booking history (latest first)
    List<Booking> findByEmailIgnoreCaseOrderByBookingTimeDesc(String email);

    // Active booking (BOOKED only)
    Optional<Booking> findByPnrAndStatus(String pnr, String status);
}
