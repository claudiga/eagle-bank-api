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
public class TransactionFetchSteps {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final MockMvc mockMvc;
    private final ScenarioContext ctx;

    @Given("the user has another bank account")
    public void userHasAnotherBankAccount() throws Exception {
        MvcResult r = mockMvc.perform(post("/v1/accounts")
                        .header("Authorization", "Bearer " + ctx.token)
                        .contentType(APPLICATION_JSON)
                        .content("{\"name\":\"Second\",\"accountType\":\"personal\"}"))
                .andReturn();
        ctx.secondAccountNumber = objectMapper.readTree(r.getResponse().getContentAsString())
                .get("accountNumber").asText();
    }

    @When("the user fetches the transaction on their bank account")
    public void fetchOwnTransaction() throws Exception {
        perform(get("/v1/accounts/{an}/transactions/{tid}",
                ctx.accountNumber, ctx.transactionId)
                .header("Authorization", "Bearer " + ctx.token));
    }

    @When("the user fetches a transaction on the other user's bank account")
    public void fetchTransactionOnOtherAccount() throws Exception {
        // Ownership check fires before transaction lookup, so the tid value is irrelevant — 403
        perform(get("/v1/accounts/{an}/transactions/{tid}",
                ctx.otherAccountNumber, "tan-anything1234")
                .header("Authorization", "Bearer " + ctx.token));
    }

    @When("the user fetches a transaction on a non-existent bank account")
    public void fetchTransactionOnNonExistentAccount() throws Exception {
        perform(get("/v1/accounts/01000000/transactions/{tid}", ctx.transactionId)
                .header("Authorization", "Bearer " + ctx.token));
    }

    @When("the user fetches a non-existent transaction on their bank account")
    public void fetchNonExistentTransaction() throws Exception {
        perform(get("/v1/accounts/{an}/transactions/tan-doesnotexist",
                ctx.accountNumber)
                .header("Authorization", "Bearer " + ctx.token));
    }

    @When("the user fetches the transaction against the wrong bank account")
    public void fetchTransactionAgainstWrongAccount() throws Exception {
        // Use second account's number with first account's transaction id → 404
        perform(get("/v1/accounts/{an}/transactions/{tid}",
                ctx.secondAccountNumber, ctx.transactionId)
                .header("Authorization", "Bearer " + ctx.token));
    }

    @Then("the transaction details are returned")
    public void transactionDetailsReturned() throws Exception {
        assertThat(ctx.lastStatus).isEqualTo(200);
        assertThat(objectMapper.readTree(ctx.lastResponseBody).get("id").asText())
                .isEqualTo(ctx.transactionId);
    }

    private void perform(RequestBuilder request) throws Exception {
        MvcResult result = mockMvc.perform(request).andReturn();
        ctx.lastStatus = result.getResponse().getStatus();
        ctx.lastResponseBody = result.getResponse().getContentAsString();
    }
}
