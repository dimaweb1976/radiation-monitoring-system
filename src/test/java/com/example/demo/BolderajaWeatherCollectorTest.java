package com.example.demo;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BolderajaWeatherCollectorTest {
    private final ObjectMapper json = new ObjectMapper();
    private final Instant now = Instant.parse("2026-12-15T14:49:00Z");

    @Test
    void acceptsFreshUtcCelsiusIncludingNegativeValues() throws Exception {
        String body = """
                {"current":{"time":"2026-12-15T14:45","temperature_2m":-1.0},
                 "current_units":{"temperature_2m":"°C"}}
                """;
        var reading = BolderajaWeatherCollector.parseCurrent(body, now, json);
        assertEquals(Instant.parse("2026-12-15T14:45:00Z"), reading.time());
        assertEquals(new BigDecimal("-1.0"), reading.temperature());
    }

    @Test
    void rejectsStaleAndNonCelsiusWeather() {
        String stale = """
                {"current":{"time":"2026-12-15T14:00","temperature_2m":1.0},
                 "current_units":{"temperature_2m":"°C"}}
                """;
        String fahrenheit = stale.replace("14:00", "14:45").replace("°C", "°F");
        assertThrows(IOException.class, () -> BolderajaWeatherCollector.parseCurrent(stale, now, json));
        assertThrows(IOException.class, () -> BolderajaWeatherCollector.parseCurrent(fahrenheit, now, json));
    }
}
