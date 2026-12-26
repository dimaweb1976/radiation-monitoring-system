package com.example.demo;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class MeasurementHistorySamplerTest {
    @Test
    void longHistoryKeepsEndpointsAndShortSpikesInTimeOrder() {
        List<Measurement> readings = new ArrayList<>();
        for (int i = 0; i < 5000; i++) {
            Measurement reading = new Measurement();
            reading.setCreatedAt(Instant.parse("2026-01-01T00:00:00Z").plusSeconds(i));
            reading.setValue(new BigDecimal(i == 137 ? "-20" : i == 3611 ? "70" : "18"));
            readings.add(reading);
        }

        List<Measurement> sampled = MeasurementHistorySampler.sample(readings);

        assertTrue(sampled.size() <= 1000);
        assertSame(readings.get(0), sampled.get(0));
        assertSame(readings.get(4999), sampled.get(sampled.size() - 1));
        assertTrue(sampled.contains(readings.get(137)));
        assertTrue(sampled.contains(readings.get(3611)));
        for (int i = 1; i < sampled.size(); i++) {
            assertTrue(sampled.get(i - 1).getCreatedAt().isBefore(sampled.get(i).getCreatedAt()));
        }
    }

    @Test
    void historyRejectsUnsupportedPeriods() {
        MeasurementController controller = new MeasurementController(null, null);
        assertThrows(ResponseStatusException.class, () -> controller.history(1L, 0));
        assertThrows(ResponseStatusException.class, () -> controller.history(1L, 8760));
    }
}
