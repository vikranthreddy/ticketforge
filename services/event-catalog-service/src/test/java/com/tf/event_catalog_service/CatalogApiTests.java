package com.tf.event_catalog_service;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
class CatalogApiTests {

    private static final RequestPostProcessor ORGANIZER = user("organizer", "ORGANIZER");
    private static final RequestPostProcessor OTHER_ORGANIZER = user("rival", "ORGANIZER");
    private static final RequestPostProcessor CUSTOMER = user("customer", "CUSTOMER");
    private static final RequestPostProcessor ADMIN = user("admin", "ADMIN");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private String venueId;

    @BeforeEach
    void cleanDatabaseWithOneVenue() throws Exception {
        jdbc.update("DELETE FROM events");
        jdbc.update("DELETE FROM venues");
        venueId = idFrom(mvc.perform(json(post("/api/venues"), venueJson(500)).with(ADMIN))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    // --- Lifecycle and visibility ---

    @Test
    void draftIsHiddenUntilPublishedAndAgainAfterCancelling() throws Exception {
        String id = createEvent("Neon Nights");
        mvc.perform(get("/api/events/" + id)).andExpect(status().isNotFound());
        mvc.perform(get("/api/events")).andExpect(jsonPath("$.page.totalElements").value(0));

        mvc.perform(post("/api/events/" + id + "/publish").with(ORGANIZER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.version").value(1));
        mvc.perform(get("/api/events/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.venue.name").value("Test Hall"))
                .andExpect(jsonPath("$.organizerId").doesNotExist());
        mvc.perform(get("/api/events")).andExpect(jsonPath("$.page.totalElements").value(1));

        mvc.perform(post("/api/events/" + id + "/cancel").with(ORGANIZER)).andExpect(status().isOk());
        mvc.perform(get("/api/events/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void publishedEventCannotBePublishedAgainEditedOrDeleted() throws Exception {
        String id = createEvent("Neon Nights");
        mvc.perform(post("/api/events/" + id + "/publish").with(ORGANIZER)).andExpect(status().isOk());

        mvc.perform(post("/api/events/" + id + "/publish").with(ORGANIZER)).andExpect(status().isConflict());
        mvc.perform(json(put("/api/events/" + id), eventJson("New title", 1L)).with(ORGANIZER))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/events/" + id).with(ORGANIZER)).andExpect(status().isConflict());
    }

    @Test
    void finishedEventsAreNotListed() throws Exception {
        String id = createEvent("Old show");
        mvc.perform(post("/api/events/" + id + "/publish").with(ORGANIZER)).andExpect(status().isOk());
        jdbc.update("UPDATE events SET starts_at = now() - interval '2 days', ends_at = now() - interval '1 day'");

        mvc.perform(get("/api/events")).andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void updateWithAnOldVersionIsRejected() throws Exception {
        String id = createEvent("First title");
        mvc.perform(json(put("/api/events/" + id), eventJson("Second title", 0L)).with(ORGANIZER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.event.title").value("Second title"))
                .andExpect(jsonPath("$.version").value(1));

        mvc.perform(json(put("/api/events/" + id), eventJson("Stale title", 0L)).with(ORGANIZER))
                .andExpect(status().isConflict());
        mvc.perform(json(put("/api/events/" + id), eventJson("No version", null)).with(ORGANIZER))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/events/mine/" + id).with(ORGANIZER))
                .andExpect(jsonPath("$.event.title").value("Second title"));
    }

    // --- Roles and ownership ---

    @Test
    void writesNeedTheRightRole() throws Exception {
        mvc.perform(json(post("/api/events"), eventJson("X", null))).andExpect(status().isUnauthorized());
        mvc.perform(json(post("/api/events"), eventJson("X", null)).with(CUSTOMER)).andExpect(status().isForbidden());
        mvc.perform(get("/api/events/mine")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/events/mine").with(CUSTOMER)).andExpect(status().isForbidden());
        mvc.perform(json(post("/api/venues"), venueJson(10)).with(ORGANIZER)).andExpect(status().isForbidden());
    }

    @Test
    void organizersManageOnlyTheirOwnEventsAndAdminsManageAll() throws Exception {
        String id = createEvent("Mine");

        mvc.perform(get("/api/events/mine/" + id).with(OTHER_ORGANIZER)).andExpect(status().isNotFound());
        mvc.perform(json(put("/api/events/" + id), eventJson("Hijacked", 0L)).with(OTHER_ORGANIZER))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/events/" + id + "/publish").with(OTHER_ORGANIZER)).andExpect(status().isNotFound());
        mvc.perform(post("/api/events/" + id + "/cancel").with(OTHER_ORGANIZER)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/events/" + id).with(OTHER_ORGANIZER)).andExpect(status().isNotFound());
        mvc.perform(get("/api/events/mine").with(OTHER_ORGANIZER))
                .andExpect(jsonPath("$.page.totalElements").value(0));

        mvc.perform(delete("/api/events/" + id).with(ADMIN)).andExpect(status().isNoContent());
    }

    // --- Validation and errors ---

    @Test
    void invalidInputReturnsProblemJsonWithTheFailingFields() throws Exception {
        mvc.perform(json(post("/api/events"), "{\"title\": \"\"}").with(ORGANIZER))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.venueId").exists())
                .andExpect(jsonPath("$.errors.startsAt").exists());

        Instant start = Instant.now().plus(30, ChronoUnit.DAYS);
        mvc.perform(json(post("/api/events"), eventJson(venueId, "Backwards", start, start.minusSeconds(60), null))
                .with(ORGANIZER)).andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/events"),
                eventJson(UUID.randomUUID().toString(), "No venue", start, start.plusSeconds(60), null))
                .with(ORGANIZER)).andExpect(status().isBadRequest());

        mvc.perform(get("/api/events?size=5000")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/events/not-a-uuid")).andExpect(status().isBadRequest());
    }

    @Test
    void venueUsedByAnEventCannotBeDeleted() throws Exception {
        String eventId = createEvent("Uses the venue");
        mvc.perform(delete("/api/venues/" + venueId).with(ADMIN)).andExpect(status().isConflict());

        mvc.perform(delete("/api/events/" + eventId).with(ORGANIZER)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/venues/" + venueId).with(ADMIN)).andExpect(status().isNoContent());
        mvc.perform(get("/api/venues/" + venueId)).andExpect(status().isNotFound());
    }

    @Test
    void venueCanBeUpdated() throws Exception {
        mvc.perform(json(put("/api/venues/" + venueId), venueJson(750)).with(ADMIN))
                .andExpect(status().isOk()).andExpect(jsonPath("$.capacity").value(750));
        mvc.perform(get("/api/venues/" + venueId)).andExpect(jsonPath("$.capacity").value(750));
        mvc.perform(json(put("/api/venues/" + venueId), venueJson(0)).with(ADMIN)).andExpect(status().isBadRequest());
    }

    // --- Correlation IDs ---

    @Test
    void correlationIdIsReusedWhenValidAndReplacedWhenNot() throws Exception {
        mvc.perform(get("/api/events").header("X-Correlation-Id", "from-gateway-001"))
                .andExpect(header().string("X-Correlation-Id", "from-gateway-001"));
        mvc.perform(get("/api/events").header("X-Correlation-Id", "bad id with spaces"))
                .andExpect(header().string("X-Correlation-Id", matchesPattern("[0-9a-f-]{36}")));
        mvc.perform(get("/api/events/mine")).andExpect(status().isUnauthorized())
                .andExpect(header().exists("X-Correlation-Id"));
    }

    // --- Helpers ---

    private static RequestPostProcessor user(String subject, String role) {
        return jwt().jwt(token -> token.subject(subject)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private String createEvent(String title) throws Exception {
        return idFrom(mvc.perform(json(post("/api/events"), eventJson(title, null)).with(ORGANIZER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.organizerId").value("organizer"))
                .andReturn().getResponse().getContentAsString(), "$.event.id");
    }

    private String eventJson(String title, Long version) {
        Instant start = Instant.now().plus(30, ChronoUnit.DAYS);
        return eventJson(venueId, title, start, start.plus(3, ChronoUnit.HOURS), version);
    }

    private static String eventJson(String venueId, String title, Instant start, Instant end, Long version) {
        return """
                {"venueId": "%s", "title": "%s", "startsAt": "%s", "endsAt": "%s", "version": %s}
                """.formatted(venueId, title, start, end, version);
    }

    private static String venueJson(int capacity) {
        return """
                {"name": "Test Hall", "address": "1 Test St", "city": "Austin", "capacity": %d}
                """.formatted(capacity);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String idFrom(String body, String path) {
        return JsonPath.read(body, path);
    }
}
