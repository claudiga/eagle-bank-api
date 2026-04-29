package org.eagle;


import io.cucumber.spring.ScenarioScope;
import org.springframework.stereotype.Component;

@Component
@ScenarioScope
public class ScenarioContext {

    public String token;
    public String userId;

    public String otherToken;
    public String otherAccountNumber;

    public String accountNumber;
    public String secondAccountNumber;
    public String transactionId;

    public int lastStatus;
    public String lastResponseBody;
}
