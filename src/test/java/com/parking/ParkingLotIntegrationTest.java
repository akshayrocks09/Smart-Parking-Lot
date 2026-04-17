package com.parking;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class ParkingLotIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    public void testFullParkingFlow() throws Exception {
        // 1. Check Initial Availability
        mockMvc.perform(get("/api/spots/availability"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.CAR").value(24));

        // 2. Entry for CAR
        String entryRequest = objectMapper.writeValueAsString(Map.of(
                "licensePlate", "MP09AB1234",
                "vehicleType", "CAR"
        ));

        mockMvc.perform(post("/api/park/entry")
                .contentType(MediaType.APPLICATION_JSON)
                .content(entryRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.licensePlate").value("MP09AB1234"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // 3. Check Availability after Entry
        mockMvc.perform(get("/api/spots/availability"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.CAR").value(23));

        // 4. Exit for CAR
        String exitRequest = objectMapper.writeValueAsString(Map.of(
                "licensePlate", "MP09AB1234"
        ));

        mockMvc.perform(post("/api/park/exit")
                .contentType(MediaType.APPLICATION_JSON)
                .content(exitRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.licensePlate").value("MP09AB1234"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.feeAmount").value(40.0)); // Base rate for CAR

        // 5. Check Availability after Exit
        mockMvc.perform(get("/api/spots/availability"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.CAR").value(24));
    }

    @Test
    public void testFullParkingLotScenario() throws Exception {
        // Attempt to park a BUS when lot is small (initialized with 6 spots in README)
        // We can simulate filling it up or just check invalid type
        
        String invalidRequest = objectMapper.writeValueAsString(Map.of(
                "licensePlate", "BUS-99",
                "vehicleType", "SPACESHIP"
        ));

        mockMvc.perform(post("/api/park/entry")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }
}
