package com.example.demo;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(StationController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = {
        "radiation.auth.admin-token=long-admin-token-1234",
        "radiation.auth.device-tokens=1:long-device-token-1234"
})
class StationCoordinatesApiTest {
    @Autowired MockMvc mvc;
    @MockitoBean StationRepository repository;

    private static final String BODY = """
            {"latitude":56.950000,"longitude":24.100000}
            """;

    @Test
    void updateRequiresAdminToken() throws Exception {
        mvc.perform(patch("/api/stations/1/coordinates")
                .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/stations/1/coordinates")
                .header("Authorization", "Bearer long-device-token-1234")
                .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        verifyNoInteractions(repository);
    }

    @Test
    void adminCanAddCoordinatesWithoutReplacingStation() throws Exception {
        Station station = new Station();
        station.setName("Pi Emulator Test Station");
        when(repository.findById(1L)).thenReturn(Optional.of(station));
        when(repository.save(any(Station.class))).thenAnswer(call -> call.getArgument(0));

        mvc.perform(patch("/api/stations/1/coordinates")
                .header("Authorization", "Bearer long-admin-token-1234")
                .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Pi Emulator Test Station"))
                .andExpect(jsonPath("$.latitude").value(56.95))
                .andExpect(jsonPath("$.longitude").value(24.1));
        verify(repository).save(station);
        org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("56.950000"), station.getLatitude());
    }

    @Test
    void invalidCoordinatePairIsRejected() throws Exception {
        mvc.perform(patch("/api/stations/1/coordinates")
                .header("Authorization", "Bearer long-admin-token-1234")
                .contentType(MediaType.APPLICATION_JSON).content("{\"latitude\":56.95}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(repository);
    }
}
