package org.eagle.feature.transaction.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import org.eagle.feature.transaction.entity.TransactionType;

public record CreateTransactionRequest(
        @NotNull @Positive @DecimalMax("10000.00") BigDecimal amount,
        @NotNull @Pattern(regexp = "^GBP$", message = "currency must be GBP") String currency,
        @NotNull TransactionType type,
        String reference
) {}
