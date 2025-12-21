package com.flightapp.flightservice.service.impl;

import com.flightapp.flightservice.dto.AddInventoryRequest;
import com.flightapp.flightservice.dto.FlightSearchRequest;
import com.flightapp.flightservice.dto.FlightSummary;
import com.flightapp.flightservice.entity.Flight;
import com.flightapp.flightservice.exception.FlightNotFoundException;
import com.flightapp.flightservice.mapper.FlightMapper;
import com.flightapp.flightservice.repository.FlightRepository;
import com.flightapp.flightservice.service.FlightService;
import com.flightapp.flightservice.util.CSVHelper;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
public class FlightServiceImpl implements FlightService {

    private static final Logger log = LoggerFactory.getLogger(FlightServiceImpl.class);
    private static final String FLIGHT_SEARCH_CB = "flightSearchCB";

    private final FlightRepository flightRepository;

    public FlightServiceImpl(FlightRepository flightRepository) {
        this.flightRepository = flightRepository;
    }

    // ============================
    // Add Inventory
    // ============================

    @Override
    public FlightSummary addInventory(AddInventoryRequest request) {
        log.info("Adding inventory for airline={} from={} to={}",
                request.airlineName(), request.fromCity(), request.toCity());

        Flight entity = FlightMapper.toEntity(request);
        Flight saved = flightRepository.save(entity);
        return FlightMapper.toSummary(saved);
    }

    // ============================
    // Search Flights
    // ============================

    @Override
    @Cacheable(
            cacheNames = "flightSearch",
            key = "#request.fromCity() + '-' + #request.toCity() + '-' + " +
                    "#request.departureFrom() + '-' + #request.departureTo() + '-' + " +
                    "#page + '-' + #size + '-' + #sortBy + '-' + #sortDir + '-' + " +
                    "#maxPrice + '-' + #airlineName"
    )
    @CircuitBreaker(name = FLIGHT_SEARCH_CB, fallbackMethod = "searchFlightsFallback")
    public List<FlightSummary> searchFlights(
            FlightSearchRequest request,
            int page,
            int size,
            String sortBy,
            String sortDir,
            BigDecimal maxPrice,
            String airlineName
    ) {

        log.info("Searching flights from={} to={} page={} size={} sortBy={} sortDir={} maxPrice={} airlineName={}",
                request.fromCity(), request.toCity(), page, size, sortBy, sortDir, maxPrice, airlineName);

        List<Flight> flights = flightRepository
                .findByFromCityAndToCityAndDepartureTimeBetween(
                        request.fromCity(),
                        request.toCity(),
                        request.departureFrom(),
                        request.departureTo()
                );

        List<FlightSummary> result = flights.stream()
                .filter(f -> airlineName == null ||
                        f.getAirlineName().equalsIgnoreCase(airlineName))
                .filter(f -> maxPrice == null ||
                        (f.getPriceOneWay() != null && f.getPriceOneWay().compareTo(maxPrice) <= 0))
                .map(FlightMapper::toSummary)
                .sorted(getComparator(sortBy, sortDir))
                .collect(Collectors.toList());

        int start = page * size;
        int end = Math.min(start + size, result.size());
        if (start >= result.size()) return Collections.emptyList();

        return result.subList(start, end);
    }

    public List<FlightSummary> searchFlightsFallback(
            FlightSearchRequest request,
            int page,
            int size,
            String sortBy,
            String sortDir,
            BigDecimal maxPrice,
            String airlineName,
            Throwable ex
    ) {
        log.error("Fallback triggered: {}", ex.getMessage(), ex);
        return Collections.emptyList();
    }

    private Comparator<FlightSummary> getComparator(String sortBy, String sortDir) {
        Comparator<FlightSummary> comparator;
        switch (sortBy) {
            case "price":
            case "priceOneWay":
                comparator = Comparator.comparing(
                        FlightSummary::priceOneWay,
                        Comparator.nullsLast(BigDecimal::compareTo)
                );
                break;

            case "airlineName":
                comparator = Comparator.comparing(
                        FlightSummary::airlineName,
                        Comparator.nullsLast(String::compareToIgnoreCase)
                );
                break;

            case "departureTime":
            default:
                comparator = Comparator.comparing(FlightSummary::departureTime);
        }
        return "desc".equalsIgnoreCase(sortDir) ? comparator.reversed() : comparator;
    }

    // ============================
    // Get Flight By ID
    // ============================

    @Override
    public Optional<FlightSummary> getFlightById(Long id) {
        log.info("Fetching flight by id={}", id);

        return flightRepository.findById(id)
                .map(FlightMapper::toSummary)
                .or(() -> {
                    throw new FlightNotFoundException("Flight not found with id: " + id);
                });
    }

    // ============================
    // Get All Flights
    // ============================

    @Override
    public List<FlightSummary> getAllFlights(int page, int size) {
        log.info("Fetching all flights page={} size={}", page, size);

        Iterable<Flight> iterable = flightRepository.findAll();

        List<FlightSummary> flights = StreamSupport.stream(iterable.spliterator(), false)
                .map(FlightMapper::toSummary)
                .sorted(Comparator.comparing(FlightSummary::departureTime))
                .collect(Collectors.toList());

        int start = page * size;
        int end = Math.min(start + size, flights.size());
        if (start >= flights.size()) return Collections.emptyList();

        return flights.subList(start, end);
    }

    // ============================
    // Available Seats
    // ============================

    @Override
    public int getAvailableSeats(Long id) {
        log.info("Fetching available seats for flight id={}", id);

        return getFlightById(id)
                .map(FlightSummary::availableSeats)
                .orElseThrow(() ->
                        new FlightNotFoundException("Flight not found with id: " + id));
    }

    // ============================
    // ⬇️ NEW FEATURE: CSV Upload
    // ============================

    @Override
    public Map<String, Object> importFlightsFromCSV(MultipartFile file) {
        log.info("Processing CSV upload: {}", file.getOriginalFilename());

        try {
            List<Flight> flights = CSVHelper.convert(file.getInputStream());

            // saveAll returns Iterable<Flight> in R2DBC
            Iterable<Flight> savedIterable = flightRepository.saveAll(flights);

            List<Flight> saved = new ArrayList<>();
            savedIterable.forEach(saved::add);

            return Map.of(
                    "message", "Flights uploaded successfully",
                    "count", saved.size(),
                    "flights", saved
            );

        } catch (Exception e) {
            log.error("CSV import failed: {}", e.getMessage());
            throw new RuntimeException("Failed to process CSV: " + e.getMessage());
        }
    }

}


