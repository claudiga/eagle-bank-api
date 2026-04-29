package org.eagle.feature.transaction.dto;

import java.math.BigDecimal;
import java.time.Instant;
import org.eagle.feature.transaction.entity.TransactionType;

public record TransactionResponse(
        String id,
        BigDecimal amount,
        String currency,
        TransactionType type,
        String reference,
        String userId,
        Instant createdTimestamp
) {}
