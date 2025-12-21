package com.flightapp.flightservice.util;

import com.flightapp.flightservice.entity.Flight;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CSVHelper {

    public static List<Flight> convert(InputStream is) {
        List<Flight> flights = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new InputStreamReader(is))) {
            String line;
            boolean header = true;

            while ((line = br.readLine()) != null) {
                if (header) {
                    header = false;
                    continue;
                }

                String[] d = line.split(",");

                Flight f = new Flight();
                f.setAirlineCode(d[0]);
                f.setAirlineName(d[1]);
                f.setLogoUrl(d[2]);
                f.setFromCity(d[3]);
                f.setToCity(d[4]);
                f.setDepartureTime(LocalDateTime.parse(d[5]));
                f.setArrivalTime(LocalDateTime.parse(d[6]));
                f.setRoundTrip(Boolean.parseBoolean(d[7]));
                f.setAvailableSeats(Integer.parseInt(d[8]));
                f.setPriceOneWay(new BigDecimal(d[9]));
                f.setPriceRoundTrip(new BigDecimal(d[10]));

                flights.add(f);
            }

        } catch (Exception e) {
            throw new RuntimeException("CSV parse error: " + e.getMessage());
        }

        return flights;
    }
}
