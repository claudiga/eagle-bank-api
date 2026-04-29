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
import java.util.Base64;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@RequiredArgsConstructor
public class UserSteps {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final MockMvc mockMvc;
    private final ScenarioContext ctx;

    // ── Given ────────────────────────────────────────────────────────────────

    @Given("a user wants to sign up for Eagle Bank")
    public void aUserWantsToSignUp() {
        // no-op — intent step; state set up in When
    }

    @Given("a user has successfully authenticated")
    public void userAuthenticated() throws Exception {
        String email = "bdd-" + UUID.randomUUID() + "@test.com";
        createAndLogin(email);
    }

    // ── When ─────────────────────────────────────────────────────────────────

    @When("^the user makes a POST request to /v1/users with all the required data$")
    public void postUserValidPayload() throws Exception {
        String email = "bdd-" + UUID.randomUUID() + "@test.com";
        perform(post("/v1/users").contentType(APPLICATION_JSON).content(buildUserPayload(email)));
    }

    @When("^the user makes a POST request to /v1/users with required data missing$")
    public void postUserMissingData() throws Exception {
        perform(post("/v1/users").contentType(APPLICATION_JSON)
                .content("{\"name\":\"Test\",\"password\":\"hunter2hunter2\"}"));
    }

    @When("the user fetches their own user details")
    public void fetchOwnUser() throws Exception {
        perform(get("/v1/users/{id}", ctx.userId)
                .header("Authorization", "Bearer " + ctx.token));
    }

    @When("the user fetches another user's details")
    public void fetchAnotherUser() throws Exception {
        // Create a second user and try to fetch them using the first user's token
        String otherEmail = "bdd-other-" + UUID.randomUUID() + "@test.com";
        String createPayload = buildUserPayload(otherEmail);
        MvcResult r = mockMvc.perform(post("/v1/users").contentType(APPLICATION_JSON).content(createPayload))
                .andReturn();
        String otherId = objectMapper.readTree(r.getResponse().getContentAsString()).get("id").asText();

        perform(get("/v1/users/{id}", otherId)
                .header("Authorization", "Bearer " + ctx.token));
    }

    @When("the user fetches a non-existent user's details")
    public void fetchNonExistentUser() throws Exception {
        perform(get("/v1/users/usr-doesnotexist1")
                .header("Authorization", "Bearer " + ctx.token));
    }

    @When("the user updates their own user details")
    public void updateOwnUser() throws Exception {
        perform(patch("/v1/users/{id}", ctx.userId)
                .header("Authorization", "Bearer " + ctx.token)
                .contentType(APPLICATION_JSON)
                .content("{\"name\":\"Updated Name\"}"));
    }

    @When("the user deletes their own user")
    public void deleteOwnUser() throws Exception {
        perform(delete("/v1/users/{id}", ctx.userId)
                .header("Authorization", "Bearer " + ctx.token));
    }

    @When("the user updates another user's details")
    public void updateAnotherUser() throws Exception {
        String otherId = createOtherUser();
        perform(patch("/v1/users/{id}", otherId)
                .header("Authorization", "Bearer " + ctx.token)
                .contentType(APPLICATION_JSON)
                .content("{\"name\":\"Hacked\"}"));
    }

    @When("the user updates a non-existent user")
    public void updateNonExistentUser() throws Exception {
        perform(patch("/v1/users/usr-doesnotexist1")
                .header("Authorization", "Bearer " + ctx.token)
                .contentType(APPLICATION_JSON)
                .content("{\"name\":\"x\"}"));
    }

    @When("the user deletes another user")
    public void deleteAnotherUser() throws Exception {
        String otherId = createOtherUser();
        perform(delete("/v1/users/{id}", otherId)
                .header("Authorization", "Bearer " + ctx.token));
    }

    @When("the user deletes a non-existent user")
    public void deleteNonExistentUser() throws Exception {
        perform(delete("/v1/users/usr-doesnotexist1")
                .header("Authorization", "Bearer " + ctx.token));
    }

    private String createOtherUser() throws Exception {
        String otherEmail = "bdd-other-" + UUID.randomUUID() + "@test.com";
        MvcResult r = mockMvc.perform(post("/v1/users").contentType(APPLICATION_JSON).content(buildUserPayload(otherEmail)))
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("id").asText();
    }

    // ── Then ─────────────────────────────────────────────────────────────────

    @Then("a new user is created")
    public void newUserCreated() {
        assertThat(ctx.lastStatus).isEqualTo(201);
    }

    @Then("the system fetches the user details")
    public void userDetailsFetched() throws Exception {
        assertThat(ctx.lastStatus).isEqualTo(200);
        assertThat(objectMapper.readTree(ctx.lastResponseBody).get("id").asText())
                .isEqualTo(ctx.userId);
    }

    @Then("the system updates the user details and returns the updated data")
    public void userDetailsUpdated() throws Exception {
        assertThat(ctx.lastStatus).isEqualTo(200);
        assertThat(objectMapper.readTree(ctx.lastResponseBody).get("name").asText())
                .isEqualTo("Updated Name");
    }

    @Then("the system deletes their user")
    public void userDeleted() {
        assertThat(ctx.lastStatus).isEqualTo(204);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    void createAndLogin(String email) throws Exception {
        mockMvc.perform(post("/v1/users")
                .contentType(APPLICATION_JSON)
                .content(buildUserPayload(email)));

        MvcResult r = mockMvc.perform(post("/v1/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"hunter2hunter2\"}"))
                .andReturn();

        ctx.token = objectMapper.readTree(r.getResponse().getContentAsString()).get("token").asText();
        String payload = ctx.token.split("\\.")[1];
        ctx.userId = objectMapper.readTree(new String(Base64.getUrlDecoder().decode(payload))).get("sub").asText();
    }

    private String buildUserPayload(String email) {
        return """
                {
                  "name":"Test User",
                  "address":{"line1":"1 Main St","town":"London","county":"Greater London","postcode":"SW1A 1AA"},
                  "phoneNumber":"+447700900000",
                  "email":"%s",
                  "password":"hunter2hunter2"
                }
                """.formatted(email);
    }

    private void perform(org.springframework.test.web.servlet.RequestBuilder request) throws Exception {
        MvcResult result = mockMvc.perform(request).andReturn();
        ctx.lastStatus = result.getResponse().getStatus();
        ctx.lastResponseBody = result.getResponse().getContentAsString();
    }
}
