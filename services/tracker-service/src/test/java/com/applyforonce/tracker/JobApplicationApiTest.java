package com.applyforonce.tracker;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Runs the service through its HTTP API against a real PostgreSQL in Docker. */
@SpringBootTest(properties = "app.jwt.secret=dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQ=")
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
class JobApplicationApiTest {

    private static final String URL = "/api/v1/applications";

    @Autowired
    private MockMvc mvc;

    // A new user for each test, so tests cannot see each other's data.
    private final RequestPostProcessor me = user();

    @Test
    void newApplicationStartsAsSaved() throws Exception {
        String id = create("Acme");

        mvc.perform(get(URL + "/" + id).with(me))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.company").value("Acme"))
            .andExpect(jsonPath("$.status").value("SAVED"))
            .andExpect(jsonPath("$.history[*].status", contains("SAVED")));
    }

    @Test
    void statusChangesAreKeptInHistory() throws Exception {
        String id = create("Acme");

        assertThat(moveTo(id, "APPLIED")).isEqualTo(200);
        assertThat(moveTo(id, "INTERVIEW")).isEqualTo(200);

        mvc.perform(get(URL + "/" + id).with(me))
            .andExpect(jsonPath("$.history[*].status", contains("SAVED", "APPLIED", "INTERVIEW")));
    }

    @Test
    void impossibleStatusChangeIsRefused() throws Exception {
        String id = create("Acme");

        assertThat(moveTo(id, "OFFER")).isEqualTo(409);

        mvc.perform(get(URL + "/" + id).with(me)).andExpect(jsonPath("$.status").value("SAVED"));
    }

    @Test
    void listFiltersByStatusAndPages() throws Exception {
        create("One");
        create("Two");
        moveTo(create("Three"), "APPLIED");

        mvc.perform(get(URL + "?status=APPLIED").with(me))
            .andExpect(jsonPath("$.items[*].company", contains("Three")));
        mvc.perform(get(URL + "?size=2").with(me))
            .andExpect(jsonPath("$.items", hasSize(2)))
            .andExpect(jsonPath("$.items[0].company").value("Three"))
            .andExpect(jsonPath("$.totalItems").value(3));
    }

    @Test
    void updateAndDelete() throws Exception {
        String id = create("Acme");

        mvc.perform(json(put(URL + "/" + id), body("Acme India")).with(me))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.company").value("Acme India"));
        mvc.perform(delete(URL + "/" + id).with(me)).andExpect(status().isNoContent());
        mvc.perform(get(URL + "/" + id).with(me)).andExpect(status().isNotFound());
    }

    @Test
    void anotherUserCannotSeeOrChangeMyApplication() throws Exception {
        String id = create("Acme");
        RequestPostProcessor other = user();

        mvc.perform(get(URL + "/" + id).with(other)).andExpect(status().isNotFound());
        mvc.perform(delete(URL + "/" + id).with(other)).andExpect(status().isNotFound());
        mvc.perform(get(URL).with(other)).andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void invalidInputIsRefused() throws Exception {
        mvc.perform(json(post(URL), """
                {"company": " ", "jobTitle": "Java Developer", "jobUrl": "javascript:alert(1)"}""").with(me))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.validationErrors.company").exists())
            .andExpect(jsonPath("$.validationErrors.jobUrl").exists());
        mvc.perform(get(URL + "?status=UNKNOWN").with(me)).andExpect(status().isBadRequest());
        mvc.perform(get(URL + "?size=1000").with(me)).andExpect(status().isBadRequest());
    }

    @Test
    void requestWithoutTokenIsRefused() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
    }

    /** Ten identical requests at once: one wins, and the history has no duplicates. */
    @Test
    void parallelStatusChangesAreAppliedOnce() throws Exception {
        String id = create("Acme");
        CountDownLatch start = new CountDownLatch(1);

        try (ExecutorService pool = Executors.newFixedThreadPool(10)) {
            List<Future<Integer>> results = IntStream.range(0, 10)
                .mapToObj(i -> pool.submit(() -> {
                    start.await();
                    return moveTo(id, "APPLIED");
                }))
                .toList();
            start.countDown();

            int succeeded = 0;
            for (Future<Integer> result : results) {
                assertThat(result.get()).isIn(200, 409);
                if (result.get() == 200) {
                    succeeded++;
                }
            }
            assertThat(succeeded).isEqualTo(1);
        }

        mvc.perform(get(URL + "/" + id).with(me))
            .andExpect(jsonPath("$.history[*].status", contains("SAVED", "APPLIED")));
    }

    private static RequestPostProcessor user() {
        String userId = UUID.randomUUID().toString();
        return jwt().jwt(token -> token.subject(userId));
    }

    private String create(String company) throws Exception {
        String response = mvc.perform(json(post(URL), body(company)).with(me))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private int moveTo(String id, String status) throws Exception {
        return mvc.perform(json(patch(URL + "/" + id + "/status"), "{\"status\": \"" + status + "\"}").with(me))
            .andReturn().getResponse().getStatus();
    }

    private static String body(String company) {
        return """
            {"company": "%s", "jobTitle": "Java Developer", "jobUrl": "https://example.com/job"}""".formatted(company);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
