package com.example.demo;

import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import java.util.List;
import java.util.ArrayList;
import java.util.Collections;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/measurements")
public class MeasurementController {

    private final MeasurementRepository repository;
    private final MeasurementService measurementService;

    public MeasurementController(
            MeasurementRepository repository,
            MeasurementService measurementService
    ) {
        this.repository = repository;
        this.measurementService = measurementService;
    }

    @GetMapping
    public List<Measurement> getAll() {
        return repository.findTop100ByOrderByIdDesc();
    }

    @GetMapping("/latest")
    public List<Measurement> latest() {
        List<Measurement> rows = new ArrayList<>(repository.findTop100ByOrderByIdDesc());
        repository.findTopByDetector_NameOrderByIdDesc(BolderajaWeatherCollector.DETECTOR_NAME)
                .ifPresent(outdoor -> {
                    if (rows.stream().noneMatch(row -> row.getId().equals(outdoor.getId()))) rows.add(outdoor);
                });
        return rows;
    }
    @GetMapping("/detector/{id}")
    public List<Measurement> byDetector(@PathVariable Long id) {
        return repository.findTop100ByDetectorIdOrderByIdDesc(id);
    }

    @GetMapping("/detector/{id}/500")
    public List<Measurement> byDetector500(@PathVariable Long id) {
        return repository.findTop500ByDetectorIdOrderByIdDesc(id);
    }
    @PostMapping
    public Measurement create(@RequestBody MeasurementRequest request,
                              @AuthenticationPrincipal DevicePrincipal device) {
        return measurementService.record(request.detectorId(), request.value(), request.unit(),
                request.messageId(), request.measuredAt(), device.stationId(), request.source());
    }
}
