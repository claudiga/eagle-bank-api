package org.eagle.feature.transaction.dto;

import java.util.List;

public record ListTransactionsResponse(List<TransactionResponse> transactions) {}
