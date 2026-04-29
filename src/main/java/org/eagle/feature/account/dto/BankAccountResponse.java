package org.eagle.feature.account.dto;

import java.math.BigDecimal;
import java.time.Instant;
import org.eagle.feature.account.entity.AccountType;

public record BankAccountResponse(
        String accountNumber,
        String sortCode,
        String name,
        AccountType accountType,
        BigDecimal balance,
        String currency,
        Instant createdTimestamp,
        Instant updatedTimestamp
) {}
