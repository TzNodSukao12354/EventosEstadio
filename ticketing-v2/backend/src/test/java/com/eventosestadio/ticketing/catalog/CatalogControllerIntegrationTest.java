package com.eventosestadio.ticketing.catalog;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.Map;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(roles = "ADMIN")
    void onlyPublishesConfiguredEventsToThePublicCatalog() throws Exception {
        MvcResult venueResult = mockMvc.perform(post("/api/admin/venues")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Estadio de prueba",
                                "address", "Av. Central 100",
                                "city", "Lima",
                                "type", "Estadio",
                                "capacity", 12000))))
                .andExpect(status().isCreated())
                .andReturn();
        long venueId = objectMapper.readTree(venueResult.getResponse().getContentAsString())
                .get("id").asLong();

        MvcResult zoneResult = mockMvc.perform(post("/api/admin/venues/{venueId}/zones", venueId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Tribuna norte",
                                "color", "#176B58",
                                "capacity", 5000))))
                .andExpect(status().isOk())
                .andReturn();
        long venueZoneId = objectMapper.readTree(zoneResult.getResponse().getContentAsString())
                .get("zones").get(0).get("id").asLong();

        MvcResult eventResult = mockMvc.perform(post("/api/admin/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Partido de prueba",
                                "description", "Evento creado para validar el catálogo.",
                                "startsAt", LocalDateTime.now().plusDays(20).withNano(0).toString(),
                                "venueId", venueId))))
                .andExpect(status().isCreated())
                .andReturn();
        long eventId = objectMapper.readTree(eventResult.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(patch("/api/admin/events/{eventId}/publish", eventId))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(0)));

        mockMvc.perform(post("/api/admin/events/{eventId}/zones", eventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "venueZoneId", venueZoneId,
                                "price", 25.50,
                                "capacity", 5001))))
                .andExpect(status().isBadRequest());

        MvcResult eventZoneResult = mockMvc.perform(post("/api/admin/events/{eventId}/zones", eventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "venueZoneId", venueZoneId,
                                "price", 25.50,
                                "capacity", 4500))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zones.length()", is(1)))
                .andReturn();
        long eventZoneId = objectMapper.readTree(eventZoneResult.getResponse().getContentAsString())
                .get("zones").get(0).get("id").asLong();

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/admin/events/{eventId}/zones/{eventZoneId}", eventId, eventZoneId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zones.length()", is(0)));

        eventZoneResult = mockMvc.perform(post("/api/admin/events/{eventId}/zones", eventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "venueZoneId", venueZoneId,
                                "price", 25.50,
                                "capacity", 4500))))
                .andExpect(status().isOk())
                .andReturn();
        eventZoneId = objectMapper.readTree(eventZoneResult.getResponse().getContentAsString())
                .get("zones").get(0).get("id").asLong();

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/api/admin/events/{eventId}/zones/{eventZoneId}", eventId, eventZoneId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "price", 30.50,
                                "capacity", 4000))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zones[0].capacity", is(4000)));

        mockMvc.perform(patch("/api/admin/events/{eventId}/publish", eventId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PUBLISHED")));

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(1)))
                .andExpect(jsonPath("$[0].zones[0].name", is("Tribuna norte")))
                .andExpect(jsonPath("$[0].zones[0].price", is(30.5)))
                .andExpect(jsonPath("$[0].zones[0].capacity", is(4000)));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/api/admin/events/{eventId}/zones/{eventZoneId}", eventId, eventZoneId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "price", 35.0,
                                "capacity", 3500))))
                .andExpect(status().isConflict());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/admin/events/{eventId}/zones/{eventZoneId}", eventId, eventZoneId))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "BUYER")
    void buyerCannotCreateVenue() throws Exception {
        mockMvc.perform(post("/api/admin/venues")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "No autorizado",
                                "address", "Dirección",
                                "city", "Lima",
                                "capacity", 100))))
                .andExpect(status().isForbidden());
    }
}
