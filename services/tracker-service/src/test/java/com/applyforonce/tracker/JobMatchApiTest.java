package com.applyforonce.tracker;

import java.util.List;
import java.util.UUID;

import com.applyforonce.tracker.ai.JobMatcher;
import com.applyforonce.tracker.ai.JobMatcherException;
import com.applyforonce.tracker.ai.MatchResult;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.hamcrest.Matchers.contains;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The AI is replaced by a mock, so these tests are free and always give the same result. */
@SpringBootTest(properties = "app.jwt.secret=dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQ=")
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
class JobMatchApiTest {

    private static final MatchResult RESULT = new MatchResult(72, "Good fit.",
        List.of("Java", "Spring Boot"), List.of("Kafka"), List.of("Describe your API work first"));

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private JobMatcher jobMatcher;

    private final RequestPostProcessor me = user();

    @Test
    void matchIsReturnedAndSaved() throws Exception {
        saveResume();
        String id = createApplication("Java and Kafka");
        when(jobMatcher.match("Java, Spring Boot", "Java Developer", "Java and Kafka")).thenReturn(RESULT);

        mvc.perform(post("/api/v1/applications/{id}/match", id).with(me))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.score").value(72));
        mvc.perform(get("/api/v1/applications/{id}/match", id).with(me))
            .andExpect(jsonPath("$.missingSkills", contains("Kafka")));
        // A second match replaces the first one.
        mvc.perform(post("/api/v1/applications/{id}/match", id).with(me)).andExpect(status().isOk());
    }

    @Test
    void missingResumeOrDescriptionCostsNothing() throws Exception {
        String id = createApplication("Java");
        mvc.perform(get("/api/v1/resume").with(me)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/applications/{id}/match", id).with(me)).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/applications/{id}/match", id).with(me))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Save your resume first"));

        saveResume();
        String noDescription = createApplication("");
        mvc.perform(post("/api/v1/applications/{id}/match", noDescription).with(me))
            .andExpect(status().isConflict());
        verifyNoInteractions(jobMatcher);
    }

    @Test
    void anotherUserCannotMatchMyApplication() throws Exception {
        String id = createApplication("Java");
        mvc.perform(post("/api/v1/applications/{id}/match", id).with(user())).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/applications/{id}/match", id).with(user())).andExpect(status().isNotFound());
        verifyNoInteractions(jobMatcher);
    }

    @Test
    void aiFailureIsReported() throws Exception {
        saveResume();
        String id = createApplication("Java");
        when(jobMatcher.match(any(), any(), any()))
            .thenThrow(new JobMatcherException(HttpStatus.BAD_GATEWAY, "AI matching failed. Try again", null));

        mvc.perform(post("/api/v1/applications/{id}/match", id).with(me)).andExpect(status().isBadGateway());
    }

    private static RequestPostProcessor user() {
        String userId = UUID.randomUUID().toString();
        return jwt().jwt(token -> token.subject(userId));
    }

    private void saveResume() throws Exception {
        mvc.perform(put("/api/v1/resume").with(me).contentType(MediaType.APPLICATION_JSON)
            .content("{\"content\": \"Java, Spring Boot\"}")).andExpect(status().isOk());
    }

    private String createApplication(String description) throws Exception {
        String response = mvc.perform(post("/api/v1/applications").with(me)
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"company": "Acme", "jobTitle": "Java Developer", "jobDescription": "%s"}"""
                    .formatted(description)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }
}
