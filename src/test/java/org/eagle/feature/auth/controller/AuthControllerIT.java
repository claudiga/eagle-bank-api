package org.eagle.feature.auth.controller;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.eagle.feature.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerIT {

    private static final String CREATE_USER_PAYLOAD = """
            {
              "name": "Test User",
              "address": {
                "line1": "1 Main St",
                "town": "London",
                "county": "Greater London",
                "postcode": "SW1A 1AA"
              },
              "phoneNumber": "+447700900000",
              "email": "auth-test@example.com",
              "password": "hunter2hunter2"
            }
            """;

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;

    @BeforeEach
    void createUser() throws Exception {
        mockMvc.perform(post("/v1/users").contentType(APPLICATION_JSON).content(CREATE_USER_PAYLOAD))
                .andExpect(status().isCreated());
    }

    @AfterEach
    void cleanUp() {
        userRepository.deleteAll();
    }

    @Test
    void login_validCredentials_returns200WithToken() throws Exception {
        String body = """
                {"email": "auth-test@example.com", "password": "hunter2hunter2"}
                """;
        mockMvc.perform(post("/v1/auth/login").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void login_wrongPassword_returns401() throws Exception {
        String body = """
                {"email": "auth-test@example.com", "password": "wrongpassword"}
                """;
        mockMvc.perform(post("/v1/auth/login").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Unauthorized"));
    }

    @Test
    void login_unknownEmail_returns401() throws Exception {
        String body = """
                {"email": "nobody@example.com", "password": "hunter2hunter2"}
                """;
        mockMvc.perform(post("/v1/auth/login").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Unauthorized"));
    }
}
