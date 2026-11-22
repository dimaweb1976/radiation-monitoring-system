package com.example.demo;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/api/stations")
public class StationController {

    private final StationRepository repository;

    public StationController(StationRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Station> getAll() {
        return repository.findAll();
    }

    @PostMapping
    public Station create(@RequestBody StationRequest request) {
        if (request == null || request.name() == null || request.name().isBlank() || request.name().length() > 255
                || request.location() != null && request.location().length() > 255
                || request.ipAddress() != null && request.ipAddress().length() > 255
                || invalidCoordinates(request.latitude(), request.longitude())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid station");
        }
        Station station = new Station();
        station.setName(request.name());
        station.setLocation(request.location());
        station.setIpAddress(request.ipAddress());
        station.setLatitude(request.latitude());
        station.setLongitude(request.longitude());
        return repository.save(station);
    }

    @PatchMapping("/{id}/coordinates")
    public Station updateCoordinates(@PathVariable Long id, @RequestBody StationCoordinatesRequest request) {
        if (request == null || request.latitude() == null || request.longitude() == null
                || invalidCoordinates(request.latitude(), request.longitude())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid station coordinates");
        }
        Station station = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Station not found"));
        station.setLatitude(request.latitude());
        station.setLongitude(request.longitude());
        return repository.save(station);
    }

    private static boolean invalidCoordinates(java.math.BigDecimal latitude, java.math.BigDecimal longitude) {
        return (latitude == null) != (longitude == null)
                || latitude != null && (latitude.compareTo(java.math.BigDecimal.valueOf(-90)) < 0
                        || latitude.compareTo(java.math.BigDecimal.valueOf(90)) > 0
                        || latitude.scale() > 6)
                || longitude != null && (longitude.compareTo(java.math.BigDecimal.valueOf(-180)) < 0
                        || longitude.compareTo(java.math.BigDecimal.valueOf(180)) > 0
                        || longitude.scale() > 6);
    }
}
