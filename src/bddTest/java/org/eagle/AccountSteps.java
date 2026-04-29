package org.eagle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.RequestBuilder;

@RequiredArgsConstructor
public class AccountSteps {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final MockMvc mockMvc;
    private final ScenarioContext ctx;
    private final UserSteps userSteps;

    // ── Given ────────────────────────────────────────────────────────────────

    @Given("the user has a bank account")
    public void userHasBankAccount() throws Exception {
        ctx.accountNumber = createAccount(ctx.token);
    }

    @Given("another authenticated user has a bank account")
    public void anotherUserHasBankAccount() throws Exception {
        String mainToken = ctx.token;
        String mainUserId = ctx.userId;
        String otherEmail = "bdd-other-" + UUID.randomUUID() + "@test.com";
        userSteps.createAndLogin(otherEmail);
        ctx.otherToken = ctx.token;
        ctx.otherAccountNumber = createAccount(ctx.otherToken);
        ctx.token = mainToken;
        ctx.userId = mainUserId;
    }

    // ── When ─────────────────────────────────────────────────────────────────

    @When("the user creates a bank account with all the required data")
    public void createAccountValid() throws Exception {
        perform(post("/v1/accounts")
                .header("Authorization", "Bearer " + ctx.token)
                .contentType(APPLICATION_JSON)
                .content("{\"name\":\"My Account\",\"accountType\":\"personal\"}"));
    }

    @When("the user creates a bank account with required data missing")
    public void createAccountMissingData() throws Exception {
        perform(post("/v1/accounts")
                .header("Authorization", "Bearer " + ctx.token)
                .contentType(APPLICATION_JSON)
                .content("{\"accountType\":\"personal\"}"));
    }

    @When("the user lists their bank accounts")
    public void listAccounts() throws Exception {
        perform(get("/v1/accounts")
                .header("Authorization", "Bearer " + ctx.token));
    }

    @When("the user fetches their bank account")
    public void fetchOwnAccount() throws Exception {
        perform(get("/v1/accounts/{an}", ctx.accountNumber)
                .header("Authorization", "Bearer " + ctx.token));
    }

    @When("the user fetches the other user's bank account")
    public void fetchOtherAccount() throws Exception {
        perform(get("/v1/accounts/{an}", ctx.otherAccountNumber)
                .header("Authorization", "Bearer " + ctx.token));
    }

    @When("the user fetches a non-existent bank account")
    public void fetchNonExistentAccount() throws Exception {
        perform(get("/v1/accounts/01000000")
                .header("Authorization", "Bearer " + ctx.token));
    }

    @When("the user deletes their bank account")
    public void deleteAccount() throws Exception {
        perform(delete("/v1/accounts/{an}", ctx.accountNumber)
                .header("Authorization", "Bearer " + ctx.token));
    }

    @When("the user updates their bank account")
    public void updateOwnAccount() throws Exception {
        perform(patch("/v1/accounts/{an}", ctx.accountNumber)
                .header("Authorization", "Bearer " + ctx.token)
                .contentType(APPLICATION_JSON)
                .content("{\"name\":\"Updated Account\"}"));
    }

    @When("the user updates the other user's bank account")
    public void updateOtherAccount() throws Exception {
        perform(patch("/v1/accounts/{an}", ctx.otherAccountNumber)
                .header("Authorization", "Bearer " + ctx.token)
                .contentType(APPLICATION_JSON)
                .content("{\"name\":\"Hacked\"}"));
    }

    @When("the user updates a non-existent bank account")
    public void updateNonExistentAccount() throws Exception {
        perform(patch("/v1/accounts/01000000")
                .header("Authorization", "Bearer " + ctx.token)
                .contentType(APPLICATION_JSON)
                .content("{\"name\":\"x\"}"));
    }

    @When("the user deletes the other user's bank account")
    public void deleteOtherAccount() throws Exception {
        perform(delete("/v1/accounts/{an}", ctx.otherAccountNumber)
                .header("Authorization", "Bearer " + ctx.token));
    }

    @When("the user deletes a non-existent bank account")
    public void deleteNonExistentAccount() throws Exception {
        perform(delete("/v1/accounts/01000000")
                .header("Authorization", "Bearer " + ctx.token));
    }

    // ── Then ─────────────────────────────────────────────────────────────────

    @Then("a new bank account is created and the account details are returned")
    public void accountCreated() throws Exception {
        assertThat(ctx.lastStatus).isEqualTo(201);
        assertThat(objectMapper.readTree(ctx.lastResponseBody).get("accountNumber").asText())
                .matches("^01\\d{6}$");
    }

    @Then("all bank accounts associated with their userId are returned")
    public void accountsListed() throws Exception {
        assertThat(ctx.lastStatus).isEqualTo(200);
        assertThat(objectMapper.readTree(ctx.lastResponseBody).get("accounts").size()).isGreaterThan(0);
    }

    @Then("the system fetches the bank account details")
    public void accountFetched() throws Exception {
        assertThat(ctx.lastStatus).isEqualTo(200);
        assertThat(objectMapper.readTree(ctx.lastResponseBody).get("accountNumber").asText())
                .isEqualTo(ctx.accountNumber);
    }

    @Then("the bank account is deleted")
    public void accountDeleted() {
        assertThat(ctx.lastStatus).isEqualTo(204);
    }

    @Then("the bank account is updated")
    public void accountUpdated() throws Exception {
        assertThat(ctx.lastStatus).isEqualTo(200);
        assertThat(objectMapper.readTree(ctx.lastResponseBody).get("name").asText())
                .isEqualTo("Updated Account");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    String createAccount(String token) throws Exception {
        MvcResult r = mockMvc.perform(post("/v1/accounts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content("{\"name\":\"My Account\",\"accountType\":\"personal\"}"))
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("accountNumber").asText();
    }

    private void perform(RequestBuilder request) throws Exception {
        MvcResult result = mockMvc.perform(request).andReturn();
        ctx.lastStatus = result.getResponse().getStatus();
        ctx.lastResponseBody = result.getResponse().getContentAsString();
    }
}
