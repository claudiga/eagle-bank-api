package org.eagle;


import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.eagle.feature.account.repository.AccountRepository;
import org.eagle.feature.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@RequiredArgsConstructor
class AccountControllerIT {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final MockMvc mockMvc;
    private final UserRepository userRepository;
    private final AccountRepository accountRepository;

    @AfterEach
    void cleanUp() {
        accountRepository.deleteAll();
        userRepository.deleteAll();
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private String createUserAndLogin(String email) throws Exception {
        String userPayload = """
                {
                  "name": "Test User",
                  "address": {"line1":"1 Main St","town":"London","county":"Greater London","postcode":"SW1A 1AA"},
                  "phoneNumber": "+447700900000",
                  "email": "%s",
                  "password": "hunter2hunter2"
                }
                """.formatted(email);
        mockMvc.perform(post("/v1/users").contentType(APPLICATION_JSON).content(userPayload))
                .andExpect(status().isCreated());

        String loginPayload = """
                {"email": "%s", "password": "hunter2hunter2"}
                """.formatted(email);
        MvcResult r = mockMvc.perform(post("/v1/auth/login").contentType(APPLICATION_JSON).content(loginPayload))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("token").asText();
    }

    private String createAccount(String token, String name) throws Exception {
        String payload = """
                {"name": "%s", "accountType": "personal"}
                """.formatted(name);
        MvcResult r = mockMvc.perform(post("/v1/accounts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("accountNumber").asText();
    }

    // ── POST /v1/accounts ─────────────────────────────────────────────────────

    @Test
    void createAccount_validToken_returns201WithCorrectShape() throws Exception {
        String token = createUserAndLogin("acc-create@example.com");

        mockMvc.perform(post("/v1/accounts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"name": "My Account", "accountType": "personal"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountNumber").value(matchesPattern("^01\\d{6}$")))
                .andExpect(jsonPath("$.name").value("My Account"))
                .andExpect(jsonPath("$.accountType").value("personal"))
                .andExpect(jsonPath("$.balance").value(0.0))
                .andExpect(jsonPath("$.sortCode").value("10-10-10"))
                .andExpect(jsonPath("$.currency").value("GBP"))
                .andExpect(jsonPath("$.createdTimestamp").exists())
                .andExpect(jsonPath("$.updatedTimestamp").exists())
                .andExpect(jsonPath("$.id").doesNotExist());
    }

    @Test
    void createAccount_missingName_returns400WithNameFieldError() throws Exception {
        String token = createUserAndLogin("acc-missing@example.com");

        mockMvc.perform(post("/v1/accounts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"accountType": "personal"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Bad request"))
                .andExpect(jsonPath("$.details[?(@.field == 'name')]").exists());
    }

    @Test
    void createAccount_noToken_returns401() throws Exception {
        mockMvc.perform(post("/v1/accounts")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"name": "My Account", "accountType": "personal"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    // ── GET /v1/accounts ──────────────────────────────────────────────────────

    @Test
    void listAccounts_emptyForNewUser_returnsEmptyArray() throws Exception {
        String token = createUserAndLogin("acc-empty@example.com");

        mockMvc.perform(get("/v1/accounts").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accounts").isArray())
                .andExpect(jsonPath("$.accounts", hasSize(0)));
    }

    @Test
    void listAccounts_afterCreate_containsCreatedAccount() throws Exception {
        String token = createUserAndLogin("acc-list@example.com");
        String accountNumber = createAccount(token, "Savings");

        mockMvc.perform(get("/v1/accounts").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accounts", hasSize(1)))
                .andExpect(jsonPath("$.accounts[0].accountNumber").value(accountNumber))
                .andExpect(jsonPath("$.accounts[0].name").value("Savings"));
    }

    // ── GET /v1/accounts/{accountNumber} ──────────────────────────────────────

    @Test
    void getAccount_validToken_returns200() throws Exception {
        String token = createUserAndLogin("acc-get@example.com");
        String accountNumber = createAccount(token, "Current");

        mockMvc.perform(get("/v1/accounts/{accountNumber}", accountNumber)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(accountNumber))
                .andExpect(jsonPath("$.name").value("Current"));
    }

    @Test
    void getAccount_notFound_returns404() throws Exception {
        String token = createUserAndLogin("acc-notfound@example.com");

        mockMvc.perform(get("/v1/accounts/01000000")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Account not found"));
    }

    @Test
    void getAccount_anotherUsersAccount_returns403() throws Exception {
        String tokenA = createUserAndLogin("acc-owner@example.com");
        String accountNumber = createAccount(tokenA, "Owner Account");

        String tokenB = createUserAndLogin("acc-intruder@example.com");
        mockMvc.perform(get("/v1/accounts/{accountNumber}", accountNumber)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isForbidden());
    }

    // ── PATCH /v1/accounts/{accountNumber} ────────────────────────────────────

    @Test
    void updateAccount_validToken_updatesName_returns200() throws Exception {
        String token = createUserAndLogin("acc-update@example.com");
        String accountNumber = createAccount(token, "Old Name");

        mockMvc.perform(patch("/v1/accounts/{accountNumber}", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"name": "New Name"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("New Name"))
                .andExpect(jsonPath("$.accountType").value("personal"));
    }

    @Test
    void updateAccount_noToken_returns401() throws Exception {
        mockMvc.perform(patch("/v1/accounts/01123456")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"name": "x"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    // ── DELETE /v1/accounts/{accountNumber} ───────────────────────────────────

    @Test
    void deleteAccount_validToken_returns204AndAccountGone() throws Exception {
        String token = createUserAndLogin("acc-delete@example.com");
        String accountNumber = createAccount(token, "To Delete");

        mockMvc.perform(delete("/v1/accounts/{accountNumber}", accountNumber)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        assertThat(accountRepository.findByAccountNumber(accountNumber)).isEmpty();
    }

    @Test
    void deleteAccount_noToken_returns401() throws Exception {
        mockMvc.perform(delete("/v1/accounts/01123456"))
                .andExpect(status().isUnauthorized());
    }
}
