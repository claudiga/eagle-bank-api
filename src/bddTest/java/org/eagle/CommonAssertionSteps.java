package org.eagle;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Then;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommonAssertionSteps {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final ScenarioContext ctx;

    @Then("the system returns a Bad Request status code and error message")
    public void returnsBadRequest() throws Exception {
        assertThat(ctx.lastStatus).isEqualTo(400);
        assertThat(objectMapper.readTree(ctx.lastResponseBody).get("message").asText())
                .isNotBlank();
    }

    @Then("the system returns a Forbidden status code and error message")
    public void returnsForbidden() throws Exception {
        assertThat(ctx.lastStatus).isEqualTo(403);
        assertThat(objectMapper.readTree(ctx.lastResponseBody).get("message").asText())
                .isNotBlank();
    }

    @Then("the system returns a Not Found status code and error message")
    public void returnsNotFound() throws Exception {
        assertThat(ctx.lastStatus).isEqualTo(404);
        assertThat(objectMapper.readTree(ctx.lastResponseBody).get("message").asText())
                .isNotBlank();
    }

    @Then("the system returns a Conflict status code and error message")
    public void returnsConflict() throws Exception {
        assertThat(ctx.lastStatus).isEqualTo(409);
        assertThat(objectMapper.readTree(ctx.lastResponseBody).get("message").asText())
                .isNotBlank();
    }

    @Then("the system returns an Unprocessable Entity status code and error message")
    public void returnsUnprocessableEntity() throws Exception {
        assertThat(ctx.lastStatus).isEqualTo(422);
        assertThat(objectMapper.readTree(ctx.lastResponseBody).get("message").asText())
                .isNotBlank();
    }

    @Then("the system returns an Unauthorized status code and error message")
    public void returnsUnauthorized() throws Exception {
        assertThat(ctx.lastStatus).isEqualTo(401);
        assertThat(objectMapper.readTree(ctx.lastResponseBody).get("message").asText())
                .isNotBlank();
    }
}
