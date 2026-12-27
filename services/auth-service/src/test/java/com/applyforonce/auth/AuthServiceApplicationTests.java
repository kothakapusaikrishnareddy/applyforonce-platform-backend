package com.applyforonce.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.jwt.secret=dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQ=")
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
class AuthServiceApplicationTests {

    @Autowired
    private MockMvc mvc;

    @Test
    void registerThenLogin() throws Exception {
        register("login@example.com", "Secret@123").andExpect(status().isCreated());

        login("login@example.com", "Secret@123")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void wrongPasswordAndUnknownEmailGetTheSameReply() throws Exception {
        register("wrong@example.com", "Secret@123");

        login("wrong@example.com", "Other@123")
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Invalid email or password"));
        login("nobody@example.com", "Other@123")
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void invalidRegistrationIsBadRequest() throws Exception {
        register("not-an-email", "weak")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.validationErrors.email").exists());
    }

    private ResultActions register(String email, String password) throws Exception {
        return send("/api/v1/auth/register", """
            {"firstName": "Test", "lastName": "User", "email": "%s", "password": "%s"}"""
            .formatted(email, password));
    }

    private ResultActions login(String email, String password) throws Exception {
        return send("/api/v1/auth/login", """
            {"email": "%s", "password": "%s"}""".formatted(email, password));
    }

    private ResultActions send(String url, String body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
