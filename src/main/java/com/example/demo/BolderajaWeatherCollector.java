package com.example.demo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Saves modelled outdoor air temperature separately from physical Pi sensors. */
@Component
@ConditionalOnProperty(name = "radiation.weather.enabled", havingValue = "true")
public class BolderajaWeatherCollector {
    static final String DETECTOR_NAME = "Bolderāja outdoor (Open-Meteo)";
    static final URI ENDPOINT = URI.create("https://api.open-meteo.com/v1/forecast"
            + "?latitude=57.032&longitude=24.055&current=temperature_2m&timezone=GMT");
    private static final Logger log = LoggerFactory.getLogger(BolderajaWeatherCollector.class);

    private final StationRepository stations;
    private final DetectorRepository detectors;
    private final MeasurementRepository measurements;
    private final MeasurementService service;
    private final long stationId;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper json = new ObjectMapper();

    public BolderajaWeatherCollector(StationRepository stations, DetectorRepository detectors,
                                    MeasurementRepository measurements, MeasurementService service,
                                    @Value("${radiation.weather.station-id:3}") long stationId) {
        this.stations = stations;
        this.detectors = detectors;
        this.measurements = measurements;
        this.service = service;
        this.stationId = stationId;
    }

    @Scheduled(initialDelayString = "${radiation.weather.initial-delay-ms:10000}",
               fixedDelayString = "${radiation.weather.interval-ms:300000}")
    public void poll() {
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                pollOnce();
                return;
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                log.warn("Outdoor temperature polling interrupted");
                return;
            } catch (Exception error) {
                if (attempt == 1) {
                    log.warn("Outdoor temperature unavailable; no measurement saved: {}", error.toString());
                    return;
                }
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    void pollOnce() throws IOException, InterruptedException {
        Station station = stations.findById(stationId).orElse(null);
        if (station == null) {
            log.warn("Outdoor temperature station {} does not exist", stationId);
            return;
        }
        HttpRequest request = HttpRequest.newBuilder(ENDPOINT).timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json").GET().build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Open-Meteo HTTP " + response.statusCode());
        }
        WeatherReading reading = parseCurrent(response.body(), Instant.now(), json);
        String messageId = "open-meteo-bolderaja-" + reading.time();
        if (measurements.findByMessageId(messageId).isPresent()) return;

        Detector detector = detectors.findByNameAndStation_Id(DETECTOR_NAME, stationId)
                .orElseGet(() -> {
                    Detector created = new Detector();
                    created.setName(DETECTOR_NAME);
                    created.setLocation("Bolderāja, Riga; modelled air temperature at 2 m");
                    created.setType("Temperature");
                    created.setStation(station);
                    return detectors.save(created);
                });
        service.record(detector.getId(), reading.temperature(), "°C", messageId,
                reading.time(), stationId, "WEATHER_API");
        log.info("Outdoor temperature recorded for {}: {} °C", reading.time(), reading.temperature());
    }

    static WeatherReading parseCurrent(String body, Instant now, ObjectMapper mapper) throws IOException {
        JsonNode root = mapper.readTree(body);
        JsonNode current = root.path("current");
        JsonNode value = current.path("temperature_2m");
        if (!value.isNumber() || !"°C".equals(root.path("current_units").path("temperature_2m").asText())) {
            throw new IOException("Open-Meteo did not return Celsius temperature");
        }
        Instant time;
        try {
            time = LocalDateTime.parse(current.path("time").asText()).toInstant(ZoneOffset.UTC);
        } catch (RuntimeException error) {
            throw new IOException("Open-Meteo returned an invalid UTC time", error);
        }
        if (time.isAfter(now.plusSeconds(60)) || time.isBefore(now.minus(Duration.ofMinutes(30)))) {
            throw new IOException("Open-Meteo temperature is not current");
        }
        BigDecimal temperature = value.decimalValue();
        if (temperature.compareTo(new BigDecimal("-55")) < 0
                || temperature.compareTo(new BigDecimal("60")) > 0) {
            throw new IOException("Open-Meteo temperature is outside plausible outdoor range");
        }
        return new WeatherReading(time, temperature);
    }

    record WeatherReading(Instant time, BigDecimal temperature) {}
}
