package org.eagle.feature.transaction.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.eagle.feature.transaction.dto.CreateTransactionRequest;
import org.eagle.feature.transaction.dto.ListTransactionsResponse;
import org.eagle.feature.transaction.dto.TransactionResponse;
import org.eagle.feature.transaction.service.TransactionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/accounts/{accountNumber}/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping
    public ResponseEntity<TransactionResponse> createTransaction(
            @PathVariable String accountNumber,
            @Valid @RequestBody CreateTransactionRequest request,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(transactionService.createTransaction(accountNumber, request, auth.getName()));
    }

    @GetMapping
    public ResponseEntity<ListTransactionsResponse> listTransactions(
            @PathVariable String accountNumber, Authentication auth) {
        return ResponseEntity.ok(transactionService.listTransactions(accountNumber, auth.getName()));
    }

    @GetMapping("/{transactionId}")
    public ResponseEntity<TransactionResponse> getTransaction(
            @PathVariable String accountNumber,
            @PathVariable String transactionId,
            Authentication auth) {
        return ResponseEntity.ok(
                transactionService.getTransaction(accountNumber, transactionId, auth.getName()));
    }
}
