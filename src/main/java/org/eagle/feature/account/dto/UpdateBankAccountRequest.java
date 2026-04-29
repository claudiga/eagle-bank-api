package org.eagle.feature.account.dto;

import org.eagle.feature.account.entity.AccountType;

public record UpdateBankAccountRequest(
        String name,
        AccountType accountType
) {}
