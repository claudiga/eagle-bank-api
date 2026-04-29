package org.eagle.feature.account.utils;

import java.math.BigDecimal;
import java.time.Instant;
import org.eagle.feature.account.dto.BankAccountResponse;
import org.eagle.feature.account.dto.CreateBankAccountRequest;
import org.eagle.feature.account.entity.BankAccount;
import org.eagle.feature.user.entity.User;
import org.springframework.stereotype.Component;

@Component
public class AccountMapper {

    private static final String SORT_CODE = "10-10-10";
    private static final String CURRENCY = "GBP";

    public BankAccount toEntity(CreateBankAccountRequest request, User user, String accountNumber, Instant now) {
        BankAccount account = new BankAccount();
        account.setAccountNumber(accountNumber);
        account.setUser(user);
        account.setName(request.name());
        account.setAccountType(request.accountType());
        account.setBalance(BigDecimal.ZERO);
        account.setSortCode(SORT_CODE);
        account.setCurrency(CURRENCY);
        account.setCreatedTimestamp(now);
        account.setUpdatedTimestamp(now);
        return account;
    }

    public BankAccountResponse toResponse(BankAccount account) {
        return new BankAccountResponse(
                account.getAccountNumber(),
                account.getSortCode(),
                account.getName(),
                account.getAccountType(),
                account.getBalance(),
                account.getCurrency(),
                account.getCreatedTimestamp(),
                account.getUpdatedTimestamp()
        );
    }
}
