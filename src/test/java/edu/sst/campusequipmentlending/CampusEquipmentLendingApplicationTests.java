package edu.sst.campusequipmentlending;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CampusEquipmentLendingApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullLab02WalkthroughAndEdgeCases() throws Exception {
        // 1. Create Media Lab Lending Desk (201)
        String createProfileJson = """
                {
                  "name": "Media Lab Lending Desk",
                  "email": "media-desk@example.test",
                  "summary": "Camera and audio equipment",
                  "tags": ["media"]
                }
                """;

        MvcResult profileResult = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProfileJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Media Lab Lending Desk"))
                .andExpect(jsonPath("$.email").value("media-desk@example.test"))
                .andExpect(jsonPath("$.summary").value("Camera and audio equipment"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("media")))
                .andReturn();

        long profileId = objectMapper.readTree(profileResult.getResponse().getContentAsString())
                .get("id").asLong();

        // Duplicate email -> 409 Conflict
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Duplicate Desk",
                                  "email": "MEDIA-DESK@example.test",
                                  "summary": "Other",
                                  "tags": ["audio"]
                                }
                                """))
                .andExpect(status().isConflict());

        // Invalid input -> 400 Bad Request
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "email": "not-an-email",
                                  "summary": "Summary",
                                  "tags": []
                                }
                                """))
                .andExpect(status().isBadRequest());

        // 2. Create Camera CAM-014 under that profile (201)
        String createListingJson = """
                {
                  "name": "Camera CAM-014",
                  "description": "Mirrorless camera kit with battery and bag",
                  "tags": ["camera"],
                  "ownerId": %d
                }
                """.formatted(profileId);

        MvcResult listingResult = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createListingJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Camera CAM-014"))
                .andExpect(jsonPath("$.ownerId").value(profileId))
                .andReturn();

        JsonNode listingNode = objectMapper.readTree(listingResult.getResponse().getContentAsString());
        long listingId = listingNode.get("id").asLong();

        // Create listing with unknown owner -> 404 Not Found
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Mic",
                                  "description": "Shotgun mic",
                                  "tags": ["audio"],
                                  "ownerId": 99999
                                }
                                """))
                .andExpect(status().isNotFound());

        // 3. Mixed-case tag search & no results
        mockMvc.perform(get("/api/profiles/search").param("tag", "MEDIA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(profileId));

        mockMvc.perform(get("/api/listings/search").param("tag", "CaMeRa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(listingId));

        mockMvc.perform(get("/api/listings/search").param("tag", "nonexistent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 4. Retrieve listing by owner & unknown owner
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Camera CAM-014"));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 99999))
                .andExpect(status().isNotFound());

        // 5. PUT replace & PATCH partial update with explicit null preserving existing fields
        mockMvc.perform(put("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Media Lab Desk",
                                  "email": "media-desk@example.test",
                                  "summary": "Cameras, lenses, and audio gear",
                                  "tags": ["media", "video"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Media Lab Desk"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("media", "video")));

        mockMvc.perform(patch("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Camera CAM-014 Pro",
                                  "description": null,
                                  "tags": null,
                                  "ownerId": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Camera CAM-014 Pro"))
                .andExpect(jsonPath("$.description").value("Mirrorless camera kit with battery and bag"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("camera")))
                .andExpect(jsonPath("$.ownerId").value(profileId));

        // 6. List and retrieve by ID, plus missing ID -> 404
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/listings/{id}", listingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Camera CAM-014 Pro"));

        mockMvc.perform(get("/api/profiles/{id}", 99999))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/{id}", 99999))
                .andExpect(status().isNotFound());
    }
}
