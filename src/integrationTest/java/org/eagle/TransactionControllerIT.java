package org.eagle;


import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.eagle.feature.account.repository.AccountRepository;
import org.eagle.feature.transaction.repository.TransactionRepository;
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
class TransactionControllerIT {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final MockMvc mockMvc;
    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    @AfterEach
    void cleanUp() {
        transactionRepository.deleteAll();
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
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("token").asText();
    }

    private String createAccount(String token) throws Exception {
        MvcResult r = mockMvc.perform(post("/v1/accounts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"name": "My Account", "accountType": "personal"}
                                """))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("accountNumber").asText();
    }

    private String deposit(String token, String accountNumber, String amount) throws Exception {
        MvcResult r = mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"amount": %s, "currency": "GBP", "type": "deposit"}
                                """.formatted(amount)))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("id").asText();
    }

    // ── POST /v1/accounts/{accountNumber}/transactions ────────────────────────

    @Test
    void createTransaction_deposit_returns201AndUpdatesBalance() throws Exception {
        String token = createUserAndLogin("tx-deposit@example.com");
        String accountNumber = createAccount(token);

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"amount": 100.00, "currency": "GBP", "type": "deposit", "reference": "salary"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(matchesPattern("^tan-[A-Za-z0-9]{12}$")))
                .andExpect(jsonPath("$.amount").value(100.0))
                .andExpect(jsonPath("$.currency").value("GBP"))
                .andExpect(jsonPath("$.type").value("deposit"))
                .andExpect(jsonPath("$.reference").value("salary"))
                .andExpect(jsonPath("$.userId").value(matchesPattern("^usr-[A-Za-z0-9]{12}$")))
                .andExpect(jsonPath("$.createdTimestamp").exists());

        // Verify balance updated
        mockMvc.perform(get("/v1/accounts/{accountNumber}", accountNumber)
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.balance").value(100.0));
    }

    @Test
    void createTransaction_withdrawal_returnsUpdatedBalance() throws Exception {
        String token = createUserAndLogin("tx-withdraw@example.com");
        String accountNumber = createAccount(token);
        deposit(token, accountNumber, "200.00");

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"amount": 75.50, "currency": "GBP", "type": "withdrawal"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("withdrawal"));

        mockMvc.perform(get("/v1/accounts/{accountNumber}", accountNumber)
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.balance").value(124.5));
    }

    @Test
    void createTransaction_insufficientFunds_returns422() throws Exception {
        String token = createUserAndLogin("tx-insufficient@example.com");
        String accountNumber = createAccount(token);

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"amount": 50.00, "currency": "GBP", "type": "withdrawal"}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Insufficient funds"));
    }

    @Test
    void createTransaction_missingAmount_returns400() throws Exception {
        String token = createUserAndLogin("tx-missing@example.com");
        String accountNumber = createAccount(token);

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"currency": "GBP", "type": "deposit"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[?(@.field == 'amount')]").exists());
    }

    @Test
    void createTransaction_accountNotFound_returns404() throws Exception {
        String token = createUserAndLogin("tx-noaccount@example.com");

        mockMvc.perform(post("/v1/accounts/01000000/transactions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"amount": 10.00, "currency": "GBP", "type": "deposit"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void createTransaction_noToken_returns401() throws Exception {
        mockMvc.perform(post("/v1/accounts/01123456/transactions")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"amount": 10.00, "currency": "GBP", "type": "deposit"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    // ── GET /v1/accounts/{accountNumber}/transactions ─────────────────────────

    @Test
    void listTransactions_emptyInitially_returnsEmptyArray() throws Exception {
        String token = createUserAndLogin("tx-list-empty@example.com");
        String accountNumber = createAccount(token);

        mockMvc.perform(get("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactions").isArray())
                .andExpect(jsonPath("$.transactions", hasSize(0)));
    }

    @Test
    void listTransactions_afterDeposit_returnsTransaction() throws Exception {
        String token = createUserAndLogin("tx-list@example.com");
        String accountNumber = createAccount(token);
        deposit(token, accountNumber, "50.00");

        mockMvc.perform(get("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactions", hasSize(1)))
                .andExpect(jsonPath("$.transactions[0].type").value("deposit"))
                .andExpect(jsonPath("$.transactions[0].amount").value(50.0));
    }

    // ── GET /v1/accounts/{accountNumber}/transactions/{transactionId} ─────────

    @Test
    void getTransaction_validId_returns200() throws Exception {
        String token = createUserAndLogin("tx-get@example.com");
        String accountNumber = createAccount(token);
        String transactionId = deposit(token, accountNumber, "99.00");

        mockMvc.perform(get("/v1/accounts/{accountNumber}/transactions/{transactionId}",
                        accountNumber, transactionId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(transactionId))
                .andExpect(jsonPath("$.amount").value(99.0));
    }

    @Test
    void getTransaction_notFound_returns404() throws Exception {
        String token = createUserAndLogin("tx-notfound@example.com");
        String accountNumber = createAccount(token);

        mockMvc.perform(get("/v1/accounts/{accountNumber}/transactions/tan-doesnotexist",
                        accountNumber)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Transaction not found"));
    }

    @Test
    void getTransaction_noToken_returns401() throws Exception {
        mockMvc.perform(get("/v1/accounts/01123456/transactions/tan-abc123def456"))
                .andExpect(status().isUnauthorized());
    }

    // ── User delete 409 guard ─────────────────────────────────────────────────

    @Test
    void deleteUser_withAccount_returns409() throws Exception {
        String token = createUserAndLogin("tx-del-user@example.com");
        createAccount(token);

        // The JWT subject is the userId — decode the payload section (no Hibernate session needed)
        String jwtPayload = token.split("\\.")[1];
        String decoded = new String(java.util.Base64.getUrlDecoder().decode(jwtPayload));
        String userId = objectMapper.readTree(decoded).get("sub").asText();

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/v1/users/{userId}", userId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").exists());
    }
}
