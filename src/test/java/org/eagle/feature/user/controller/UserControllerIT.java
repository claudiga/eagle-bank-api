package org.eagle.feature.user.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import org.eagle.feature.user.entity.User;
import org.eagle.feature.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class UserControllerIT {

    private static final String VALID_PAYLOAD = """
            {
              "name": "Test User",
              "address": {
                "line1": "1 Main St",
                "town": "London",
                "county": "Greater London",
                "postcode": "SW1A 1AA"
              },
              "phoneNumber": "+447700900000",
              "email": "test@example.com",
              "password": "hunter2hunter2"
            }
            """;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @AfterEach
    void cleanUp() {
        // The H2 instance is shared across the test class (DB_CLOSE_DELAY=-1) and we don't
        // wrap tests in @Transactional because the duplicate-email scenario needs the first
        // insert visible across requests. Truncate between tests to keep them independent.
        userRepository.deleteAll();
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private String createUserAndReturnId() throws Exception {
        MvcResult r = mockMvc.perform(post("/v1/users").contentType(APPLICATION_JSON).content(VALID_PAYLOAD))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("id").asText();
    }

    private String loginAndReturnToken() throws Exception {
        String body = """
                {"email": "test@example.com", "password": "hunter2hunter2"}
                """;
        MvcResult r = mockMvc.perform(post("/v1/auth/login").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("token").asText();
    }

    // ── POST /v1/users ────────────────────────────────────────────────────────

    @Test
    void createUser_validPayload_returns201AndPersistsHashedPassword() throws Exception {
        mockMvc.perform(post("/v1/users").contentType(APPLICATION_JSON).content(VALID_PAYLOAD))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(matchesPattern("^usr-[A-Za-z0-9]{12}$")))
                .andExpect(jsonPath("$.name").value("Test User"))
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.phoneNumber").value("+447700900000"))
                .andExpect(jsonPath("$.address.line1").value("1 Main St"))
                .andExpect(jsonPath("$.address.town").value("London"))
                .andExpect(jsonPath("$.address.postcode").value("SW1A 1AA"))
                .andExpect(jsonPath("$.createdTimestamp").exists())
                .andExpect(jsonPath("$.updatedTimestamp").exists())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        Optional<User> stored = userRepository.findAll().stream().findFirst();
        assertThat(stored).isPresent();
        assertThat(stored.get().getPasswordHash()).isNotEqualTo("hunter2hunter2");
        assertThat(passwordEncoder.matches("hunter2hunter2", stored.get().getPasswordHash())).isTrue();
    }

    @Test
    void createUser_missingEmail_returns400WithEmailFieldError() throws Exception {
        String body = """
                {
                  "name": "Test User",
                  "address": {"line1":"X","town":"Y","county":"Z","postcode":"AA"},
                  "phoneNumber": "+447700900000",
                  "password": "hunter2hunter2"
                }
                """;
        mockMvc.perform(post("/v1/users").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Bad request"))
                .andExpect(jsonPath("$.details[?(@.field == 'email')]").exists());
    }

    @Test
    void createUser_malformedEmail_returns400WithEmailFieldError() throws Exception {
        String body = VALID_PAYLOAD.replace("test@example.com", "not-an-email");
        mockMvc.perform(post("/v1/users").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Bad request"))
                .andExpect(jsonPath("$.details[?(@.field == 'email')]").exists());
    }

    @Test
    void createUser_invalidPhone_returns400WithPhoneFieldError() throws Exception {
        String body = VALID_PAYLOAD.replace("+447700900000", "07700900000");
        mockMvc.perform(post("/v1/users").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Bad request"))
                .andExpect(jsonPath("$.details[?(@.field == 'phoneNumber')]").exists());
    }

    @Test
    void createUser_shortPassword_returns400WithPasswordFieldError() throws Exception {
        String body = VALID_PAYLOAD.replace("hunter2hunter2", "short");
        mockMvc.perform(post("/v1/users").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Bad request"))
                .andExpect(jsonPath("$.details[?(@.field == 'password')]").exists());
    }

    @Test
    void createUser_duplicateEmail_returns400WithEmptyDetailsAndNoEmailReferenceInResponse() throws Exception {
        mockMvc.perform(post("/v1/users").contentType(APPLICATION_JSON).content(VALID_PAYLOAD))
                .andExpect(status().isCreated());

        MvcResult result = mockMvc.perform(post("/v1/users").contentType(APPLICATION_JSON).content(VALID_PAYLOAD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Bad request"))
                .andExpect(jsonPath("$.details").isEmpty())
                .andReturn();

        // Anti-enumeration: the response body carries no signal that "email" was the cause.
        String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody).doesNotContain("email");
    }

    // ── GET /v1/users/{userId} ────────────────────────────────────────────────

    @Test
    void getUser_validToken_returns200WithUserDetails() throws Exception {
        String userId = createUserAndReturnId();
        String token = loginAndReturnToken();

        mockMvc.perform(get("/v1/users/{userId}", userId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId))
                .andExpect(jsonPath("$.name").value("Test User"))
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void getUser_noToken_returns401() throws Exception {
        String userId = createUserAndReturnId();

        mockMvc.perform(get("/v1/users/{userId}", userId))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Unauthorized"));
    }

    @Test
    void getUser_anotherUsersId_returns403() throws Exception {
        // Create first user and get a token
        mockMvc.perform(post("/v1/users").contentType(APPLICATION_JSON).content(VALID_PAYLOAD))
                .andExpect(status().isCreated());
        String token = loginAndReturnToken();

        // Create a second user
        String secondUserPayload = VALID_PAYLOAD
                .replace("test@example.com", "other@example.com");
        MvcResult r = mockMvc.perform(post("/v1/users").contentType(APPLICATION_JSON).content(secondUserPayload))
                .andExpect(status().isCreated())
                .andReturn();
        String otherUserId = objectMapper.readTree(r.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/v1/users/{userId}", otherUserId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    // ── PATCH /v1/users/{userId} ──────────────────────────────────────────────

    @Test
    void updateUser_validToken_updatesNameAndReturns200() throws Exception {
        String userId = createUserAndReturnId();
        String token = loginAndReturnToken();

        String patch = """
                {"name": "Updated Name"}
                """;
        mockMvc.perform(patch("/v1/users/{userId}", userId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content(patch))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Name"))
                .andExpect(jsonPath("$.email").value("test@example.com"));
    }

    @Test
    void updateUser_invalidPhone_returns400() throws Exception {
        String userId = createUserAndReturnId();
        String token = loginAndReturnToken();

        String patch = """
                {"phoneNumber": "07700900000"}
                """;
        mockMvc.perform(patch("/v1/users/{userId}", userId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content(patch))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[?(@.field == 'phoneNumber')]").exists());
    }

    @Test
    void updateUser_noToken_returns401() throws Exception {
        String userId = createUserAndReturnId();

        mockMvc.perform(patch("/v1/users/{userId}", userId)
                        .contentType(APPLICATION_JSON)
                        .content("{\"name\": \"x\"}"))
                .andExpect(status().isUnauthorized());
    }

    // ── DELETE /v1/users/{userId} ─────────────────────────────────────────────

    @Test
    void deleteUser_validToken_returns204AndUserIsGone() throws Exception {
        String userId = createUserAndReturnId();
        String token = loginAndReturnToken();

        mockMvc.perform(delete("/v1/users/{userId}", userId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        assertThat(userRepository.findByUserId(userId)).isEmpty();
    }

    @Test
    void deleteUser_noToken_returns401() throws Exception {
        String userId = createUserAndReturnId();

        mockMvc.perform(delete("/v1/users/{userId}", userId))
                .andExpect(status().isUnauthorized());
    }
}
