package org.eagle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import lombok.RequiredArgsConstructor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.RequestBuilder;

@RequiredArgsConstructor
public class TransactionSteps {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final MockMvc mockMvc;
    private final ScenarioContext ctx;

    // ── Given ────────────────────────────────────────────────────────────────

    @Given("the user has deposited {double} GBP")
    public void userHasDeposited(double amount) throws Exception {
        MvcResult r = mockMvc.perform(transactionRequest(ctx.token, ctx.accountNumber, amount, "deposit"))
                .andReturn();
        ctx.transactionId = objectMapper.readTree(r.getResponse().getContentAsString())
                .get("id").asText();
    }

    // ── When ─────────────────────────────────────────────────────────────────

    @When("the user deposits {double} GBP")
    public void depositMoney(double amount) throws Exception {
        perform(transactionRequest(ctx.token, ctx.accountNumber, amount, "deposit"));
    }

    @When("the user withdraws {double} GBP")
    public void withdrawMoney(double amount) throws Exception {
        perform(transactionRequest(ctx.token, ctx.accountNumber, amount, "withdrawal"));
    }

    @When("the user deposits into the other user's bank account")
    public void depositIntoOtherAccount() throws Exception {
        perform(transactionRequest(ctx.token, ctx.otherAccountNumber, 10.0, "deposit"));
    }

    @When("the user lists all transactions on their bank account")
    public void listTransactions() throws Exception {
        perform(get("/v1/accounts/{an}/transactions", ctx.accountNumber)
                .header("Authorization", "Bearer " + ctx.token));
    }

    @When("the user deposits into a non-existent bank account")
    public void depositNonExistentAccount() throws Exception {
        perform(transactionRequest(ctx.token, "01000000", 10.0, "deposit"));
    }

    @When("the user posts a transaction with required data missing")
    public void postTransactionMissingData() throws Exception {
        perform(post("/v1/accounts/{an}/transactions", ctx.accountNumber)
                .header("Authorization", "Bearer " + ctx.token)
                .contentType(APPLICATION_JSON)
                .content("{\"currency\":\"GBP\",\"type\":\"deposit\"}"));
    }

    @When("the user lists all transactions on the other user's bank account")
    public void listOtherAccountTransactions() throws Exception {
        perform(get("/v1/accounts/{an}/transactions", ctx.otherAccountNumber)
                .header("Authorization", "Bearer " + ctx.token));
    }

    @When("the user lists all transactions on a non-existent bank account")
    public void listNonExistentAccountTransactions() throws Exception {
        perform(get("/v1/accounts/01000000/transactions")
                .header("Authorization", "Bearer " + ctx.token));
    }

    // ── Then ─────────────────────────────────────────────────────────────────

    @Then("the deposit is registered against the account")
    public void depositRegistered() {
        assertThat(ctx.lastStatus).isEqualTo(201);
    }

    @Then("the withdrawal is registered against the account")
    public void withdrawalRegistered() {
        assertThat(ctx.lastStatus).isEqualTo(201);
    }

    @Then("the account balance is {double}")
    public void balanceIs(double expectedBalance) throws Exception {
        MvcResult r = mockMvc.perform(get("/v1/accounts/{an}", ctx.accountNumber)
                        .header("Authorization", "Bearer " + ctx.token))
                .andReturn();
        double balance = objectMapper.readTree(r.getResponse().getContentAsString())
                .get("balance").asDouble();
        assertThat(balance).isEqualTo(expectedBalance);
    }

    @Then("the transactions are returned")
    public void transactionsReturned() throws Exception {
        assertThat(ctx.lastStatus).isEqualTo(200);
        assertThat(objectMapper.readTree(ctx.lastResponseBody).get("transactions").size())
                .isGreaterThan(0);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private RequestBuilder transactionRequest(String token, String accountNumber,
                                              double amount, String type) {
        return post("/v1/accounts/{an}/transactions", accountNumber)
                .header("Authorization", "Bearer " + token)
                .contentType(APPLICATION_JSON)
                .content("{\"amount\":%s,\"currency\":\"GBP\",\"type\":\"%s\"}".formatted(amount, type));
    }

    private void perform(RequestBuilder request) throws Exception {
        MvcResult result = mockMvc.perform(request).andReturn();
        ctx.lastStatus = result.getResponse().getStatus();
        ctx.lastResponseBody = result.getResponse().getContentAsString();
    }
}
