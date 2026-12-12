package com.epam.eventhub.acceptance;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Renders every page with real data through the Thymeleaf templates. A property the template reads but the
 * model does not expose (for example registration.sessionStartsAt) only fails while rendering, so the
 * service-level tests cannot catch it.
 */
class PageRenderingTest extends EventHubIntegrationTestSupport {

    @Test
    void participantPagesRenderWithARegistration() throws Exception {
        MockHttpSession session = login(PARTICIPANT_EMAIL, DEMO_PASSWORD);
        long sessionId = publishedSessionId();
        long eventId = id("SELECT event_id FROM event_sessions WHERE id = ?", sessionId);
        String eventTitle = jdbc.queryForObject("SELECT title FROM events WHERE id = ?", String.class, eventId);

        mockMvc.perform(get("/events").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(eventTitle)));
        mockMvc.perform(get("/events/" + eventId).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(eventTitle)));

        mockMvc.perform(post("/sessions/" + sessionId + "/register").session(session))
                .andExpect(redirectedUrl("/events/" + eventId))
                .andExpect(flash().attributeExists("message"));

        mockMvc.perform(get("/profile/registrations").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(eventTitle)));
    }

    @Test
    void organizerPagesRenderForOwnedEventAndSession() throws Exception {
        MockHttpSession session = login(ORGANIZER_EMAIL, DEMO_PASSWORD);
        long participantId = id("SELECT id FROM users WHERE email = ?", PARTICIPANT_EMAIL);
        long sessionId = publishedSessionId();
        registrationService.register(sessionId, participantId);
        long draftId = id("SELECT id FROM events WHERE title = 'Spring MVC Practice'");

        mockMvc.perform(get("/organizer/events").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Spring MVC Practice")));
        mockMvc.perform(get("/organizer/events/create").session(session))
                .andExpect(status().isOk());
        mockMvc.perform(get("/organizer/events/" + draftId + "/edit").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Spring MVC Practice")));
        mockMvc.perform(get("/organizer/events/" + draftId + "/sessions/add").session(session))
                .andExpect(status().isOk());
        mockMvc.perform(get("/organizer/sessions/" + sessionId + "/participants").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(PARTICIPANT_EMAIL)));
    }

    @Test
    void categoryBarListsTheTopCategoriesAndLinksExistingOnes() throws Exception {
        jdbc.update("INSERT INTO categories (name) VALUES ('Conferences')");
        Long conferencesId = jdbc.queryForObject(
                "SELECT id FROM categories WHERE name = 'Conferences'", Long.class);

        String html = mockMvc.perform(get("/events"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        int last = -1;
        for (String name : new String[]{"Conferences", "Exhibitions", "Forums", "Offline",
                "Online", "Blog", "Catering", "Venue Directory"}) {
            int position = html.indexOf(">" + name + "</a>");
            org.junit.jupiter.api.Assertions.assertTrue(position > last, name + " missing or out of order");
            last = position;
        }

        mockMvc.perform(get("/events").param("categoryId", conferencesId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/events?categoryId=" + conferencesId + "\"")))
                .andExpect(content().string(containsString("category-link active\">Conferences</a>")))
                .andExpect(content().string(not(containsString("category-link active\">Forums</a>"))));

        MockHttpSession participant = login(PARTICIPANT_EMAIL, DEMO_PASSWORD);
        mockMvc.perform(get("/profile/registrations").session(participant))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Venue Directory")));
    }

    @Test
    void navigationShowsTheSignedInUserOnEveryPage() throws Exception {
        mockMvc.perform(get("/events"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Sign in")))
                .andExpect(content().string(containsString("Create account")));

        MockHttpSession participant = login(PARTICIPANT_EMAIL, DEMO_PASSWORD);
        String participantName = jdbc.queryForObject(
                "SELECT full_name FROM users WHERE email = ?", String.class, PARTICIPANT_EMAIL);
        for (String page : new String[]{"/events", "/profile/registrations"}) {
            mockMvc.perform(get(page).session(participant))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString(participantName)))
                    .andExpect(content().string(containsString("My registrations")))
                    .andExpect(content().string(not(containsString("Sign in"))))
                    .andExpect(content().string(not(containsString("Create account"))));
        }

        MockHttpSession organizer = login(ORGANIZER_EMAIL, DEMO_PASSWORD);
        for (String page : new String[]{"/events", "/organizer/events"}) {
            mockMvc.perform(get(page).session(organizer))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Organizer dashboard")))
                    .andExpect(content().string(not(containsString("Sign in"))));
        }
    }

    private long publishedSessionId() {
        return id("""
                SELECT s.id FROM event_sessions s
                JOIN events e ON e.id = s.event_id
                WHERE e.status = 'PUBLISHED'
                ORDER BY s.starts_at
                LIMIT 1
                """);
    }
}
