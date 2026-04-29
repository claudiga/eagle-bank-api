package org.eagle.feature.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.eagle.feature.account.entity.AccountType;

public record CreateBankAccountRequest(
        @NotBlank String name,
        @NotNull AccountType accountType
) {}
